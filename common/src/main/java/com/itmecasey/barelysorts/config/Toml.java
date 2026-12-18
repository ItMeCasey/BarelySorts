package com.itmecasey.barelysorts.config;

import com.itmecasey.barelysorts.tweaks.TweakConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes {@code barelysorts-client.toml} for loaders that have no config system of their own (Fabric), in
 * the same layout the Forge and NeoForge specs produce, so the file is the same everywhere.
 */
public final class Toml {
    private Toml() {
    }

    public static String write(SettingsCodec.Flat f) {
        StringBuilder b = new StringBuilder();
        b.append('#').append(SettingsSchema.PLAYER_COMMENT).append('\n').append("[player]\n");
        entry(b, SettingsSchema.METHOD_COMMENT, SettingsSchema.METHOD, quote(f.playerMethod()));
        entry(b, SettingsSchema.KEY_COMMENT, SettingsSchema.KEY, quote(f.playerKey()));
        entry(b, SettingsSchema.REPLACE_COMMENT, SettingsSchema.REPLACE_AT_ONE, String.valueOf(f.playerReplaceAtOne()));
        entry(b, SettingsSchema.LOCKED_COMMENT + " (0 to " + SettingsSchema.MAX_LOCK_ID + ")", SettingsSchema.LOCKED_SLOTS,
                list(f.playerLocked().stream().map(String::valueOf).toList()));
        b.append('\n').append('#').append(SettingsSchema.CONTAINERS_COMMENT).append('\n').append("[containers]\n");
        entry(b, SettingsSchema.CONTAINER_METHOD_COMMENT, SettingsSchema.METHOD, quote(f.containerMethod()));
        entry(b, SettingsSchema.CONTAINER_KEY_COMMENT, SettingsSchema.KEY, quote(f.containerKey()));
        entry(b, SettingsSchema.OVERRIDES_COMMENT, SettingsSchema.OVERRIDES,
                list(f.overrides().stream().map(Toml::quote).toList()));
        return b.toString();
    }

    public static SettingsCodec.Flat read(String text) {
        SettingsCodec.Flat d = SettingsCodec.Flat.defaults();
        String section = "";
        String pMethod = d.playerMethod();
        String pKey = d.playerKey();
        boolean replace = d.playerReplaceAtOne();
        List<Integer> locked = new ArrayList<>();
        String cMethod = d.containerMethod();
        String cKey = d.containerKey();
        List<String> overrides = new ArrayList<>();
        String[] rawLines = text.split("\\R");
        for (int n = 0; n < rawLines.length; n++) {
            String line = rawLines[n].strip();
            // An array may run over several lines; join them until the brackets balance.
            while (line.contains("=") && !line.startsWith("#") && depth(line) > 0 && n + 1 < rawLines.length) {
                line = line + " " + rawLines[++n].strip();
            }
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).strip();
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String name = line.substring(0, eq).strip();
            String value = line.substring(eq + 1).strip();
            boolean player = section.equals(SettingsSchema.PLAYER);
            boolean containers = section.equals(SettingsSchema.CONTAINERS);
            switch (name) {
                case SettingsSchema.METHOD -> {
                    if (player) {
                        pMethod = unquote(value);
                    } else if (containers) {
                        cMethod = unquote(value);
                    }
                }
                case SettingsSchema.KEY -> {
                    if (player) {
                        pKey = unquote(value);
                    } else if (containers) {
                        cKey = unquote(value);
                    }
                }
                case SettingsSchema.REPLACE_AT_ONE -> replace = player && Boolean.parseBoolean(value);
                case SettingsSchema.LOCKED_SLOTS -> {
                    if (player) {
                        for (String item : items(value)) {
                            locked.addAll(SettingsCodec.parseIds(item));
                        }
                    }
                }
                case SettingsSchema.OVERRIDES -> {
                    if (containers) {
                        for (String item : items(value)) {
                            overrides.add(unquote(item));
                        }
                    }
                }
                default -> {
                }
            }
        }
        return new SettingsCodec.Flat(pMethod, pKey, replace, locked, cMethod, cKey, overrides);
    }

    public static void save(Path file, SettingsCodec.Flat flat) throws IOException {
        save(file, flat, com.itmecasey.barelysorts.tweaks.TweakSettings.get());
    }

    public static void save(Path file, SettingsCodec.Flat flat, TweakConfig tweaks) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, write(flat) + "\n" + writeTweaks(tweaks));
    }

    /** The {@code [tweaks]} section, in the layout the Forge and NeoForge specs produce. */
    public static String writeTweaks(TweakConfig t) {
        StringBuilder b = new StringBuilder();
        b.append('#').append(TweakConfig.SECTION_COMMENT).append('\n').append('[').append(TweakConfig.SECTION).append("]\n");
        entry(b, TweakConfig.ENABLED_COMMENT, TweakConfig.ENABLED, String.valueOf(t.enabled()));
        entry(b, TweakConfig.RMB_COMMENT, TweakConfig.RMB, String.valueOf(t.rmbTweak()));
        entry(b, TweakConfig.LMB_WITH_ITEM_COMMENT, TweakConfig.LMB_WITH_ITEM, String.valueOf(t.lmbTweakWithItem()));
        entry(b, TweakConfig.LMB_WITHOUT_ITEM_COMMENT, TweakConfig.LMB_WITHOUT_ITEM, String.valueOf(t.lmbTweakWithoutItem()));
        entry(b, TweakConfig.WHEEL_COMMENT, TweakConfig.WHEEL, String.valueOf(t.wheelTweak()));
        entry(b, TweakConfig.CTRL_CLICK_COMMENT, TweakConfig.CTRL_CLICK, String.valueOf(t.ctrlClickRestock()));
        entry(b, TweakConfig.CTRL_SHIFT_CLICK_COMMENT, TweakConfig.CTRL_SHIFT_CLICK, String.valueOf(t.ctrlShiftClickMoveAll()));
        entry(b, TweakConfig.DIRECTION_COMMENT, TweakConfig.DIRECTION, quote(t.wheelScrollDirection().name()));
        entry(b, TweakConfig.ORDER_COMMENT, TweakConfig.ORDER, quote(t.wheelSearchOrder().name()));
        entry(b, TweakConfig.SCALING_COMMENT, TweakConfig.SCALING, quote(t.scrollItemScaling().name()));
        entry(b, TweakConfig.DEBUG_COMMENT, TweakConfig.DEBUG, String.valueOf(com.itmecasey.barelysorts.tweaks.TweakSettings.debug()));
        return b.toString();
    }

    /** The {@code [tweaks]} section of a file; missing or unreadable entries keep their defaults. */
    public static TweakConfig readTweaks(String text) {
        TweakConfig d = TweakConfig.defaults();
        boolean on = false;
        java.util.Map<String, String> v = new java.util.HashMap<>();
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                on = line.substring(1, line.length() - 1).strip().equals(TweakConfig.SECTION);
            } else if (on && !line.startsWith("#") && line.indexOf('=') > 0) {
                int eq = line.indexOf('=');
                v.put(line.substring(0, eq).strip(), unquote(line.substring(eq + 1)));
            }
        }
        return TweakConfig.of(flag(v, TweakConfig.ENABLED, d.enabled()), flag(v, TweakConfig.RMB, d.rmbTweak()),
                flag(v, TweakConfig.LMB_WITH_ITEM, d.lmbTweakWithItem()),
                flag(v, TweakConfig.LMB_WITHOUT_ITEM, d.lmbTweakWithoutItem()), flag(v, TweakConfig.WHEEL, d.wheelTweak()),
                flag(v, TweakConfig.CTRL_CLICK, d.ctrlClickRestock()),
                flag(v, TweakConfig.CTRL_SHIFT_CLICK, d.ctrlShiftClickMoveAll()),
                v.get(TweakConfig.DIRECTION), v.get(TweakConfig.ORDER), v.get(TweakConfig.SCALING));
    }

    /** The {@code debug} option of the {@code [tweaks]} section (false when missing). */
    public static boolean readDebug(String text) {
        boolean on = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                on = line.substring(1, line.length() - 1).strip().equals(TweakConfig.SECTION);
            } else if (on && line.startsWith(TweakConfig.DEBUG + " ") && line.indexOf('=') > 0) {
                return Boolean.parseBoolean(unquote(line.substring(line.indexOf('=') + 1)).strip());
            }
        }
        return false;
    }

    private static boolean flag(java.util.Map<String, String> v, String key, boolean fallback) {
        String s = v.get(key);
        return s == null ? fallback : Boolean.parseBoolean(s.strip());
    }

    private static int depth(String line) {
        int depth = 0;
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && (i == 0 || line.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            } else if (!quoted && c == '[') {
                depth++;
            } else if (!quoted && c == ']') {
                depth--;
            }
        }
        return depth;
    }

    private static void entry(StringBuilder b, String comment, String name, String value) {
        b.append('#').append(comment).append('\n').append(name).append(" = ").append(value).append('\n');
    }

    private static String quote(String s) {
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    private static String unquote(String s) {
        String t = s.strip();
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            t = t.substring(1, t.length() - 1);
        }
        return t.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static String list(List<String> items) {
        return "[" + String.join(", ", items) + "]";
    }

    /** The items of a one-line array like {@code ["a", "b"]} or {@code [1, 2]}; commas inside quotes stay. */
    private static List<String> items(String value) {
        String t = value.strip();
        if (t.startsWith("[")) {
            t = t.substring(1);
        }
        if (t.endsWith("]")) {
            t = t.substring(0, t.length() - 1);
        }
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '"' && (i == 0 || t.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            }
            if (c == ',' && !quoted) {
                out.add(cur.toString().strip());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (!cur.toString().isBlank()) {
            out.add(cur.toString().strip());
        }
        return out;
    }
}
