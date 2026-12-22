package com.itmecasey.barelysorts;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

/**
 * With "Tools: at 1 durability" on, a tool left on its last use (no replacement was there to swap in) does nothing:
 * no block breaking, no hitting and no use.
 */
public final class ToolGuard {
    private ToolGuard() {
    }

    public static void install() {
        BarelyCoreEvents.blockBreak((level, player, pos, state) -> blocks(player, InteractionHand.MAIN_HAND));
        BarelyCoreEvents.attackEntity((player, target) -> blocks(player, InteractionHand.MAIN_HAND));
        BarelyCoreEvents.rightClickItem((player, level, hand) ->
                blocks(player, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        // Only tools that change the block they are used on: anything else must still open chests and doors.
        BarelyCoreEvents.rightClickBlock((player, level, hand, hit) -> {
            ItemStack held = player.getItemInHand(hand);
            boolean changesBlocks = held.is(ItemTags.HOES) || held.is(ItemTags.AXES) || held.is(ItemTags.SHOVELS)
                    || held.getItem() instanceof FlintAndSteelItem || held.getItem() instanceof ShearsItem;
            var state = level.getBlockState(hit.getBlockPos());
            if (!changesBlocks || state.hasBlockEntity() || state.getMenuProvider(level, hit.getBlockPos()) != null) {
                return InteractionResult.PASS;
            }
            return blocks(player, hand) ? InteractionResult.FAIL : InteractionResult.PASS;
        });
    }

    private static boolean blocks(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server) || server.getAbilities().instabuild
                || !Autofill.protects(server, held)) {
            return false;
        }
        Compat.overlay(server, Component.translatable("message.barelysorts.no_tool_swap"));
        return true;
    }
}
