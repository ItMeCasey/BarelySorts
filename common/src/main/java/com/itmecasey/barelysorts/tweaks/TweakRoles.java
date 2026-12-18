package com.itmecasey.barelysorts.tweaks;

import com.itmecasey.barelysorts.api.TweakRole;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Slot roles other mods registered by slot class name (a full or simple name, or a pattern with a leading or trailing {@code *}). */
public final class TweakRoles {
    private record Entry(String match, TweakRole role) {
    }

    private static final List<Entry> ENTRIES = new CopyOnWriteArrayList<>();

    private TweakRoles() {
    }

    public static void clear() {
        ENTRIES.clear();
    }

    public static void add(String match, TweakRole role) {
        if (match != null && !match.isBlank() && role != null) {
            ENTRIES.add(new Entry(match.strip(), role));
        }
    }

    /** The role registered for a slot class (any of its class names), or null when none is. */
    public static TweakRole find(List<String> classNames) {
        for (Entry e : ENTRIES) {
            for (String name : classNames) {
                if (TweakOptOut.matchesOne(e.match(), name)
                        || TweakOptOut.matchesOne(e.match(), name.substring(name.lastIndexOf('.') + 1))) {
                    return e.role();
                }
            }
        }
        return null;
    }
}
