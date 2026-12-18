package com.itmecasey.barelysorts.tweaks;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TweakLogicTest {
    private static final String COBBLE = "minecraft:cobblestone#0";
    private static final String DIRT = "minecraft:dirt#0";
    private static final String NAMED_COBBLE = "minecraft:cobblestone#77";

    private static TweakConfig cfg(WheelDirection d, SearchOrder o, ItemScaling s) {
        return new TweakConfig(true, true, true, true, true, true, true, d, o, s);
    }

    /** Chest slots 0..2 (side 1, top of screen), player slots 3..5 (side 0, lower on screen). */
    private static FakeMenu menu() {
        return new FakeMenu()
                .slot(1, 10, null, 0).slot(1, 10, null, 0).slot(1, 10, null, 0)
                .slot(0, 100, null, 0).slot(0, 100, null, 0).slot(0, 100, null, 0);
    }

    private static void put(FakeMenu m, int slot, String key, int count) {
        m.keys.set(slot, key);
        m.counts.set(slot, count);
    }

    // ---- right-drag distribute ----

    @Test
    void distributePlacesOneItemInEmptyAndMatchingSlots() {
        FakeMenu m = menu();
        put(m, 1, COBBLE, 5);
        m.cursorKey = COBBLE;
        m.cursorCount = 10;
        assertTrue(TweakLogic.distribute(m, COBBLE, 0, m));
        assertTrue(TweakLogic.distribute(m, COBBLE, 1, m));
        assertEquals(1, m.counts.get(0));
        assertEquals(6, m.counts.get(1));
        assertEquals(8, m.cursorCount);
    }

    @Test
    void distributeSkipsOtherItemsFullOutputAndLockedSlots() {
        FakeMenu m = menu().asOutput(2).asLocked(4);
        put(m, 0, DIRT, 3);
        put(m, 1, COBBLE, 64);
        m.cursorKey = COBBLE;
        m.cursorCount = 10;
        assertFalse(TweakLogic.distribute(m, COBBLE, 0, m));
        assertFalse(TweakLogic.distribute(m, COBBLE, 1, m));
        assertFalse(TweakLogic.distribute(m, COBBLE, 2, m));
        assertFalse(TweakLogic.distribute(m, COBBLE, 4, m));
        assertEquals(0, m.clicks);
    }

    @Test
    void distributeNeedsAnItemOnTheCursor() {
        FakeMenu m = menu();
        assertFalse(TweakLogic.distribute(m, null, 0, m));
        assertEquals(0, m.clicks);
    }

    // ---- left-drag gather ----

    @Test
    void gatherPicksUpTheSameItemIntoTheCursor() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 20);
        m.cursorKey = COBBLE;
        m.cursorCount = 10;
        assertTrue(TweakLogic.gather(m, COBBLE, 10, 0, m));
        assertEquals(30, m.cursorCount);
        assertNull(m.key(0));
    }

    @Test
    void gatherStopsWhenTheCursorStackWouldPassTheLimit() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 20);
        m.cursorKey = COBBLE;
        m.cursorCount = 50;
        assertFalse(TweakLogic.gather(m, COBBLE, 50, 0, m));
        assertEquals(0, m.clicks);
        assertEquals(20, m.counts.get(0));
    }

    @Test
    void gatherIgnoresOtherItemsComponentsOutputsAndLocks() {
        FakeMenu m = menu().asOutput(2).asLocked(3);
        put(m, 0, DIRT, 2);
        put(m, 1, NAMED_COBBLE, 2);
        put(m, 2, COBBLE, 2);
        put(m, 3, COBBLE, 2);
        m.cursorKey = COBBLE;
        m.cursorCount = 5;
        for (int i = 0; i < 4; i++) {
            assertFalse(TweakLogic.gather(m, COBBLE, 5, i, m));
        }
        assertEquals(0, m.clicks);
    }

    // ---- shift-drag quick move ----

    @Test
    void quickMoveSendsOneQuickMoveAndSkipsEmptyOutputAndLocked() {
        FakeMenu m = menu().asOutput(1).asLocked(2);
        put(m, 3, COBBLE, 10);
        put(m, 1, COBBLE, 10);
        put(m, 2, COBBLE, 10);
        assertTrue(TweakLogic.quickMove(m, 3, m));
        assertEquals(10, m.counts.get(0));
        assertFalse(TweakLogic.quickMove(m, 4, m));
        assertFalse(TweakLogic.quickMove(m, 1, m));
        assertFalse(TweakLogic.quickMove(m, 2, m));
    }

    // ---- drag path ----

    @Test
    void crossedListsEverySlotOnTheLineInOrderWithoutRepeats() {
        // Slots are 18 wide with a 2 px gap: slot n covers x in [18n, 18n+16).
        TweakLogic.SlotLocator loc = (x, y) -> {
            int n = (int) Math.floor(x / 18.0);
            return x - 18.0 * n < 16 && n >= 0 && n < 5 && y >= 0 && y < 16 ? n : -1;
        };
        assertEquals(List.of(1, 2, 3), TweakLogic.crossed(20, 8, 60, 8, 3, loc));
        // A fast jump from slot 0 to slot 4 still reports the slots in between (and the one it starts in, until it leaves).
        assertEquals(List.of(0, 1, 2, 3, 4), TweakLogic.crossed(5, 8, 75, 8, 3, loc));
        // Moving backward lists them in the order crossed.
        assertEquals(List.of(2, 1, 0), TweakLogic.crossed(45, 8, 5, 8, 3, loc));
        // Off the slots entirely.
        assertTrue(TweakLogic.crossed(0, 50, 80, 50, 3, loc).isEmpty());
    }

    // ---- ctrl+click restock ----

    @Test
    void restockTopsUpExistingStacksOnly() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 60);
        put(m, 1, COBBLE, 62);
        put(m, 3, COBBLE, 10);
        int moved = TweakLogic.restock(m, 3, m);
        assertEquals(6, moved);
        assertEquals(64, m.counts.get(0));
        assertEquals(64, m.counts.get(1));
        assertEquals(4, m.counts.get(3));
        assertNull(m.key(2));
        assertNull(m.cursorKey);
        assertEquals(60 + 62 + 10, m.total(COBBLE));
    }

    @Test
    void restockMovesEverythingWhenThereIsRoom() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 10);
        put(m, 3, COBBLE, 5);
        assertEquals(5, TweakLogic.restock(m, 3, m));
        assertEquals(15, m.counts.get(0));
        assertNull(m.key(3));
        assertNull(m.cursorKey);
    }

    @Test
    void restockSendsNothingWithoutAMatchingStack() {
        FakeMenu m = menu();
        put(m, 0, DIRT, 10);
        put(m, 3, COBBLE, 5);
        assertEquals(0, TweakLogic.restock(m, 3, m));
        assertEquals(0, m.clicks);
        assertEquals(5, m.counts.get(3));
    }

    @Test
    void restockNeverFillsAnEmptySlotAndSkipsFullMatchesAndComponents() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 64);
        put(m, 1, NAMED_COBBLE, 10);
        put(m, 3, COBBLE, 5);
        assertEquals(0, TweakLogic.restock(m, 3, m));
        assertEquals(0, m.clicks);
    }

    @Test
    void restockIgnoresMatchesOnItsOwnSide() {
        FakeMenu m = menu();
        put(m, 4, COBBLE, 10);
        put(m, 3, COBBLE, 5);
        assertEquals(0, TweakLogic.restock(m, 3, m));
    }

    @Test
    void restockWorksFromTheChestIntoThePlayerToo() {
        FakeMenu m = menu();
        put(m, 0, COBBLE, 20);
        put(m, 4, COBBLE, 40);
        assertEquals(20, TweakLogic.restock(m, 0, m));
        assertEquals(60, m.counts.get(4));
        assertNull(m.key(0));
    }

    @Test
    void restockSkipsOutputAndLockedTargetsAndSources() {
        FakeMenu m = menu().asLocked(0).asLocked(3);
        put(m, 0, COBBLE, 10);
        put(m, 1, COBBLE, 10);
        put(m, 3, COBBLE, 5);
        assertEquals(0, TweakLogic.restock(m, 3, m));
        put(m, 4, COBBLE, 5);
        assertEquals(5, TweakLogic.restock(m, 4, m));
        assertEquals(15, m.counts.get(1));
        assertEquals(10, m.counts.get(0));
    }

    // ---- ctrl+shift+click move all of a type ----

    @Test
    void moveAllMovesEveryStackOfTheSameItemAndComponentsOnly() {
        FakeMenu m = new FakeMenu();
        for (int i = 0; i < 6; i++) {
            m.slot(1, 10, null, 0);
        }
        m.slot(0, 100, COBBLE, 64).slot(0, 100, DIRT, 64).slot(0, 100, COBBLE, 30).slot(0, 100, NAMED_COBBLE, 9);
        TweakLogic.MoveAllJob job = new TweakLogic.MoveAllJob(m, 6);
        assertTrue(job.step(m, m, 100));
        assertEquals(94, m.total(COBBLE));
        assertNull(m.key(6));
        assertNull(m.key(8));
        assertEquals(DIRT, m.key(7));
        assertEquals(NAMED_COBBLE, m.key(9));
        assertEquals(94, m.counts.get(0) + m.counts.get(1));
    }

    @Test
    void moveAllStopsWhenTheTargetIsFull() {
        FakeMenu m = menu().withLimit(0, 10).withLimit(1, 10).withLimit(2, 10);
        m.slot(0, 100, COBBLE, 20).slot(0, 100, COBBLE, 20);
        TweakLogic.MoveAllJob job = new TweakLogic.MoveAllJob(m, 6);
        assertTrue(job.step(m, m, 100));
        assertEquals(30, m.counts.get(0) + m.counts.get(1) + m.counts.get(2));
        assertEquals(10, m.counts.get(6) + m.counts.get(7));
        int clicksAfter = m.clicks;
        assertTrue(job.step(m, m, 100));
        assertEquals(clicksAfter, m.clicks);
    }

    @Test
    void moveAllRunsAtMostTheBudgetPerStep() {
        FakeMenu m = new FakeMenu();
        for (int i = 0; i < 10; i++) {
            m.slot(1, 10, null, 0);
        }
        for (int i = 0; i < 10; i++) {
            m.slot(0, 100, COBBLE, 10);
        }
        TweakLogic.MoveAllJob job = new TweakLogic.MoveAllJob(m, 10);
        assertFalse(job.step(m, m, 4));
        assertEquals(4, m.clicks);
        assertTrue(job.step(m, m, 20));
        assertEquals(10, m.clicks);
    }

    @Test
    void moveAllDoesNothingFromAnOutputOrEmptySlot() {
        FakeMenu m = menu().asOutput(0);
        put(m, 0, COBBLE, 10);
        assertTrue(new TweakLogic.MoveAllJob(m, 0).done());
        assertTrue(new TweakLogic.MoveAllJob(m, 4).done());
    }

    // ---- wheel ----

    @Test
    void scrollDownPushesOneItemUpScrollPullsOneInNormalMode() {
        TweakConfig n = cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        assertEquals(1, TweakLogic.wheel(m, 3, -1, n, m));
        assertEquals(9, m.counts.get(3));
        assertEquals(1, m.counts.get(0));
        assertNull(m.cursorKey);
        // Scroll up over the chest stack pulls one back from the player.
        assertEquals(1, TweakLogic.wheel(m, 0, 1, n, m));
        assertEquals(2, m.counts.get(0));
        assertEquals(8, m.counts.get(3));
        assertNull(m.cursorKey);
    }

    @Test
    void invertedSwapsTheDirections() {
        TweakConfig n = cfg(WheelDirection.INVERTED, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        assertEquals(0, TweakLogic.wheel(m, 3, -1, n, m));
        assertEquals(1, TweakLogic.wheel(m, 3, 1, n, m));
        assertEquals(1, m.counts.get(0));
    }

    @Test
    void positionAwareFollowsWhereTheOtherInventoryIs() {
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        put(m, 0, COBBLE, 10);
        TweakConfig pa = cfg(WheelDirection.POSITION_AWARE, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        // From the player slot the chest is above: scrolling up pushes, down does nothing useful (pulls from the chest).
        assertEquals(1, TweakLogic.wheel(m, 3, 1, pa, m));
        assertEquals(9, m.counts.get(3));
        assertEquals(11, m.counts.get(0));
        // From the chest slot the player inventory is below: scrolling down pushes down into the player.
        assertEquals(1, TweakLogic.wheel(m, 0, -1, pa, m));
        assertEquals(10, m.counts.get(0));
        assertEquals(10, m.counts.get(3));
        TweakConfig pai = cfg(WheelDirection.POSITION_AWARE_INVERTED, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        assertEquals(1, TweakLogic.wheel(m, 3, -1, pai, m));
        assertEquals(11, m.counts.get(0));
    }

    @Test
    void searchOrderPicksTheFirstOrLastSlot() {
        FakeMenu a = menu();
        put(a, 3, COBBLE, 10);
        TweakLogic.wheel(a, 3, -1, cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE), a);
        assertEquals(1, a.counts.get(0));
        FakeMenu b = menu();
        put(b, 3, COBBLE, 10);
        TweakLogic.wheel(b, 3, -1, cfg(WheelDirection.NORMAL, SearchOrder.LAST_TO_FIRST, ItemScaling.ALWAYS_ONE), b);
        assertEquals(1, b.counts.get(2));
        assertNull(b.key(0));
    }

    @Test
    void pushPrefersAnExistingStackOverAnEmptySlot() {
        FakeMenu m = menu();
        put(m, 2, COBBLE, 5);
        put(m, 3, COBBLE, 10);
        TweakLogic.wheel(m, 3, -1, cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE), m);
        assertEquals(6, m.counts.get(2));
        assertNull(m.key(0));
    }

    @Test
    void proportionalScalingMovesAsManyItemsAsTheScrollAmount() {
        FakeMenu m = menu();
        put(m, 3, COBBLE, 10);
        assertEquals(3, TweakLogic.wheel(m, 3, -3, cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.PROPORTIONAL), m));
        assertEquals(3, m.counts.get(0));
        assertEquals(7, m.counts.get(3));
        FakeMenu one = menu();
        put(one, 3, COBBLE, 10);
        assertEquals(1, TweakLogic.wheel(one, 3, -3, cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE), one));
    }

    @Test
    void wheelMovesTheLastItemAndLeavesNothingOnTheCursor() {
        FakeMenu m = menu();
        put(m, 3, COBBLE, 1);
        assertEquals(1, TweakLogic.wheel(m, 3, -1, cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE), m));
        assertNull(m.key(3));
        assertEquals(1, m.counts.get(0));
        assertNull(m.cursorKey);
    }

    @Test
    void wheelNeverTouchesOutputSlotsAndStopsWhenTheTargetIsFull() {
        TweakConfig n = cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = menu().asOutput(0);
        put(m, 0, COBBLE, 10);
        put(m, 3, COBBLE, 10);
        assertEquals(0, TweakLogic.wheel(m, 0, -1, n, m));
        // The output slot is never a target and never a source.
        assertEquals(1, TweakLogic.wheel(m, 3, -1, n, m));
        assertEquals(10, m.counts.get(0));
        assertEquals(1, m.counts.get(1));
        assertEquals(0, TweakLogic.wheel(m, 0, 1, n, m));
        FakeMenu full = new FakeMenu().slot(1, 10, COBBLE, 64).slot(0, 100, COBBLE, 5);
        assertEquals(0, TweakLogic.wheel(full, 1, -1, n, full));
        assertEquals(0, full.clicks);
    }

    @Test
    void wheelPullNeedsRoomInTheHoveredSlot() {
        TweakConfig n = cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = new FakeMenu().slot(1, 10, COBBLE, 64).slot(0, 100, COBBLE, 5);
        assertEquals(0, TweakLogic.wheel(m, 0, 1, n, m));
        assertEquals(0, m.clicks);
    }

    @Test
    void wheelOverEmptySlotOrWithoutAnotherInventoryDoesNothing() {
        TweakConfig n = cfg(WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.ALWAYS_ONE);
        FakeMenu m = menu();
        assertEquals(0, TweakLogic.wheel(m, 3, -1, n, m));
        FakeMenu single = new FakeMenu().slot(0, 10, COBBLE, 5).slot(0, 10, null, 0);
        assertEquals(0, TweakLogic.wheel(single, 0, -1, n, single));
        assertEquals(0, single.clicks);
    }

    // ---- settings ----

    @Test
    void settingsParseNamesAndFallBackToDefaults() {
        TweakConfig c = TweakConfig.of(true, true, true, true, true, true, true, "position_aware_inverted", "last_to_first", "always_one");
        assertEquals(WheelDirection.POSITION_AWARE_INVERTED, c.wheelScrollDirection());
        assertEquals(SearchOrder.LAST_TO_FIRST, c.wheelSearchOrder());
        assertEquals(ItemScaling.ALWAYS_ONE, c.scrollItemScaling());
        TweakConfig d = TweakConfig.of(true, true, true, true, true, true, true, "nonsense", "x", "y");
        assertEquals(TweakConfig.defaults(), d);
    }

    @Test
    void allFeaturesAreOnByDefault() {
        TweakConfig d = TweakConfig.defaults();
        assertTrue(d.enabled() && d.rmbTweak() && d.lmbTweakWithItem() && d.lmbTweakWithoutItem() && d.wheelTweak()
                && d.ctrlClickRestock() && d.ctrlShiftClickMoveAll());
    }

    @Test
    void tweaksSwitchThemselvesOffWhenMouseTweaksIsLoaded() {
        TweakSettings.set(TweakConfig.defaults());
        TweakSettings.setOtherModLoaded(false);
        assertTrue(TweakSettings.active());
        assertTrue(TweakSettings.setOtherModLoaded(true));
        assertFalse(TweakSettings.active());
        TweakSettings.setOtherModLoaded(false);
        TweakSettings.set(new TweakConfig(false, true, true, true, true, true, true,
                WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.PROPORTIONAL));
        assertFalse(TweakSettings.active());
        TweakSettings.set(TweakConfig.defaults());
    }
}
