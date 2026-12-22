package com.itmecasey.barelysorts.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.VoidIds;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The void lists the player chose, one per inventory group, under the same keys as the group settings ("player", or a
 * container kind and size). Each world has its own: a single player world keeps them in its save folder, a server's are
 * kept in {@code config/barelysorts-void/}. Voiding can be switched off without losing the lists.
 */
public final class VoidLists {
    public static final String FILE_NAME = "barelysorts-void.json";
    private static final String SERVER_DIR = "barelysorts-void";
    /** A key no group has; its presence in the file means voiding is switched off. */
    private static final String OFF = "#off";
    private static final Type FILE_TYPE = new TypeToken<Map<String, List<String>>>() {
    }.getType();

    private static Map<String, List<String>> lists;
    private static Path loaded;

    private VoidLists() {
    }

    private static Path file() {
        Minecraft client = Minecraft.getInstance();
        if (client.getSingleplayerServer() != null) {
            return client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve(FILE_NAME);
        }
        String server = client.getCurrentServer() == null ? "unknown" : client.getCurrentServer().ip;
        return Platform.configDir().resolve(SERVER_DIR)
                .resolve(server.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.-]", "_") + ".json");
    }

    private static synchronized Map<String, List<String>> lists() {
        Path file = file();
        if (lists == null || !file.equals(loaded)) {
            lists = new LinkedHashMap<>();
            loaded = file;
            adoptShared(file);
            if (Files.isRegularFile(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Map<String, List<String>> read = new Gson().fromJson(reader, FILE_TYPE);
                    if (read != null) {
                        read.forEach((key, ids) -> {
                            List<String> clean = VoidIds.clean(ids);
                            if (OFF.equals(key)) {
                                lists.put(OFF, List.of());
                            } else if (!clean.isEmpty()) {
                                lists.put(key, clean);
                            }
                        });
                    }
                } catch (IOException | RuntimeException e) {
                    // An unreadable file gives empty lists; the next change writes a fresh one.
                }
            }
        }
        return lists;
    }

    /** Reads the file again on the next use. Called on join: a new world can have the path of a deleted one. */
    public static synchronized void reload() {
        lists = null;
    }

    /** Lists used to be shared by every world. The first world opened after that takes them over. */
    private static void adoptShared(Path file) {
        Path shared = Platform.configDir().resolve(FILE_NAME);
        if (Files.isRegularFile(shared) && !Files.exists(file)) {
            try {
                Files.createDirectories(file.getParent());
                Files.move(shared, file);
            } catch (IOException e) {
                // Stays where it was; this world starts empty.
            }
        }
    }

    /** Whether voiding is switched on in this world (it is unless the player switched it off). */
    public static synchronized boolean enabled() {
        return !lists().containsKey(OFF);
    }

    public static synchronized void setEnabled(boolean enabled) {
        if (enabled) {
            lists().remove(OFF);
        } else {
            lists().put(OFF, List.of());
        }
        save();
    }

    /** What is really voided for a group: its list, or nothing while voiding is off. */
    public static synchronized List<String> active(String groupKey) {
        return enabled() ? get(groupKey) : List.of();
    }

    /** The item ids on a group's list, in the order they were added. */
    public static synchronized List<String> get(String groupKey) {
        return List.copyOf(lists().getOrDefault(groupKey, List.of()));
    }

    public static synchronized boolean contains(String groupKey, String itemId) {
        return lists().getOrDefault(groupKey, List.of()).contains(itemId);
    }

    /** Adds an item to a group's list. Returns false when it is already there, invalid, or the list is full. */
    public static synchronized boolean add(String groupKey, String itemId) {
        if (!VoidIds.valid(itemId)) {
            return false;
        }
        List<String> list = new ArrayList<>(lists().getOrDefault(groupKey, List.of()));
        if (list.contains(itemId) || list.size() >= VoidIds.MAX_IDS) {
            return false;
        }
        list.add(itemId);
        lists().put(groupKey, list);
        save();
        return true;
    }

    public static synchronized void remove(String groupKey, String itemId) {
        List<String> list = new ArrayList<>(lists().getOrDefault(groupKey, List.of()));
        if (list.remove(itemId)) {
            if (list.isEmpty()) {
                lists().remove(groupKey);
            } else {
                lists().put(groupKey, list);
            }
            save();
        }
    }

    public static synchronized void clear(String groupKey) {
        if (lists().remove(groupKey) != null) {
            save();
        }
    }

    private static void save() {
        try {
            Files.createDirectories(loaded.getParent());
            try (Writer writer = Files.newBufferedWriter(loaded)) {
                new Gson().toJson(lists, FILE_TYPE, writer);
            }
        } catch (IOException e) {
            // The lists still work for this session; they just will not survive a restart.
        }
    }
}
