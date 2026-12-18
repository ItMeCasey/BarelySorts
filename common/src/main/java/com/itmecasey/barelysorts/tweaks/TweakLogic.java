package com.itmecasey.barelysorts.tweaks;

import java.util.ArrayList;
import java.util.List;

/**
 * The mouse tweaks, written against {@link TweakSlots} and {@link TweakClicks} so none of it needs the game. Every
 * move is a plain container click (pick up, place one, quick move), so a server sees the same clicks a player makes
 * by hand and its own rules (locks, the void list, output slots) apply as usual.
 */
public final class TweakLogic {
    /** The most items one wheel event may move. */
    public static final int MAX_WHEEL_ITEMS = 64;

    private TweakLogic() {
    }

    /** Has an item the player may move out: not an output slot, not locked, can be taken from. */
    public static boolean movable(TweakSlots s, int slot) {
        return s.key(slot) != null && !s.output(slot) && !s.locked(slot) && s.canTake(slot);
    }

    /** Right-drag: puts one carried item into the slot when it is empty or holds the same item with room. */
    public static boolean distribute(TweakSlots s, String carriedKey, int slot, TweakClicks c) {
        if (carriedKey == null || s.output(slot) || s.locked(slot)) {
            return false;
        }
        String here = s.key(slot);
        if (here != null && !here.equals(carriedKey)) {
            return false;
        }
        if (s.limit(slot, carriedKey) <= s.count(slot)) {
            return false;
        }
        c.click(slot, TweakClicks.RIGHT, TweakClicks.Kind.PICKUP);
        return true;
    }

    /**
     * Left-drag with a stack on the cursor: when the slot holds the same item and the whole slot fits in the
     * cursor stack, put the cursor stack into the slot and pick the combined stack up again.
     */
    public static boolean gather(TweakSlots s, String carriedKey, int carriedCount, int slot, TweakClicks c) {
        if (carriedKey == null || !carriedKey.equals(s.key(slot)) || !movable(s, slot)) {
            return false;
        }
        if (s.limit(slot, carriedKey) < s.count(slot) + carriedCount) {
            return false;
        }
        c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        return true;
    }

    /** Shift-drag: quick-moves the slot's stack. */
    public static boolean quickMove(TweakSlots s, int slot, TweakClicks c) {
        if (!movable(s, slot)) {
            return false;
        }
        c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.QUICK_MOVE);
        return true;
    }

    /**
     * Ctrl+click: moves the clicked stack into stacks of the same item in the other inventory that have room, and
     * nowhere else. An empty slot never takes it. Nothing is sent when there is no such stack.
     *
     * @return the number of items that will move (0 when nothing was sent)
     */
    public static int restock(TweakSlots s, int slot, TweakClicks c) {
        if (!movable(s, slot)) {
            return 0;
        }
        String key = s.key(slot);
        int mine = s.side(slot);
        int remaining = s.count(slot);
        List<Integer> targets = new ArrayList<>();
        List<Integer> room = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < s.size() && total < remaining; i++) {
            if (s.side(i) != mine && key.equals(s.key(i)) && !s.output(i) && !s.locked(i)
                    && s.limit(i, key) > s.count(i)) {
                int free = s.limit(i, key) - s.count(i);
                targets.add(i);
                room.add(free);
                total += free;
            }
        }
        if (targets.isEmpty()) {
            return 0;
        }
        c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        int moved = 0;
        for (int t = 0; t < targets.size() && moved < remaining; t++) {
            c.click(targets.get(t), TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
            moved += Math.min(room.get(t), remaining - moved);
        }
        if (moved < remaining) {
            c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        }
        return moved;
    }

    /** Where the pointer is over a slot: the slot's index, or -1. */
    public interface SlotLocator {
        int at(double x, double y);
    }

    /**
     * Every slot the pointer crossed going from one position to the next, in order, without repeats in a row. The
     * path is sampled every {@code step} pixels so a fast move over several slots misses none of them.
     */
    public static List<Integer> crossed(double x0, double y0, double x1, double y1, double step, SlotLocator locator) {
        List<Integer> out = new ArrayList<>();
        double dist = Math.hypot(x1 - x0, y1 - y0);
        int samples = Math.max(1, (int) Math.ceil(dist / Math.max(1.0, step)));
        int last = -1;
        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            int slot = locator.at(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t);
            if (slot >= 0 && slot != last) {
                out.add(slot);
            }
            if (slot >= 0) {
                last = slot;
            }
        }
        return out;
    }

    /**
     * Ctrl+Shift+click: a queue of quick moves for every stack of the clicked item (same item, same components) in
     * the clicked slot's inventory. The target may use empty slots, as a normal quick move does. It stops when a
     * quick move moves nothing, which means the target is full. Run it a few clicks at a time.
     */
    public static final class MoveAllJob {
        private final List<Integer> queue = new ArrayList<>();
        private final String key;
        private int next;
        private boolean done;

        public MoveAllJob(TweakSlots s, int clicked) {
            this.key = s.key(clicked);
            if (key == null || !movable(s, clicked)) {
                done = true;
                return;
            }
            queue.add(clicked);
            int side = s.side(clicked);
            for (int i = 0; i < s.size(); i++) {
                if (i != clicked && s.side(i) == side && key.equals(s.key(i)) && movable(s, i)) {
                    queue.add(i);
                }
            }
        }

        public boolean done() {
            return done;
        }

        /** Sends up to {@code budget} quick moves. Returns true when the job is finished. */
        public boolean step(TweakSlots s, TweakClicks c, int budget) {
            int sent = 0;
            while (!done && sent < budget && next < queue.size()) {
                int slot = queue.get(next++);
                if (!key.equals(s.key(slot)) || !movable(s, slot)) {
                    continue;
                }
                int before = s.count(slot);
                c.click(slot, TweakClicks.LEFT, TweakClicks.Kind.QUICK_MOVE);
                sent++;
                if (s.key(slot) != null && s.count(slot) >= before) {
                    done = true;
                }
            }
            if (next >= queue.size()) {
                done = true;
            }
            return done;
        }
    }

    // ---- wheel ----

    /**
     * Scroll over a slot. One direction moves items from the slot to the other inventory, the other brings items of
     * the same kind from the other inventory into the slot; {@code options} says which is which. Scroll up is
     * positive. Does nothing over output slots or empty slots.
     *
     * @return the number of items moved with a full set of clicks
     */
    public static int wheel(TweakSlots s, int hovered, double scrollY, TweakConfig options, TweakClicks c) {
        if (scrollY == 0 || hovered < 0 || hovered >= s.size() || s.output(hovered) || s.key(hovered) == null) {
            return 0;
        }
        if (!hasOtherSide(s, hovered)) {
            return 0;
        }
        boolean scrollDown = scrollY < 0;
        boolean pushOnDown = switch (options.wheelScrollDirection()) {
            case NORMAL -> true;
            case INVERTED -> false;
            case POSITION_AWARE -> otherBelow(s, hovered);
            case POSITION_AWARE_INVERTED -> !otherBelow(s, hovered);
        };
        boolean push = scrollDown == pushOnDown;
        int notches = options.scrollItemScaling() == ItemScaling.ALWAYS_ONE ? 1
                : Math.max(1, Math.min(MAX_WHEEL_ITEMS, (int) Math.round(Math.abs(scrollY))));
        int moved = 0;
        for (int n = 0; n < notches; n++) {
            if (!(push ? pushOne(s, hovered, options.wheelSearchOrder(), c)
                    : pullOne(s, hovered, options.wheelSearchOrder(), c))) {
                break;
            }
            moved++;
        }
        return moved;
    }

    private static boolean hasOtherSide(TweakSlots s, int slot) {
        for (int i = 0; i < s.size(); i++) {
            if (s.side(i) != s.side(slot) && !s.output(i)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the other inventory sits lower on the screen than the slot's own. */
    static boolean otherBelow(TweakSlots s, int slot) {
        double own = 0;
        double other = 0;
        int ownN = 0;
        int otherN = 0;
        for (int i = 0; i < s.size(); i++) {
            if (s.output(i)) {
                continue;
            }
            if (s.side(i) == s.side(slot)) {
                own += s.y(i);
                ownN++;
            } else {
                other += s.y(i);
                otherN++;
            }
        }
        return ownN > 0 && otherN > 0 && other / otherN > own / ownN;
    }

    private static int at(int n, int k, SearchOrder order) {
        return order == SearchOrder.FIRST_TO_LAST ? k : n - 1 - k;
    }

    /** One item from the hovered slot into the other inventory: an existing stack first, then an empty slot. */
    private static boolean pushOne(TweakSlots s, int src, SearchOrder order, TweakClicks c) {
        if (!movable(s, src)) {
            return false;
        }
        String key = s.key(src);
        int target = -1;
        for (int pass = 0; pass < 2 && target < 0; pass++) {
            for (int k = 0; k < s.size() && target < 0; k++) {
                int i = at(s.size(), k, order);
                if (s.side(i) == s.side(src) || s.output(i) || s.locked(i)) {
                    continue;
                }
                boolean wanted = pass == 0 ? key.equals(s.key(i)) && s.limit(i, key) > s.count(i)
                        : s.key(i) == null && s.limit(i, key) > 0;
                if (wanted) {
                    target = i;
                }
            }
        }
        if (target < 0) {
            return false;
        }
        moveOne(src, target, c);
        return true;
    }

    /** One item of the hovered slot's kind from the other inventory into the hovered slot. */
    private static boolean pullOne(TweakSlots s, int dst, SearchOrder order, TweakClicks c) {
        String key = s.key(dst);
        if (key == null || s.locked(dst) || s.limit(dst, key) <= s.count(dst)) {
            return false;
        }
        for (int k = 0; k < s.size(); k++) {
            int i = at(s.size(), k, order);
            if (s.side(i) != s.side(dst) && key.equals(s.key(i)) && movable(s, i)) {
                moveOne(i, dst, c);
                return true;
            }
        }
        return false;
    }

    /** Pick the stack up, put one item down on the target, put the rest back. */
    private static void moveOne(int src, int dst, TweakClicks c) {
        c.click(src, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
        c.click(dst, TweakClicks.RIGHT, TweakClicks.Kind.PICKUP);
        c.click(src, TweakClicks.LEFT, TweakClicks.Kind.PICKUP);
    }
}
