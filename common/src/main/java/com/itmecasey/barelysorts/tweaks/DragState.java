package com.itmecasey.barelysorts.tweaks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * The state of a drag in progress, with no Minecraft types. The held buttons are tracked from the press and release
 * events the screen sends, because the game's own "left button is down" flag is not kept while a screen is open
 * (26.x only sets it when no screen is showing). A physical check (a GLFW poll in the game) only ends a drag whose
 * release event was never seen.
 */
public final class DragState {
    public enum Mode { NONE, DISTRIBUTE, GATHER, SHIFT }

    /** The most slots one frame handles. */
    public static final int MAX_SLOTS_PER_FRAME = 16;

    private Mode mode = Mode.NONE;
    private Object screen;
    private boolean leftDown;
    private boolean rightDown;
    private final Set<Integer> visited = new HashSet<>();
    private double lastX;
    private double lastY;
    private String lastReset = "";

    public boolean leftDown() {
        return leftDown;
    }

    public Mode mode() {
        return mode;
    }

    public String lastResetReason() {
        return lastReset;
    }

    /** A mouse button went down on the screen (seen by the press event, handled or not). */
    public void pressed(boolean right) {
        if (right) {
            rightDown = true;
        } else {
            leftDown = true;
        }
    }

    /** A mouse button went up. Ends the drag when it is the drag's button. */
    public void released(boolean right) {
        if (right) {
            rightDown = false;
        } else {
            leftDown = false;
        }
        if (mode != Mode.NONE && (mode == Mode.DISTRIBUTE) == right) {
            reset("button released");
        }
    }

    public void reset(String reason) {
        if (mode != Mode.NONE) {
            lastReset = reason;
        }
        mode = Mode.NONE;
        screen = null;
        visited.clear();
    }

    public void start(Mode newMode, Object onScreen, int slot, double x, double y) {
        mode = newMode;
        screen = onScreen;
        visited.clear();
        visited.add(slot);
        lastX = x;
        lastY = y;
    }

    /**
     * One frame of the drag: the slots crossed since the last frame that were not handled yet. Ends the drag (and
     * returns nothing) when the screen changed, the drag's button is not held, or Shift was let go in a shift drag.
     */
    public List<Integer> frame(Object onScreen, double x, double y, TweakLogic.SlotLocator locator,
                               BooleanSupplier physicalDown, boolean shiftHeld) {
        if (mode == Mode.NONE) {
            return List.of();
        }
        boolean right = mode == Mode.DISTRIBUTE;
        if (screen != onScreen) {
            reset("screen changed");
            return List.of();
        }
        if (!(right ? rightDown : leftDown)) {
            reset("button not held (no press seen)");
            return List.of();
        }
        if (!physicalDown.getAsBoolean()) {
            reset("button not physically down (release missed)");
            return List.of();
        }
        if (mode == Mode.SHIFT && !shiftHeld) {
            reset("shift released");
            return List.of();
        }
        List<Integer> out = new ArrayList<>();
        for (int slot : TweakLogic.crossed(lastX, lastY, x, y, 4, locator)) {
            if (out.size() >= MAX_SLOTS_PER_FRAME) {
                break;
            }
            if (visited.add(slot)) {
                out.add(slot);
            }
        }
        lastX = x;
        lastY = y;
        return out;
    }
}
