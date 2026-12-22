package com.itmecasey.barelysorts.client;

import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.Sorter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * One inventory group on a container screen: either the player's main inventory or the container's own slots.
 * Coordinates are screen pixels, so they can be compared with the mouse position directly.
 */
public record Group(String name, String settingsKey, List<Slot> slots, int left, int top, int right, int bottom) {

    /** Every group the open screen shows, or none for screens that cannot be sorted (creative, for one). */
    public static List<Group> of(AbstractContainerScreen<?> screen) {
        List<Group> groups = new ArrayList<>();
        if (!Sorter.isSupported(screen.getMenu()) || Minecraft.getInstance().player == null) {
            return groups;
        }
        var inventory = Minecraft.getInstance().player.getInventory();
        List<Slot> playerMain = new ArrayList<>();
        List<Slot> container = new ArrayList<>();
        Container main = Sorter.mainContainer(screen.getMenu(), inventory);
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container == inventory) {
                if (slot.getContainerSlot() >= 9 && slot.getContainerSlot() <= 35) {
                    playerMain.add(slot);
                }
            } else if (slot.container == main && !(slot instanceof ResultSlot)
                    && !(slot.container instanceof CraftingContainer)) {
                container.add(slot);
            }
        }
        if (!playerMain.isEmpty() && Sorter.isGroupSupported(screen.getMenu(), Sorter.GROUP_PLAYER)) {
            groups.add(bounds(Sorter.GROUP_PLAYER, "player", playerMain, screen));
        }
        // A container with an output slot (a furnace, a machine) gets no buttons at all.
        boolean hasOutput = screen.getMenu().slots.stream()
                .anyMatch(slot -> slot.container == main && Sorter.isResultSlot(slot));
        if (!container.isEmpty() && !hasOutput && Sorter.isGroupSupported(screen.getMenu(), Sorter.GROUP_CONTAINER)) {
            groups.add(bounds(Sorter.GROUP_CONTAINER, containerKey(screen), container, screen));
        }
        // Buttons never sit on an output slot, wherever a screen puts it: such a group goes without.
        groups.removeIf(group -> group.buttonsCoverOutput(screen));
        return groups;
    }

    private boolean buttonsCoverOutput(AbstractContainerScreen<?> screen) {
        int guiLeft = Platform.guiOrigin().left(screen);
        int guiTop = Platform.guiOrigin().top(screen);
        for (Slot slot : screen.getMenu().slots) {
            int x = guiLeft + slot.x;
            int y = guiTop + slot.y;
            // The slot with its one pixel frame against the two buttons and the gap between them.
            if (Sorter.isResultSlot(slot) && x - 1 < right && x + 17 > menuButtonX()
                    && y - 1 < menuButtonY() + ButtonWidget.SIZE && y + 17 > menuButtonY()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Container settings are kept per kind of container and per size, so a chest and a double chest, or a chest and a
     * barrel, do not share their locks.
     */
    public static String containerKey(AbstractContainerScreen<?> screen) {
        String type;
        try {
            type = String.valueOf(BuiltInRegistries.MENU.getKey(screen.getMenu().getType()));
        } catch (UnsupportedOperationException e) {
            type = screen.getClass().getName();
        }
        return type + "#" + screen.getMenu().slots.size();
    }

    private static Group bounds(String name, String settingsKey, List<Slot> slots, AbstractContainerScreen<?> screen) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Slot slot : slots) {
            minX = Math.min(minX, slot.x);
            minY = Math.min(minY, slot.y);
            maxX = Math.max(maxX, slot.x + 16);
            maxY = Math.max(maxY, slot.y + 16);
        }
        int guiLeft = Platform.guiOrigin().left(screen);
        int guiTop = Platform.guiOrigin().top(screen);
        int left = guiLeft + minX;
        int top = guiTop + minY;
        int right = guiLeft + maxX;
        int bottom = guiTop + maxY;
        return new Group(name, settingsKey, slots, left, top, right, bottom);
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= left - 2 && mouseX < right + 2 && mouseY >= top - 2 && mouseY < bottom + 2;
    }

    /** The two buttons sit over the group's top-right corner, just above its top row of slots: menu, sort. */
    public int menuButtonX() {
        return sortButtonX() - ButtonWidget.SIZE - 2;
    }

    public int menuButtonY() {
        return top - ButtonWidget.SIZE - 3;
    }

    public int sortButtonX() {
        return right - ButtonWidget.SIZE;
    }

    public int sortButtonY() {
        return menuButtonY();
    }
}
