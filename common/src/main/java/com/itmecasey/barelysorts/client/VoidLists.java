package com.itmecasey.barelysorts.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.VoidIds;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The void lists the player chose, one per inventory group, under the same keys as the group settings ("player", or a
 * container kind and size). Kept in {@code config/barelysorts-void.json}, loaded the first time it is needed.
 */
public final class VoidLists {
    public static final String FILE_NAME = "barelysorts-void.json";
    private static final Type FILE_TYPE = new TypeToken<Map<String, List<String>>>() {
    }.getType();

    private static Map<String, List<String>> lists;

    private VoidLists() {
    }

    private static Path file() {
        return Platform.configDir().resolve(FILE_NAME);
    }

    private static synchronized Map<String, List<String>> lists() {
        if (lists == null) {
            lists = new LinkedHashMap<>();
            Path file = file();
            if (Files.isRegularFile(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    Map<String, List<String>> loaded = new Gson().fromJson(reader, FILE_TYPE);
                    if (loaded != null) {
                        loaded.forEach((key, ids) -> {
                            List<String> clean = VoidIds.clean(ids);
                            if (!clean.isEmpty()) {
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
            Files.createDirectories(file().getParent());
            try (Writer writer = Files.newBufferedWriter(file())) {
                new Gson().toJson(lists, FILE_TYPE, writer);
            }
        } catch (IOException e) {
            // The lists still work for this session; they just will not survive a restart.
        }
    }
}
