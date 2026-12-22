package com.itmecasey.barelysorts;

import com.itmecasey.barelysorts.script.SortScripts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The void list: items on it are deleted the moment they enter the inventory it belongs to. Every inventory group has
 * its own list, chosen by the player like the locked slots. The client sends the lists (on join, when one changes, and
 * when a container opens), and the server checks them each player tick.
 *
 * <ul>
 * <li>The player list stops listed items before they enter: a pickup off the ground is cancelled and the item deleted
 * (see {@link #capture}). As a backstop it also covers the whole inventory (hotbar and the 27 slots above it, not armor or offhand), so a pickup
 * is voided wherever it lands. Locked slots are left alone.</li>
 * <li>A container list covers the container's own slots while that container is open, so an item put in by hand, by
 * shift-click or by a hopper is voided while the player has it open. Locked slots are left alone.</li>
 * </ul>
 * Items match by item type only, not by name or other data.
 */
public final class VoidList {
    private static final int HOTBAR_SIZE = 9;
    private static final int MAIN_END = 35;

    /** One container's list, for the menu the player had open when it was sent. */
    private record ContainerList(int containerId, Set<String> ids, Set<Integer> locked) {
    }

    private static final Map<UUID, Set<String>> PLAYER = new HashMap<>();
    private static final Map<UUID, ContainerList> CONTAINER = new HashMap<>();

    private VoidList() {
    }

    /**
     * A void list from a client. The group says which inventory it is for ({@link Sorter#GROUP_PLAYER} or
     * {@link Sorter#GROUP_CONTAINER}); the ids and, for a container, its locked menu slots arrive as text.
     */
    public static void receive(ServerPlayer player, int containerId, String group, String ids, String lockedSlots) {
        Set<String> parsed = VoidIds.parse(ids);
        SortScripts.know(Sorter.playerName(player), player.getUUID());
        if (Sorter.GROUP_PLAYER.equals(group)) {
            if (parsed.isEmpty()) {
                PLAYER.remove(player.getUUID());
            } else {
                PLAYER.put(player.getUUID(), parsed);
            }
        } else if (Sorter.GROUP_CONTAINER.equals(group)) {
            AbstractContainerMenu menu = player.containerMenu;
            if (parsed.isEmpty() || menu.containerId != containerId || !Sorter.isGroupSupported(menu, group)) {
                CONTAINER.remove(player.getUUID());
            } else {
                CONTAINER.put(player.getUUID(), new ContainerList(containerId, parsed, LockedIds.parse(lockedSlots)));
            }
        }
    }

    /**
     * Called when a player is about to pick an item up off the ground. A listed item is deleted there, so it never
     * reaches the inventory. Returns true when the item was voided and the pickup must not go on.
     */
    public static boolean capture(ServerPlayer player, ItemEntity entity) {
        Set<String> own = PLAYER.get(player.getUUID());
        if (own == null || entity.isRemoved() || entity.getItem().isEmpty() || !own.contains(idOf(entity.getItem()))
                || !allowed(player, Sorter.GROUP_PLAYER, entity.getItem())) {
            return false;
        }
        notify(player, entity.getItem());
        entity.discard();
        return true;
    }

    /**
     * Deletes what is on the player's lists. Returns the hotbar slots that were emptied, so autofill does not refill
     * them with the item that was just voided.
     */
    public static Set<Integer> tick(ServerPlayer player, Set<Integer> lockedPlayerSlots) {
        Set<Integer> emptiedHotbar = new HashSet<>();
        Set<String> own = PLAYER.get(player.getUUID());
        if (own != null) {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot <= MAIN_END; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!stack.isEmpty() && !lockedPlayerSlots.contains(slot) && own.contains(idOf(stack))
                        && allowed(player, Sorter.GROUP_PLAYER, stack)) {
                    notify(player, stack);
                    inventory.setItem(slot, ItemStack.EMPTY);
                    if (slot < HOTBAR_SIZE) {
                        emptiedHotbar.add(slot);
                    }
                }
            }
        }
        ContainerList container = CONTAINER.get(player.getUUID());
        if (container != null) {
            AbstractContainerMenu menu = player.containerMenu;
            if (menu.containerId != container.containerId()) {
                CONTAINER.remove(player.getUUID());
            } else {
                boolean changed = false;
                for (Slot slot : Sorter.groupSlots(menu, player, Sorter.GROUP_CONTAINER)) {
                    ItemStack stack = slot.getItem();
                    if (!stack.isEmpty() && !container.locked().contains(slot.index)
                            && container.ids().contains(idOf(stack))
                            && allowed(player, Sorter.GROUP_CONTAINER, stack)) {
                        notify(player, stack);
                        slot.set(ItemStack.EMPTY);
                        changed = true;
                    }
                }
                if (changed) {
                    menu.broadcastChanges();
                }
            }
        }
        return emptiedHotbar;
    }

    /** Says what was just deleted, above the hotbar, with a short sizzle. */
    private static void notify(ServerPlayer player, ItemStack stack) {
        Compat.overlay(player, Component.translatable("message.barelysorts.voided", stack.getHoverName()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS,
                0.15f, 1.8f);
    }

    /** The ids on a player's list for a group, for scripts. */
    public static String[] ids(UUID player, String group) {
        Set<String> ids = PLAYER.get(player);
        if (Sorter.GROUP_CONTAINER.equals(group)) {
            ContainerList container = CONTAINER.get(player);
            ids = container == null ? null : container.ids();
        }
        return ids == null ? new String[0] : ids.toArray(String[]::new);
    }

    /** Asks scripts whether this item may be voided. */
    private static boolean allowed(ServerPlayer player, String group, ItemStack stack) {
        return SortScripts.fireVoid(Sorter.playerName(player), player.getUUID(), group, Sorter.view(stack));
    }

    public static void forget(UUID player) {
        PLAYER.remove(player);
        CONTAINER.remove(player);
    }

    private static String idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
