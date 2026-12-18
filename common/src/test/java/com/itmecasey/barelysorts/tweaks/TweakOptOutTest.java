package com.itmecasey.barelysorts.tweaks;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TweakOptOutTest {
    @Test
    void storageAndCraftingScreensStartOptedOutButChestsDoNot() {
        assertTrue(TweakOptOut.matches(List.of("com.itmecasey.barelystorage.client.TerminalScreen"), null));
        assertTrue(TweakOptOut.matches(List.of("com.itmecasey.barelycrafting.menu.StationMenu"), null));
        assertFalse(TweakOptOut.matches(List.of("net.minecraft.world.inventory.ChestMenu"), "minecraft:generic_9x3"));
    }

    @Test
    void apiMatchesTypeIdsClassNamesAndPatterns() {
        TweakOptOut.add("mymod:station");
        TweakOptOut.add("*PickerMenu");
        TweakOptOut.add("SomeScreen");
        assertTrue(TweakOptOut.matches(List.of(), "mymod:station"));
        assertTrue(TweakOptOut.matches(List.of("a.b.ItemPickerMenu"), null));
        assertTrue(TweakOptOut.matches(List.of("a.b.SomeScreen"), null));
        assertFalse(TweakOptOut.matches(List.of("a.b.OtherScreen"), "mymod:other"));
    }
}
