package com.itmecasey.barelysorts.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The mod's own version, read from whichever loader metadata file the jar carries; "unknown" if none can be read. */
public final class ModVersion {
    private static final Pattern TOML = Pattern.compile("(?m)^\\s*version\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern JSON = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]+)\"");

    private ModVersion() {
    }

    public static String read() {
        String[] files = {"/META-INF/neoforge.mods.toml", "/META-INF/mods.toml", "/fabric.mod.json"};
        for (String file : files) {
            try (InputStream in = ModVersion.class.getResourceAsStream(file)) {
                if (in == null) {
                    continue;
                }
                Matcher m = (file.endsWith(".json") ? JSON : TOML).matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                if (m.find()) {
                    return m.group(1);
                }
            } catch (IOException e) {
                // Try the next file.
            }
        }
        return "unknown";
    }
}
