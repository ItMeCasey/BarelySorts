package com.itmecasey.barelysorts.client;

import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.config.SettingsCodec;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-group settings the client works with. They live in the loader's own config file
 * ({@code config/barelysorts-client.toml}); each loader layer pushes the values in with {@link #replaceAll} when the
 * config loads or reloads, and gets them back through the {@link Store} whenever one changes.
 */
public final class ClientSettings {
    /** Writes the settings back to the loader's config. */
    public interface Store {
        void save(Map<String, GroupSettings> all);
    }

    private static Map<String, GroupSettings> groups = new HashMap<>();
    private static Store store = all -> {
    };

    private ClientSettings() {
    }

    public static synchronized void setStore(Store newStore) {
        store = newStore;
    }

    /** Replaces everything with what the config holds (load, reload, or the first import of an old file). */
    public static synchronized void replaceAll(Map<String, GroupSettings> loaded) {
        groups = new HashMap<>(loaded);
    }

    public static synchronized Map<String, GroupSettings> all() {
        return new HashMap<>(groups);
    }

    public static synchronized GroupSettings get(String groupKey) {
        GroupSettings own = groups.get(groupKey);
        if (own != null) {
            return own;
        }
        // A container with no entry of its own uses the container defaults from the config.
        return groups.getOrDefault(SettingsCodec.CONTAINER_DEFAULT, GroupSettings.DEFAULT)
                .withReplaceAtOne(false);
    }

    public static synchronized void put(String groupKey, GroupSettings settings) {
        groups.put(groupKey, settings);
        store.save(new HashMap<>(groups));
    }
}
