package com.itmecasey.barelysorts.tweaks;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drives a drag the way the screen events do: a press, frames with the pointer moving, a release. Nothing here fakes
 * "the button is held": the state comes from the press and release events only, as in the game, where the game's own
 * flag is not kept while a screen is open.
 */
class DragStateTest {
    private static final String COBBLE = "minecraft:cobblestone#0";
    private static final Object SCREEN = new Object();

    /** Chest slots 0..5 in a row (side 1), player slots 6..11 in a row below (side 0). Slot n is 18 px wide. */
    private static FakeMenu menu() {
        FakeMenu m = new FakeMenu();
        for (int i = 0; i < 6; i++) {
            m.slot(1, 10, null, 0);
        }
        for (int i = 0; i < 6; i++) {
            m.slot(0, 100, null, 0);
        }
        return m;
    }

    private static final TweakLogic.SlotLocator LOCATOR = (x, y) -> {
        int col = (int) Math.floor(x / 18.0);
        if (col < 0 || col > 5 || x - col * 18.0 >= 16) {
            return -1;
        }
        if (y >= 0 && y < 16) {
            return col;
        }
        return y >= 90 && y < 106 ? 6 + col : -1;
    };

    /** The game's side of the buttons: changed only by the events the test sends. */
    private static final class Buttons {
        boolean left;
        boolean right;
    }

    private static void put(FakeMenu m, int slot, String key, int count) {
        m.keys.set(slot, key);
        m.counts.set(slot, count);
    }

    @Test
    void shiftDragQuickMovesEverySlotCrossedAfterOnlyAPressEvent() {
        FakeMenu m = menu();
        for (int i = 6; i < 10; i++) {
            put(m, i, COBBLE, 5);
        }
        DragState d = new DragState();
        Buttons b = new Buttons();
        // Press over slot 6 (x 9): the click itself quick-moves it, then the drag starts.
        b.left = true;
        d.pressed(false);
        assertTrue(TweakLogic.quickMove(m, 6, m));
        d.start(DragState.Mode.SHIFT, SCREEN, 6, 9, 98);
        // Frames while the pointer moves along the row; the button state is the one the events set.
        for (double x : new double[] {20, 40, 60}) {
            for (int slot : d.frame(SCREEN, x, 98, LOCATOR, () -> b.left, true)) {
                TweakLogic.quickMove(m, slot, m);
            }
        }
        assertEquals(DragState.Mode.SHIFT, d.mode());
        assertNull(m.key(6));
        assertNull(m.key(7));
        assertNull(m.key(8));
        assertNull(m.key(9));
        assertEquals(20, m.counts.get(0) + m.counts.get(1) + m.counts.get(2) + m.counts.get(3));
    }

    @Test
    void aFastMoveStillHandlesEverySlotInBetween() {
        FakeMenu m = menu();
        for (int i = 6; i < 12; i++) {
            put(m, i, COBBLE, 1);
        }
        DragState d = new DragState();
        Buttons b = new Buttons();
        b.left = true;
        d.pressed(false);
        d.start(DragState.Mode.SHIFT, SCREEN, 6, 9, 98);
        List<Integer> slots = d.frame(SCREEN, 95, 98, LOCATOR, () -> b.left, true);
        assertEquals(List.of(7, 8, 9, 10, 11), slots);
    }

    @Test
    void releaseEndsTheDragAndLaterFramesDoNothing() {
        DragState d = new DragState();
        Buttons b = new Buttons();
        b.left = true;
        d.pressed(false);
        d.start(DragState.Mode.SHIFT, SCREEN, 6, 9, 98);
        b.left = false;
        d.released(false);
        assertEquals(DragState.Mode.NONE, d.mode());
        assertTrue(d.frame(SCREEN, 60, 98, LOCATOR, () -> b.left, true).isEmpty());
    }

    @Test
    void aMissedReleaseEndsTheDragThroughThePhysicalCheck() {
        DragState d = new DragState();
        Buttons b = new Buttons();
        b.left = true;
        d.pressed(false);
        d.start(DragState.Mode.GATHER, SCREEN, 6, 9, 98);
        b.left = false;
        assertTrue(d.frame(SCREEN, 60, 98, LOCATOR, () -> b.left, false).isEmpty());
        assertEquals(DragState.Mode.NONE, d.mode());
        assertTrue(d.lastResetReason().contains("physically"));
    }

    @Test
    void withoutAPressEventTheDragNeverRuns() {
        DragState d = new DragState();
        d.start(DragState.Mode.SHIFT, SCREEN, 6, 9, 98);
        assertTrue(d.frame(SCREEN, 60, 98, LOCATOR, () -> true, true).isEmpty());
        assertTrue(d.lastResetReason().contains("no press"));
    }

    @Test
    void letGoOfShiftEndsAShiftDragOnly() {
        DragState d = new DragState();
        d.pressed(false);
        d.start(DragState.Mode.SHIFT, SCREEN, 6, 9, 98);
        assertTrue(d.frame(SCREEN, 60, 98, LOCATOR, () -> true, false).isEmpty());
        assertEquals(DragState.Mode.NONE, d.mode());
        d.pressed(false);
        d.start(DragState.Mode.GATHER, SCREEN, 6, 9, 98);
        assertFalse(d.frame(SCREEN, 60, 98, LOCATOR, () -> true, false).isEmpty());
    }

    @Test
    void rightDragSpreadsOneItemPerSlotUsingTheRightButtonOnly() {
        FakeMenu m = menu();
        m.cursorKey = COBBLE;
        m.cursorCount = 10;
        DragState d = new DragState();
        Buttons b = new Buttons();
        b.right = true;
        d.pressed(true);
        assertTrue(TweakLogic.distribute(m, COBBLE, 0, m));
        d.start(DragState.Mode.DISTRIBUTE, SCREEN, 0, 9, 8);
        for (double x : new double[] {30, 50, 70}) {
            for (int slot : d.frame(SCREEN, x, 8, LOCATOR, () -> b.right, false)) {
                TweakLogic.distribute(m, COBBLE, slot, m);
            }
        }
        assertEquals(1, m.counts.get(0));
        assertEquals(1, m.counts.get(1));
        assertEquals(1, m.counts.get(2));
        assertEquals(1, m.counts.get(3));
        assertEquals(6, m.cursorCount);
        // The left button being down does not keep a right drag alive once the right one is released.
        d.pressed(false);
        d.released(true);
        assertEquals(DragState.Mode.NONE, d.mode());
    }

    @Test
    void leftDragGathersTheSameItemFromSlotsCrossed() {
        FakeMenu m = menu();
        put(m, 6, COBBLE, 10);
        put(m, 7, COBBLE, 10);
        put(m, 8, COBBLE, 10);
        DragState d = new DragState();
        // The game picked the first stack up on the press; the drag then gathers the rest.
        m.click(6, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        d.pressed(false);
        d.start(DragState.Mode.GATHER, SCREEN, 6, 9, 98);
        for (int slot : d.frame(SCREEN, 50, 98, LOCATOR, () -> true, false)) {
            TweakLogic.gather(m, COBBLE, m.cursorCount, slot, m);
        }
        assertEquals(30, m.cursorCount);
        assertNull(m.key(7));
        assertNull(m.key(8));
    }
}
