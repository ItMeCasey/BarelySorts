package com.itmecasey.barelysorts.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The one list of config keys, defaults, ranges and descriptions. Each loader layer builds its own config spec from
 * this (NeoForge {@code ModConfigSpec}, Forge {@code ForgeConfigSpec}); Fabric writes the same file layout itself.
 * The file is {@code config/barelysorts-client.toml}, a client-only config: sorting choices and locked slots are
 * kept by the client and sent to the server with each request.
 */
public final class SettingsSchema {
    public static final String FILE_NAME = "barelysorts-client.toml";
    public static final String LEGACY_FILE_NAME = "barelysorts.json";

    public static final String PLAYER = "player";
    public static final String CONTAINERS = "containers";

    public static final String METHOD = "method";
    public static final String KEY = "key";
    public static final String REPLACE_AT_ONE = "replaceAtOne";
    public static final String LOCKED_SLOTS = "lockedSlots";
    public static final String OVERRIDES = "overrides";

    // Not List.of: the config libraries ask these lists whether they contain null, which List.of answers with an exception.
    public static final List<String> METHODS = Collections.unmodifiableList(Arrays.asList("ROWS", "COLUMNS"));
    public static final List<String> KEYS = Collections.unmodifiableList(Arrays.asList("QUANTITY", "NAME", "MOD"));

    public static final String DEFAULT_METHOD = "ROWS";
    public static final String DEFAULT_KEY = "QUANTITY";

    /** Lock ids are inventory indexes or menu slot indexes, so they stay small. */
    public static final int MAX_LOCK_ID = 4096;

    public static final String PLAYER_COMMENT = "Your inventory (the 27 slots above the hotbar)";
    public static final String CONTAINERS_COMMENT = "Chests, barrels, shulker boxes and every other container";

    public static final String METHOD_COMMENT = "How sorted stacks fill the group: ROWS or COLUMNS";
    public static final String KEY_COMMENT = "What stacks are ordered by: QUANTITY, NAME or MOD";
    public static final String REPLACE_COMMENT = "Swap a tool in when the one in hand is at 1 durability";
    public static final String LOCKED_COMMENT = "Slot ids that keep their contents when you sort";
    public static final String CONTAINER_METHOD_COMMENT = "Sort method for containers without an entry in overrides";
    public static final String CONTAINER_KEY_COMMENT = "Sort key for containers without an entry in overrides";
    public static final String OVERRIDES_COMMENT = "Per container kind and size, written by the sort settings popup: "
            + "\"<menu id>#<slots>|<METHOD>|<KEY>|<locked slot ids, comma separated>\"";

    private SettingsSchema() {
    }
}
