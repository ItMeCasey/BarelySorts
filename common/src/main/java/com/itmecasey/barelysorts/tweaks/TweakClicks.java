package com.itmecasey.barelysorts.tweaks;

/** Where the tweak logic sends container clicks. The game adapter turns each one into a vanilla container click. */
public interface TweakClicks {
    /** The container click buttons (the game's own numbering, the same in every version). */
    int LEFT = 0;
    int RIGHT = 1;

    enum Kind { PICKUP, QUICK_MOVE }

    void click(int slot, int button, Kind kind);
}
