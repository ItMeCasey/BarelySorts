package com.itmecasey.barelysorts.tweaks;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Screens that asked for no mouse tweaks (through {@code BarelySortsApi}). A match is a menu type id, a full or simple
 * class name of the screen or its menu, or a pattern with a leading or trailing {@code *}.
 */
public final class TweakOptOut {
    /**
     * Screens whose slots are not plain inventory slots (virtual item lists, recipe grids with their own click rules)
     * start opted out: Barely Storage and Barely Crafting.
     */
    private static final List<String> PATTERNS = new CopyOnWriteArrayList<>(List.of(
            "com.itmecasey.barelystorage.*", "com.itmecasey.barelycrafting.*"));

    private TweakOptOut() {
    }

    public static void add(String match) {
        if (match != null && !match.isBlank()) {
            PATTERNS.add(match.strip());
        }
    }

    public static void clear() {
        PATTERNS.clear();
    }

    /** Whether any opt-out matches the menu type id or one of the class names (full names; simple names are tried too). */
    public static boolean matches(List<String> classNames, String typeId) {
        for (String pattern : PATTERNS) {
            if (matchesOne(pattern, typeId)) {
                return true;
            }
            for (String name : classNames) {
                if (matchesOne(pattern, name) || matchesOne(pattern, name.substring(name.lastIndexOf('.') + 1))) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean matchesOne(String pattern, String value) {
        if (value == null) {
            return false;
        }
        boolean lead = pattern.startsWith("*");
        boolean trail = pattern.endsWith("*") && pattern.length() > 1;
        String core = pattern.substring(lead ? 1 : 0, pattern.length() - (trail ? 1 : 0));
        if (lead && trail) {
            return value.contains(core);
        }
        if (lead) {
            return value.endsWith(core);
        }
        if (trail) {
            return value.startsWith(core);
        }
        return value.equals(core);
    }
}
