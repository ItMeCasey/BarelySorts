package com.itmecasey.barelysorts.api;

/**
 * What a slot is, as far as the mouse tweaks go. On a menu that has its own click handling, only NORMAL slots that
 * are the player's inventory (or that a mod marked NORMAL) take part; OUTPUT, VIEW, GHOST and SKIP are never moved
 * from or into by any tweak.
 */
public enum TweakRole {
    /** A plain item slot: every tweak works. */
    NORMAL,
    /** Take-only result slot. */
    OUTPUT,
    /** A window onto items stored elsewhere (a terminal's item list). */
    VIEW,
    /** A filter or recipe ghost slot that does not hold real items. */
    GHOST,
    /** Leave this slot alone. */
    SKIP;

    public static TweakRole parse(String name) {
        for (TweakRole r : values()) {
            if (r.name().equalsIgnoreCase(name == null ? "" : name.strip())) {
                return r;
            }
        }
        return null;
    }
}
