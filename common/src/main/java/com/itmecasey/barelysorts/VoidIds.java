package com.itmecasey.barelysorts;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The void list travels in a request, and is saved, as comma-separated item ids ("minecraft:dirt,mymod:thing"). This
 * reads and writes that text without touching any Minecraft class, so it can be tested on its own, and a bad value from
 * a client can never throw.
 */
public final class VoidIds {
    /** The most ids one list holds; the rest of a longer list is ignored. */
    public static final int MAX_IDS = 450;
    private static final int MAX_ID_LENGTH = 100;

    private VoidIds() {
    }

    /** Whether the text looks like an item id: {@code namespace:path}, lower case, no spaces or commas. */
    public static boolean valid(String id) {
        if (id == null || id.length() > MAX_ID_LENGTH) {
            return false;
        }
        int colon = id.indexOf(':');
        if (colon <= 0 || colon == id.length() - 1 || id.indexOf(':', colon + 1) >= 0) {
            return false;
        }
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.'
                    || c == ':' || (c == '/' && i > colon);
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** The valid ids in the text, in order, without duplicates. Blanks and anything else are skipped. */
    public static Set<String> parse(String csv) {
        Set<String> out = new LinkedHashSet<>();
        if (csv == null || csv.isEmpty()) {
            return out;
        }
        for (String part : csv.split(",")) {
            String id = part.trim();
            if (valid(id)) {
                out.add(id);
                if (out.size() >= MAX_IDS) {
                    break;
                }
            }
        }
        return out;
    }

    public static String join(List<String> ids) {
        return String.join(",", ids);
    }

    /** The valid ids of a list, without duplicates, as a list that can be changed. */
    public static List<String> clean(List<String> ids) {
        List<String> out = new ArrayList<>();
        if (ids == null) {
            return out;
        }
        for (String id : ids) {
            if (valid(id) && !out.contains(id) && out.size() < MAX_IDS) {
                out.add(id);
            }
        }
        return out;
    }
}
