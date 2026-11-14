package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.config.SettingsCodec;
import com.itmecasey.barelysorts.config.SettingsSchema;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** The NeoForge client config, built from the shared {@link SettingsSchema}: {@code config/barelysorts-client.toml}. */
final class NeoForgeConfig {
    static final ModConfigSpec SPEC;

    private static final ModConfigSpec.ConfigValue<String> PLAYER_METHOD;
    private static final ModConfigSpec.ConfigValue<String> PLAYER_KEY;
    private static final ModConfigSpec.BooleanValue PLAYER_REPLACE;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> PLAYER_LOCKED;
    private static final ModConfigSpec.ConfigValue<String> CONTAINER_METHOD;
    private static final ModConfigSpec.ConfigValue<String> CONTAINER_KEY;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> OVERRIDES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment(SettingsSchema.PLAYER_COMMENT).push(SettingsSchema.PLAYER);
        PLAYER_METHOD = b.comment(SettingsSchema.METHOD_COMMENT).defineInList(SettingsSchema.METHOD,
                SettingsSchema.DEFAULT_METHOD, SettingsSchema.METHODS);
        PLAYER_KEY = b.comment(SettingsSchema.KEY_COMMENT).defineInList(SettingsSchema.KEY,
                SettingsSchema.DEFAULT_KEY, SettingsSchema.KEYS);
        PLAYER_REPLACE = b.comment(SettingsSchema.REPLACE_COMMENT).define(SettingsSchema.REPLACE_AT_ONE, false);
        PLAYER_LOCKED = b.comment(SettingsSchema.LOCKED_COMMENT).defineListAllowEmpty(SettingsSchema.LOCKED_SLOTS,
                List.<Integer>of(), () -> 0, o -> o instanceof Integer i && i >= 0 && i <= SettingsSchema.MAX_LOCK_ID);
        b.pop();
        b.comment(SettingsSchema.CONTAINERS_COMMENT).push(SettingsSchema.CONTAINERS);
        CONTAINER_METHOD = b.comment(SettingsSchema.CONTAINER_METHOD_COMMENT).defineInList(SettingsSchema.METHOD,
                SettingsSchema.DEFAULT_METHOD, SettingsSchema.METHODS);
        CONTAINER_KEY = b.comment(SettingsSchema.CONTAINER_KEY_COMMENT).defineInList(SettingsSchema.KEY,
                SettingsSchema.DEFAULT_KEY, SettingsSchema.KEYS);
        OVERRIDES = b.comment(SettingsSchema.OVERRIDES_COMMENT).defineListAllowEmpty(SettingsSchema.OVERRIDES,
                List.<String>of(), () -> "", o -> o instanceof String);
        b.pop();
        SPEC = b.build();
    }

    private NeoForgeConfig() {
    }

    static SettingsCodec.Flat read() {
        return new SettingsCodec.Flat(PLAYER_METHOD.get(), PLAYER_KEY.get(), PLAYER_REPLACE.get(),
                new ArrayList<>(PLAYER_LOCKED.get()), CONTAINER_METHOD.get(), CONTAINER_KEY.get(),
                new ArrayList<>(OVERRIDES.get()));
    }

    static void write(SettingsCodec.Flat f) {
        PLAYER_METHOD.set(f.playerMethod());
        PLAYER_KEY.set(f.playerKey());
        PLAYER_REPLACE.set(f.playerReplaceAtOne());
        PLAYER_LOCKED.set(f.playerLocked());
        CONTAINER_METHOD.set(f.containerMethod());
        CONTAINER_KEY.set(f.containerKey());
        OVERRIDES.set(f.overrides());
        SPEC.save();
    }
}
