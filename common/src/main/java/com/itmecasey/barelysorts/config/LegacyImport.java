package com.itmecasey.barelysorts.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.SortKey;
import com.itmecasey.barelysorts.SortMethod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the old hand-written {@code config/barelysorts.json} once, when the new {@code barelysorts-client.toml} does
 * not exist yet. Every released version (2026.11.1 to 2026.11.5, all loaders and Minecraft versions) wrote this one
 * file in one shape: an object with one entry per group, named {@code player} or by container kind and size
 * ({@code minecraft:generic_9x3#63}); each entry has {@code method}, {@code key}, {@code lockedSlots} and
 * {@code replaceAtOne}. The old file is only read: it is never changed, moved or deleted. Anything unusable falls
 * back to the default and is logged.
 */
public final class LegacyImport {

    /** What was imported, and a line for everything that was migrated, defaulted or clamped. */
    public record Result(Map<String, GroupSettings> groups, List<String> log) {
        /** True when every entry and value was read as it stood, so the old file is safe to move to a backup. */
        public boolean clean() {
            return log.stream().allMatch(line -> line.startsWith("imported "));
        }
    }

    private LegacyImport() {
    }

    /** The old settings, or null when there is nothing to import (the new file exists, no old file, or it is unusable). */
    public static Map<String, GroupSettings> pending(Path configDir) {
        Result result = pendingResult(configDir);
        return result == null ? null : result.groups();
    }

    public static Result pendingResult(Path configDir) {
        Path legacy = configDir.resolve(SettingsSchema.LEGACY_FILE_NAME);
        if (Files.exists(configDir.resolve(SettingsSchema.FILE_NAME)) || !Files.isRegularFile(legacy)) {
            return null;
        }
        List<String> log = new ArrayList<>();
        String text;
        try {
            text = Files.readString(legacy);
        } catch (IOException e) {
            Log.warn("Barely Sorts: could not read the old " + SettingsSchema.LEGACY_FILE_NAME + ": " + e);
            return null;
        }
        Map<String, GroupSettings> groups = parse(text, log);
        for (String line : log) {
            Log.info("Barely Sorts: migrating " + SettingsSchema.LEGACY_FILE_NAME + ": " + line);
        }
        return groups == null ? null : new Result(groups, log);
    }

    /** Parses the old file's text. Returns null for empty or corrupt text (logged), so the defaults stay. */
    public static Map<String, GroupSettings> parse(String text, List<String> log) {
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                log.add("the file is empty or not an object; using the defaults");
                return null;
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            log.add("the file is corrupt (" + e.getMessage() + "); using the defaults");
            return null;
        }
        Map<String, GroupSettings> groups = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            String name = entry.getKey();
            if (name.contains("|") || name.isBlank() || name.equals(SettingsCodec.CONTAINER_DEFAULT)) {
                log.add("ignored an entry named \"" + name + "\" (not a usable group name)");
                continue;
            }
            if (!entry.getValue().isJsonObject()) {
                log.add("ignored \"" + name + "\" (not an object)");
                continue;
            }
            groups.put(name, group(name, entry.getValue().getAsJsonObject(), log));
        }
        if (groups.isEmpty()) {
            log.add("nothing in the file to import; using the defaults");
            return null;
        }
        log.add("imported " + groups.size() + (groups.size() == 1 ? " group" : " groups"));
        return groups;
    }

    private static GroupSettings group(String name, JsonObject o, List<String> log) {
        SortMethod method = SortMethod.ROWS;
        SortKey key = SortKey.QUANTITY;
        boolean replace = false;
        List<Integer> locked = new ArrayList<>();
        if (o.has("method")) {
            String v = text(o.get("method"));
            if (v != null && SettingsSchema.METHODS.contains(v)) {
                method = SortMethod.valueOf(v);
            } else {
                log.add(name + ": method " + o.get("method") + " is not valid; using " + SettingsSchema.DEFAULT_METHOD);
            }
        }
        if (o.has("key")) {
            String v = text(o.get("key"));
            if (v != null && SettingsSchema.KEYS.contains(v)) {
                key = SortKey.valueOf(v);
            } else {
                log.add(name + ": key " + o.get("key") + " is not valid; using " + SettingsSchema.DEFAULT_KEY);
            }
        }
        if (o.has("replaceAtOne")) {
            JsonElement v = o.get("replaceAtOne");
            if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean()) {
                replace = v.getAsBoolean();
            } else {
                log.add(name + ": replaceAtOne " + v + " is not true or false; using false");
            }
        }
        if (o.has("lockedSlots")) {
            JsonElement v = o.get("lockedSlots");
            if (v.isJsonArray()) {
                JsonArray array = v.getAsJsonArray();
                for (JsonElement item : array) {
                    Integer id = integer(item);
                    if (id == null) {
                        log.add(name + ": locked slot " + item + " is not a whole number; skipped");
                        continue;
                    }
                    int clamped = Math.max(0, Math.min(SettingsSchema.MAX_LOCK_ID, id));
                    if (clamped != id) {
                        log.add(name + ": locked slot " + id + " is outside 0 to " + SettingsSchema.MAX_LOCK_ID
                                + "; clamped to " + clamped);
                    }
                    if (!locked.contains(clamped)) {
                        locked.add(clamped);
                    }
                }
            } else {
                log.add(name + ": lockedSlots " + v + " is not a list; using none");
            }
        }
        return new GroupSettings(method, key, locked, replace);
    }

    private static String text(JsonElement e) {
        return e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }

    private static Integer integer(JsonElement e) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
            return null;
        }
        double d = e.getAsDouble();
        return d == Math.rint(d) && Math.abs(d) < Integer.MAX_VALUE ? (int) d : null;
    }
}
