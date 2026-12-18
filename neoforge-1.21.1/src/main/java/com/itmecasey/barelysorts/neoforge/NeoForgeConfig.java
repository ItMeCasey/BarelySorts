package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.config.SettingsCodec;
import com.itmecasey.barelysorts.config.SettingsSchema;
import com.itmecasey.barelysorts.tweaks.TweakConfig;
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
    private static final ModConfigSpec.BooleanValue T_ENABLED, T_RMB, T_LMB_WITH, T_LMB_WITHOUT, T_WHEEL, T_CTRL, T_CTRL_SHIFT;
    private static final ModConfigSpec.ConfigValue<String> T_DIRECTION, T_ORDER, T_SCALING;
    private static final ModConfigSpec.BooleanValue T_DEBUG;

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
        b.comment(TweakConfig.SECTION_COMMENT).push(TweakConfig.SECTION);
        T_ENABLED = b.comment(TweakConfig.ENABLED_COMMENT).define(TweakConfig.ENABLED, true);
        T_RMB = b.comment(TweakConfig.RMB_COMMENT).define(TweakConfig.RMB, true);
        T_LMB_WITH = b.comment(TweakConfig.LMB_WITH_ITEM_COMMENT).define(TweakConfig.LMB_WITH_ITEM, true);
        T_LMB_WITHOUT = b.comment(TweakConfig.LMB_WITHOUT_ITEM_COMMENT).define(TweakConfig.LMB_WITHOUT_ITEM, true);
        T_WHEEL = b.comment(TweakConfig.WHEEL_COMMENT).define(TweakConfig.WHEEL, true);
        T_CTRL = b.comment(TweakConfig.CTRL_CLICK_COMMENT).define(TweakConfig.CTRL_CLICK, true);
        T_CTRL_SHIFT = b.comment(TweakConfig.CTRL_SHIFT_CLICK_COMMENT).define(TweakConfig.CTRL_SHIFT_CLICK, true);
        T_DIRECTION = b.comment(TweakConfig.DIRECTION_COMMENT).defineInList(TweakConfig.DIRECTION, "NORMAL", TweakConfig.DIRECTIONS);
        T_ORDER = b.comment(TweakConfig.ORDER_COMMENT).defineInList(TweakConfig.ORDER, "FIRST_TO_LAST", TweakConfig.ORDERS);
        T_SCALING = b.comment(TweakConfig.SCALING_COMMENT).defineInList(TweakConfig.SCALING, "PROPORTIONAL", TweakConfig.SCALINGS);
        T_DEBUG = b.comment(TweakConfig.DEBUG_COMMENT).define(TweakConfig.DEBUG, false);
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

    /** The mouse tweak settings as the file holds them now. */
    static TweakConfig readTweaks() {
        return TweakConfig.of(T_ENABLED.get(), T_RMB.get(), T_LMB_WITH.get(), T_LMB_WITHOUT.get(), T_WHEEL.get(),
                T_CTRL.get(), T_CTRL_SHIFT.get(), T_DIRECTION.get(), T_ORDER.get(), T_SCALING.get());
    }

    static boolean readDebug() {
        return T_DEBUG.get();
    }

    static void writeTweaks(TweakConfig t) {
        T_ENABLED.set(t.enabled());
        T_RMB.set(t.rmbTweak());
        T_LMB_WITH.set(t.lmbTweakWithItem());
        T_LMB_WITHOUT.set(t.lmbTweakWithoutItem());
        T_WHEEL.set(t.wheelTweak());
        T_CTRL.set(t.ctrlClickRestock());
        T_CTRL_SHIFT.set(t.ctrlShiftClickMoveAll());
        T_DIRECTION.set(t.wheelScrollDirection().name());
        T_ORDER.set(t.wheelSearchOrder().name());
        T_SCALING.set(t.scrollItemScaling().name());
        T_DEBUG.set(com.itmecasey.barelysorts.tweaks.TweakSettings.debug());
        SPEC.save();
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
