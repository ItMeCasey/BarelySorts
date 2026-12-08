package com.itmecasey.barelysorts.menus;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelysorts.Platform;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.logging.Logger;

/**
 * Menu rules declared in JSON, so a mod needs no code and no compile dependency: a file named
 * {@value #RESOURCE} at the root of the mod's jar, and the player's own {@code config/barelysorts-menus.json}.
 * Both have the same shape:
 *
 * <pre>
 * { "menus": [
 *   { "match": "com.example.mod.menu.StationMenu", "show": [] },
 *   { "match": "mymod:crate", "show": ["container"] },
 *   { "match": "mymod:backpack" }
 * ] }
 * </pre>
 *
 * {@code show} lists the groups that keep their buttons ({@code player}, {@code container}); {@code []} hides all of
 * them, and leaving it out shows both (which also overrides Barely Sorts' own exclusions). Files are read once, on
 * first use, after every mod has loaded. A bad file or entry is logged in one line and skipped.
 */
public final class MenuRuleFiles {
    private static final Logger LOG = Logger.getLogger("barelysorts");

    /** The file a mod puts at the root of its jar. */
    public static final String RESOURCE = "barelysorts.menus.json";
    /** The player's file in the config folder. */
    public static final String CONFIG_FILE = "barelysorts-menus.json";

    private static boolean loaded;

    private MenuRuleFiles() {
    }

    /** Reads the mod jars' files and the config file, once. Safe to call from any thread, any number of times. */
    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            Enumeration<URL> found = MenuRuleFiles.class.getClassLoader().getResources(RESOURCE);
            while (found.hasMoreElements()) {
                URL url = found.nextElement();
                try (InputStream in = url.openStream()) {
                    parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), MenuRules.Source.MOD, url.toString());
                } catch (IOException e) {
                    LOG.warning("Barely Sorts: could not read " + url + ": " + e);
                }
            }
        } catch (IOException e) {
            LOG.warning("Barely Sorts: could not look for " + RESOURCE + ": " + e);
        }
        try {
            Path file = Platform.configDir().resolve(CONFIG_FILE);
            if (Files.isRegularFile(file)) {
                parse(Files.readString(file, StandardCharsets.UTF_8), MenuRules.Source.CONFIG, file.toString());
            }
        } catch (IOException | RuntimeException e) {
            LOG.warning("Barely Sorts: could not read " + CONFIG_FILE + ": " + e);
        }
    }

    /** For tests: read the files again next time. */
    public static synchronized void forget() {
        loaded = false;
    }

    /** Adds the rules in one file's text; returns how many were added. */
    public static int parse(String json, MenuRules.Source source, String origin) {
        int added = 0;
        try {
            JsonElement root = JsonParser.parseString(json);
            JsonArray menus = root.isJsonObject() && root.getAsJsonObject().has("menus")
                    && root.getAsJsonObject().get("menus").isJsonArray()
                    ? root.getAsJsonObject().getAsJsonArray("menus") : null;
            if (menus == null) {
                LOG.warning("Barely Sorts: " + origin + " has no \"menus\" list; ignored");
                return 0;
            }
            for (JsonElement element : menus) {
                if (!element.isJsonObject() || !element.getAsJsonObject().has("match")
                        || !element.getAsJsonObject().get("match").isJsonPrimitive()) {
                    LOG.warning("Barely Sorts: an entry in " + origin + " has no \"match\"; skipped");
                    continue;
                }
                JsonObject entry = element.getAsJsonObject();
                List<String> show = new ArrayList<>();
                if (entry.has("show") && entry.get("show").isJsonArray()) {
                    for (JsonElement group : entry.getAsJsonArray("show")) {
                        show.add(group.isJsonPrimitive() ? group.getAsString() : "");
                    }
                } else if (entry.has("show")) {
                    LOG.warning("Barely Sorts: \"show\" in " + origin + " must be a list; skipped "
                            + entry.get("match"));
                    continue;
                } else {
                    show.add(MenuRules.PLAYER);
                    show.add(MenuRules.CONTAINER);
                }
                MenuRules.add(source, origin, entry.get("match").getAsString(), show);
                added++;
            }
        } catch (RuntimeException e) {
            LOG.warning("Barely Sorts: could not parse " + origin + ": " + e);
        }
        return added;
    }
}
