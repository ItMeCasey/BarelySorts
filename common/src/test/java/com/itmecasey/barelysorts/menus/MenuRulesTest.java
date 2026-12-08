package com.itmecasey.barelysorts.menus;

import com.itmecasey.barelysorts.api.BarelySortsApi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuRulesTest {
    private static final List<String> STATION = List.of("com.example.tinker.FancyStationMenu",
            "com.example.tinker.BaseStationMenu", "net.minecraft.world.inventory.AbstractContainerMenu", "java.lang.Object");
    private static final List<String> CHEST = List.of("net.minecraft.world.inventory.ChestMenu",
            "net.minecraft.world.inventory.AbstractContainerMenu", "java.lang.Object");
    private static final Set<String> BOTH = Set.of("player", "container");

    @BeforeEach
    @AfterEach
    void clean() {
        MenuRules.reset();
        MenuRuleFiles.forget();
    }

    @Test
    void anUnmatchedMenuKeepsBothGroups() {
        assertEquals(BOTH, MenuRules.shown(CHEST, "minecraft:generic_9x3"));
        assertEquals(BOTH, MenuRules.shown(STATION, "tinker:fancy"));
    }

    @Test
    void vanillaWorkstationsAreLeftAloneByDefault() {
        assertFalse(MenuRules.anyShown(List.of("net.minecraft.world.inventory.AnvilMenu", "x.Object"), "minecraft:anvil"));
        assertFalse(MenuRules.anyShown(List.of("net.minecraft.world.inventory.FurnaceMenu",
                "net.minecraft.world.inventory.AbstractFurnaceMenu"), "minecraft:furnace"));
        assertFalse(MenuRules.anyShown(List.of("appeng.menu.me.items.ItemTerminalMenu"), null));
        assertFalse(MenuRules.anyShown(List.of("net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$ItemPickerMenu"), null));
    }

    @Test
    void hidingAByClassRuleCoversSubclasses() {
        BarelySortsApi.hide("BaseStationMenu");
        assertFalse(MenuRules.anyShown(STATION, "tinker:fancy"));
        assertTrue(MenuRules.anyShown(CHEST, "minecraft:generic_9x3"));
    }

    @Test
    void fullClassNameAndPrefixAndSuffixForms() {
        BarelySortsApi.hide("com.example.tinker.BaseStationMenu");
        assertFalse(MenuRules.anyShown(STATION, null));
        MenuRules.reset();
        BarelySortsApi.hide("com.example.tinker.*");
        assertFalse(MenuRules.anyShown(STATION, null));
        MenuRules.reset();
        BarelySortsApi.hide("*StationMenu");
        assertFalse(MenuRules.anyShown(STATION, null));
        assertTrue(MenuRules.anyShown(CHEST, null));
        MenuRules.reset();
        BarelySortsApi.hide("Station");
        assertTrue(MenuRules.anyShown(STATION, null), "a simple name must match the whole name, not part of it");
    }

    @Test
    void menuTypeIdRulesNeedAnId() {
        BarelySortsApi.hide("tinker:fancy");
        assertFalse(MenuRules.anyShown(STATION, "tinker:fancy"));
        assertTrue(MenuRules.anyShown(STATION, "tinker:other"));
        assertTrue(MenuRules.anyShown(STATION, null));
        MenuRules.reset();
        BarelySortsApi.hide("tinker:*");
        assertFalse(MenuRules.anyShown(STATION, "tinker:other"));
    }

    @Test
    void showOnlyKeepsTheNamedGroups() {
        BarelySortsApi.showOnly("tinker:fancy", "player");
        assertTrue(MenuRules.allows(STATION, "tinker:fancy", "player"));
        assertFalse(MenuRules.allows(STATION, "tinker:fancy", "container"));
        assertTrue(MenuRules.anyShown(STATION, "tinker:fancy"));
        BarelySortsApi.menu("tinker:fancy", "container");
        assertFalse(MenuRules.allows(STATION, "tinker:fancy", "player"));
        assertTrue(MenuRules.allows(STATION, "tinker:fancy", "container"));
    }

    @Test
    void showAllOverridesTheBuiltInExclusion() {
        BarelySortsApi.showAll("AnvilMenu");
        assertEquals(BOTH, MenuRules.shown(List.of("net.minecraft.world.inventory.AnvilMenu"), "minecraft:anvil"));
    }

    @Test
    void laterRuleInTheSameSourceWins() {
        BarelySortsApi.hide("BaseStationMenu");
        BarelySortsApi.showAll("BaseStationMenu");
        assertEquals(BOTH, MenuRules.shown(STATION, null));
    }

    @Test
    void theConfigFileBeatsAMod() {
        MenuRuleFiles.parse("{\"menus\":[{\"match\":\"BaseStationMenu\",\"show\":[\"player\"]}]}",
                MenuRules.Source.CONFIG, "config");
        BarelySortsApi.showAll("BaseStationMenu");
        assertEquals(Set.of("player"), MenuRules.shown(STATION, null));
    }

    @Test
    void jsonFileRulesLoad() {
        int added = MenuRuleFiles.parse("""
                {"menus":[
                  {"match":"BaseStationMenu","show":[]},
                  {"match":"tinker:crate","show":["Container"]},
                  {"match":"tinker:pack"},
                  {"show":[]},
                  {"match":"tinker:bad","show":"none"}
                ]}""", MenuRules.Source.MOD, "test.json");
        assertEquals(3, added);
        assertFalse(MenuRules.anyShown(STATION, null));
        assertEquals(Set.of("container"), MenuRules.shown(CHEST, "tinker:crate"));
        assertEquals(BOTH, MenuRules.shown(CHEST, "tinker:pack"));
        assertEquals(BOTH, MenuRules.shown(CHEST, "tinker:bad"));
    }

    @Test
    void badJsonAddsNothingAndDoesNotThrow() {
        assertEquals(0, MenuRuleFiles.parse("not json", MenuRules.Source.MOD, "x"));
        assertEquals(0, MenuRuleFiles.parse("{\"other\":1}", MenuRules.Source.MOD, "x"));
        assertEquals(0, MenuRuleFiles.parse("[]", MenuRules.Source.MOD, "x"));
    }

    @Test
    void unknownGroupNamesAreIgnored() {
        BarelySortsApi.menu("tinker:x", "player, outputs");
        assertEquals(Set.of("player"), MenuRules.shown(CHEST, "tinker:x"));
    }

    @Test
    void scriptRulesAreReplacedWhenTheirOwnerReloads() {
        MenuRules.add(MenuRules.Source.MOD, "script:startup", "BaseStationMenu", List.of());
        assertFalse(MenuRules.anyShown(STATION, null));
        MenuRules.clearOwner("script:startup");
        assertTrue(MenuRules.anyShown(STATION, null));
        // Built-in rules are never cleared.
        MenuRules.clearOwner("barelysorts");
        assertFalse(MenuRules.anyShown(List.of("x.AnvilMenu"), null));
    }
}
