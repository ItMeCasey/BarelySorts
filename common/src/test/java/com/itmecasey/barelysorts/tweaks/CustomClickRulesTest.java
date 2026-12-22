package com.itmecasey.barelysorts.tweaks;

import com.itmecasey.barelysorts.api.TweakRole;
import org.junit.jupiter.api.Test;

import java.util.function.IntFunction;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomClickRulesTest {
    private static final String COBBLE = "minecraft:cobblestone#0";

    static class BaseMenu {
        public void clicked(int a, int b, Object type, String player) {
        }
    }

    /** A menu with its own click handling, like a terminal or a crafting station. */
    static class CustomMenu extends BaseMenu {
        @Override
        public void clicked(int a, int b, Object type, String player) {
        }
    }

    static class PlainMenu extends BaseMenu {
    }

    static class DeeperCustom extends PlainMenu {
        public void clicked(int slot, int button, Object input, String who) {
        }
    }

    @Test
    void overrideDetectionFindsOnlyMenusThatDeclareClicked() {
        assertTrue(TweakRules.declaresClickOverride(CustomMenu.class, BaseMenu.class, String.class));
        assertTrue(TweakRules.declaresClickOverride(DeeperCustom.class, BaseMenu.class, String.class));
        assertFalse(TweakRules.declaresClickOverride(PlainMenu.class, BaseMenu.class, String.class));
        assertFalse(TweakRules.declaresClickOverride(BaseMenu.class, BaseMenu.class, String.class));
    }

    interface Opener {
        void open(int id, String player);
    }

    /** Its lambda compiles to a method (int, int, int, String), the shape of a click method. */
    static class LambdaMenu extends BaseMenu {
        private final StringBuilder log = new StringBuilder();

        Opener opener(int rows, int columns) {
            return (id, player) -> log.append(rows).append(columns).append(id).append(player);
        }
    }

    @Test
    void compilerGeneratedMethodsAreNotClickHandling() {
        assertFalse(TweakRules.declaresClickOverride(LambdaMenu.class, BaseMenu.class, String.class));
    }

    @Test
    void ruleTable() {
        assertTrue(TweakRules.usable(false, false, null));
        assertTrue(TweakRules.usable(true, true, null));
        assertFalse(TweakRules.usable(true, false, null));
        assertTrue(TweakRules.usable(true, false, TweakRole.NORMAL));
        for (TweakRole r : new TweakRole[] {TweakRole.OUTPUT, TweakRole.VIEW, TweakRole.GHOST, TweakRole.SKIP}) {
            assertFalse(TweakRules.usable(false, true, r));
            assertFalse(TweakRules.usable(true, true, r));
        }
    }

    @Test
    void rolesParseAndRegisterByClassName() {
        assertEquals(TweakRole.GHOST, TweakRole.parse(" ghost "));
        assertNull(TweakRole.parse("nope"));
        TweakRoles.add("com.x.TerminalSlot", TweakRole.VIEW);
        TweakRoles.add("*GhostSlot", TweakRole.GHOST);
        assertEquals(TweakRole.VIEW, TweakRoles.find(java.util.List.of("com.x.TerminalSlot")));
        assertEquals(TweakRole.GHOST, TweakRoles.find(java.util.List.of("a.b.FilterGhostSlot")));
        assertNull(TweakRoles.find(java.util.List.of("net.minecraft.world.inventory.Slot")));
        TweakRoles.clear();
    }

    /** Custom slots 0..2 (side 1), player inventory 3..5 (side 0). */
    private static FakeMenu menu() {
        return new FakeMenu().slot(1, 10, null, 0).slot(1, 10, null, 0).slot(1, 10, null, 0)
                .slot(0, 100, null, 0).slot(0, 100, null, 0).slot(0, 100, null, 0);
    }

    private static GuardedSlots custom(FakeMenu m, IntFunction<TweakRole> roles) {
        IntPredicate inv = i -> i >= 3;
        return new GuardedSlots(m, true, inv, roles);
    }

    private static void put(FakeMenu m, int slot, String key, int count) {
        m.keys.set(slot, key);
        m.counts.set(slot, count);
    }

    @Test
    void customSlotsAreSkippedAndOnlyInventoryRemains() {
        FakeMenu m = menu();
        GuardedSlots g = custom(m, i -> null);
        for (int i = 0; i < 3; i++) {
            assertTrue(g.output(i));
            assertEquals(0, g.limit(i, COBBLE));
        }
        for (int i = 3; i < 6; i++) {
            assertFalse(g.output(i));
            assertEquals(FakeMenu.MAX, g.limit(i, COBBLE));
        }
    }

    @Test
    void quickMovesFromInventoryStillWork() {
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        put(m, 4, COBBLE, 5);
        GuardedSlots g = custom(m, i -> null);
        assertTrue(TweakLogic.quickMove(g, 3, m));
        TweakLogic.MoveAllJob job = new TweakLogic.MoveAllJob(g, 4);
        assertTrue(job.step(g, m, 10));
        assertEquals(15, m.counts.get(0) + m.counts.get(1) + m.counts.get(2));
    }

    @Test
    void customSlotsAreNeverSourceOrTargetOfPickupMoves() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 10);
        put(m, 3, COBBLE, 5);
        GuardedSlots g = custom(m, i -> null);
        // Ctrl+click restock: the only matching stack is a custom slot, so nothing is sent.
        assertEquals(0, TweakLogic.restock(g, 3, m));
        // Distribute and gather never touch a custom slot.
        assertFalse(TweakLogic.distribute(g, COBBLE, 0, m));
        assertFalse(TweakLogic.distribute(g, COBBLE, 1, m));
        assertFalse(TweakLogic.gather(g, COBBLE, 5, 0, m));
        assertFalse(TweakLogic.quickMove(g, 0, m));
        assertEquals(0, m.clicks);
        assertEquals(10, m.counts.get(0));
    }

    @Test
    void wheelIsOffUntilTheSlotsOptIn() {
        TweakConfig n = new TweakConfig(true, true, true, true, true, true, true, WheelDirection.NORMAL,
                SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        assertEquals(0, TweakLogic.wheel(custom(m, i -> null), 3, -1, n, m));
        assertEquals(0, TweakLogic.wheel(custom(m, i -> i < 3 ? TweakRole.VIEW : null), 3, -1, n, m));
        assertEquals(0, m.clicks);
        // The mod marks its chest-like slots NORMAL: the wheel works between them and the inventory.
        assertEquals(1, TweakLogic.wheel(custom(m, i -> i < 3 ? TweakRole.NORMAL : null), 3, -1, n, m));
        assertEquals(1, m.counts.get(0));
    }

    @Test
    void explicitRolesApplyOnPlainMenusToo() {
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        GuardedSlots g = new GuardedSlots(m, false, i -> i >= 3, i -> i == 0 ? TweakRole.GHOST : null);
        assertTrue(g.output(0));
        assertFalse(g.output(1));
        TweakConfig n = TweakConfig.defaults();
        TweakLogic.wheel(g, 3, -1, n, m);
        assertEquals(0, m.counts.get(0));
        assertEquals(1, m.counts.get(1));
    }
}
