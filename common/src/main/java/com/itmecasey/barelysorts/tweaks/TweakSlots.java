package com.itmecasey.barelysorts.tweaks;

/**
 * What the tweak logic needs to know about a menu's slots, with no Minecraft types so it can be unit tested. The game
 * adapter reads the live menu; every read reflects the clicks already made, because the client applies a click to
 * its own copy of the menu as soon as it is sent.
 */
public interface TweakSlots {
    int size();

    /** What the stack is (item and components), or null when the slot is empty. */
    String key(int slot);

    int count(int slot);

    /**
     * How many items of {@code key} the slot can hold in total (the smaller of the slot's own limit and the item's
     * stack size), or 0 when the slot refuses the item.
     */
    int limit(int slot, String key);

    /** Which inventory the slot belongs to; slots with the same number share one inventory. */
    int side(int slot);

    /** The slot's top edge on the screen, used to tell which inventory is above the other. */
    int y(int slot);

    /** Output-only slot (crafting result and the like): never moved from or into by the tweaks. */
    boolean output(int slot);

    /** Whether the player may take items out of the slot. */
    boolean canTake(int slot);

    /** Locked by the player in the sort settings: never gives up or receives items. */
    boolean locked(int slot);
}
