package com.itmecasey.barelysorts.tweaks;

/** Which way the wheel moves items. Position aware: scrolling down sends items down the screen, up sends them up. */
public enum WheelDirection {
    NORMAL, INVERTED, POSITION_AWARE, POSITION_AWARE_INVERTED;

    public static WheelDirection parse(String s) {
        return parseOr(s, NORMAL);
    }

    static WheelDirection parseOr(String s, WheelDirection fallback) {
        for (WheelDirection d : values()) {
            if (d.name().equalsIgnoreCase(s)) {
                return d;
            }
        }
        return fallback;
    }
}
