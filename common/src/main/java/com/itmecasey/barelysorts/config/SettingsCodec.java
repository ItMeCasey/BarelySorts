package com.itmecasey.barelysorts.config;

import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.SortKey;
import com.itmecasey.barelysorts.SortMethod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the per-group settings map the client works with into the flat values the config file holds, and back. Pure
 * Java, so it is unit tested and shared by every loader layer.
 */
public final class SettingsCodec {
    /** Key of the settings used for containers that have no entry of their own. */
    public static final String CONTAINER_DEFAULT = "*";
    public static final String PLAYER_KEY = "player";

    /** The values as the config file stores them. */
    public record Flat(String playerMethod, String playerKey, boolean playerReplaceAtOne, List<Integer> playerLocked,
                       String containerMethod, String containerKey, List<String> overrides) {
        public static Flat defaults() {
            return encode(new LinkedHashMap<>());
        }
    }

    private SettingsCodec() {
    }

    public static Flat encode(Map<String, GroupSettings> groups) {
        GroupSettings player = groups.getOrDefault(PLAYER_KEY, GroupSettings.DEFAULT);
        GroupSettings containers = groups.getOrDefault(CONTAINER_DEFAULT, GroupSettings.DEFAULT);
        List<String> overrides = new ArrayList<>();
        for (Map.Entry<String, GroupSettings> e : groups.entrySet()) {
            if (e.getKey().equals(PLAYER_KEY) || e.getKey().equals(CONTAINER_DEFAULT)) {
                continue;
            }
            GroupSettings s = e.getValue();
            overrides.add(e.getKey() + "|" + s.method().name() + "|" + s.key().name() + "|"
                    + String.join(",", s.lockedSlots().stream().map(String::valueOf).toList()));
        }
        return new Flat(player.method().name(), player.key().name(), player.replaceAtOne(), player.lockedSlots(),
                containers.method().name(), containers.key().name(), overrides);
    }

    public static Map<String, GroupSettings> decode(Flat flat) {
        Map<String, GroupSettings> groups = new LinkedHashMap<>();
        groups.put(PLAYER_KEY, new GroupSettings(SortMethod.parse(flat.playerMethod()), SortKey.parse(flat.playerKey()),
                flat.playerLocked(), flat.playerReplaceAtOne()));
        groups.put(CONTAINER_DEFAULT, new GroupSettings(SortMethod.parse(flat.containerMethod()),
                SortKey.parse(flat.containerKey()), List.of(), false));
        for (String line : flat.overrides()) {
            String[] parts = line.split("\\|", -1);
            if (parts.length < 3 || parts[0].isBlank()) {
                continue;
            }
            groups.put(parts[0], new GroupSettings(SortMethod.parse(parts[1]), SortKey.parse(parts[2]),
                    parts.length > 3 ? parseIds(parts[3]) : List.of(), false));
        }
        return groups;
    }

    public static List<Integer> parseIds(String csv) {
        List<Integer> ids = new ArrayList<>();
        for (String part : csv.split(",")) {
            try {
                ids.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException e) {
                // Skip anything that is not a number.
            }
        }
        return ids;
    }
}
