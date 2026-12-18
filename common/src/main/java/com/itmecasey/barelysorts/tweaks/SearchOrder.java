package com.itmecasey.barelysorts.tweaks;

/** The order the wheel looks through slots for a stack to take from or a place to put items. */
public enum SearchOrder {
    FIRST_TO_LAST, LAST_TO_FIRST;

    public static SearchOrder parse(String s) {
        for (SearchOrder d : values()) {
            if (d.name().equalsIgnoreCase(s)) {
                return d;
            }
        }
        return FIRST_TO_LAST;
    }
}
