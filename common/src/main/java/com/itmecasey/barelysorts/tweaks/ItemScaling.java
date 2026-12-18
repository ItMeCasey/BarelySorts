package com.itmecasey.barelysorts.tweaks;

/** How many items one wheel notch moves: always one, or as many as the scroll amount (smooth wheels). */
public enum ItemScaling {
    ALWAYS_ONE, PROPORTIONAL;

    public static ItemScaling parse(String s) {
        for (ItemScaling d : values()) {
            if (d.name().equalsIgnoreCase(s)) {
                return d;
            }
        }
        return PROPORTIONAL;
    }
}
