package com.itmecasey.barelysorts.tweaks;

import com.itmecasey.barelysorts.api.TweakRole;

import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/**
 * Applies {@link TweakRules} to a menu's slots: a slot that may not take part reads as an output slot that accepts
 * nothing, so no tweak moves from it or into it. With the custom slots out of the way, what is left on a menu with
 * its own click handling is the player's inventory, which only quick moves (and the cursor drags) can use.
 */
public final class GuardedSlots implements TweakSlots {
    private final TweakSlots inner;
    private final boolean customClicks;
    private final IntPredicate playerInventory;
    private final IntFunction<TweakRole> explicitRole;

    public GuardedSlots(TweakSlots inner, boolean customClicks, IntPredicate playerInventory,
                        IntFunction<TweakRole> explicitRole) {
        this.inner = inner;
        this.customClicks = customClicks;
        this.playerInventory = playerInventory;
        this.explicitRole = explicitRole;
    }

    private boolean allowed(int slot) {
        return TweakRules.usable(customClicks, playerInventory.test(slot), explicitRole.apply(slot));
    }

    @Override public int size() { return inner.size(); }
    @Override public String key(int slot) { return inner.key(slot); }
    @Override public int count(int slot) { return inner.count(slot); }
    @Override public int limit(int slot, String key) { return allowed(slot) ? inner.limit(slot, key) : 0; }
    @Override public int side(int slot) { return inner.side(slot); }
    @Override public int y(int slot) { return inner.y(slot); }
    @Override public boolean output(int slot) { return !allowed(slot) || inner.output(slot); }
    @Override public boolean canTake(int slot) { return allowed(slot) && inner.canTake(slot); }
    @Override public boolean locked(int slot) { return inner.locked(slot); }
}
