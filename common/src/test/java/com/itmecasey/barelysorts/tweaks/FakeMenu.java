package com.itmecasey.barelysorts.tweaks;

import java.util.ArrayList;
import java.util.List;

/** A small stand-in for a menu that follows the vanilla click rules closely enough to check the tweaks. */
final class FakeMenu implements TweakSlots, TweakClicks {
    static final int MAX = 64;

    final List<String> keys = new ArrayList<>();
    final List<Integer> counts = new ArrayList<>();
    final List<Integer> sides = new ArrayList<>();
    final List<Integer> ys = new ArrayList<>();
    final List<Boolean> outputs = new ArrayList<>();
    final List<Boolean> lockedFlags = new ArrayList<>();
    final List<Integer> limits = new ArrayList<>();
    String cursorKey;
    int cursorCount;
    int clicks;

    /** Adds a slot: side 0 is the player, side 1 the chest. */
    FakeMenu slot(int side, int y, String key, int count) {
        keys.add(count == 0 ? null : key);
        counts.add(count);
        sides.add(side);
        ys.add(y);
        outputs.add(false);
        lockedFlags.add(false);
        limits.add(MAX);
        return this;
    }

    FakeMenu asOutput(int slot) {
        outputs.set(slot, true);
        return this;
    }

    FakeMenu asLocked(int slot) {
        lockedFlags.set(slot, true);
        return this;
    }

    FakeMenu withLimit(int slot, int limit) {
        limits.set(slot, limit);
        return this;
    }

    int total(String key) {
        int n = 0;
        for (int i = 0; i < size(); i++) {
            if (key.equals(keys.get(i))) {
                n += counts.get(i);
            }
        }
        return n + (key.equals(cursorKey) ? cursorCount : 0);
    }

    @Override public int size() { return keys.size(); }
    @Override public String key(int slot) { return keys.get(slot); }
    @Override public int count(int slot) { return counts.get(slot); }
    @Override public int limit(int slot, String key) { return outputs.get(slot) ? 0 : limits.get(slot); }
    @Override public int side(int slot) { return sides.get(slot); }
    @Override public int y(int slot) { return ys.get(slot); }
    @Override public boolean output(int slot) { return outputs.get(slot); }
    @Override public boolean canTake(int slot) { return true; }
    @Override public boolean locked(int slot) { return lockedFlags.get(slot); }

    private void set(int slot, String key, int count) {
        keys.set(slot, count == 0 ? null : key);
        counts.set(slot, count);
    }

    @Override
    public void click(int slot, int button, Kind kind) {
        clicks++;
        String k = keys.get(slot);
        int n = counts.get(slot);
        if (kind == Kind.QUICK_MOVE) {
            quickMove(slot);
            return;
        }
        if (button == LEFT) {
            if (cursorKey == null) {
                cursorKey = k;
                cursorCount = n;
                set(slot, null, 0);
            } else if (k == null) {
                int put = Math.min(cursorCount, limits.get(slot));
                set(slot, cursorKey, put);
                cursorCount -= put;
            } else if (k.equals(cursorKey)) {
                int put = Math.min(cursorCount, Math.max(0, limits.get(slot) - n));
                set(slot, k, n + put);
                cursorCount -= put;
            } else {
                set(slot, cursorKey, cursorCount);
                cursorKey = k;
                cursorCount = n;
            }
        } else {
            if (cursorKey == null) {
                int take = (n + 1) / 2;
                cursorKey = k;
                cursorCount = take;
                set(slot, k, n - take);
            } else if ((k == null || k.equals(cursorKey)) && n < limits.get(slot)) {
                set(slot, cursorKey, n + 1);
                cursorCount--;
            }
        }
        if (cursorCount <= 0) {
            cursorKey = null;
            cursorCount = 0;
        }
    }

    private void quickMove(int slot) {
        String k = keys.get(slot);
        int n = counts.get(slot);
        if (k == null) {
            return;
        }
        for (int pass = 0; pass < 2 && n > 0; pass++) {
            for (int i = 0; i < size() && n > 0; i++) {
                if (sides.get(i).equals(sides.get(slot)) || outputs.get(i) || lockedFlags.get(i)) {
                    continue;
                }
                boolean fits = pass == 0 ? k.equals(keys.get(i)) : keys.get(i) == null;
                if (fits) {
                    int room = limits.get(i) - counts.get(i);
                    int put = Math.min(room, n);
                    if (put > 0) {
                        set(i, k, counts.get(i) + put);
                        n -= put;
                    }
                }
            }
        }
        set(slot, k, n);
    }
}
