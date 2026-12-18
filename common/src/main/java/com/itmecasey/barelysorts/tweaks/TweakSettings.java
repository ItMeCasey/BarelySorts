package com.itmecasey.barelysorts.tweaks;

/**
 * The current tweak settings plus the one outside fact that can turn everything off: the Mouse Tweaks mod being
 * loaded, in which case ours stands aside so the two never both act on the same click.
 */
public final class TweakSettings {
    public static final String MOUSE_TWEAKS_MOD_ID = "mousetweaks";

    private static volatile TweakConfig config = TweakConfig.defaults();
    private static volatile boolean otherModLoaded;
    private static volatile boolean debug;
    private static volatile java.util.function.Consumer<String> debugSink = s -> {
    };

    private TweakSettings() {
    }

    private static volatile java.util.function.Consumer<TweakConfig> store = c -> {
    };

    public static void set(TweakConfig newConfig) {
        config = newConfig;
    }

    /** Where {@link #update} saves to: the loader's config. */
    public static void setStore(java.util.function.Consumer<TweakConfig> newStore) {
        store = newStore;
    }

    /** Changes the settings (from the settings popup) and saves them. */
    public static void update(TweakConfig newConfig) {
        config = newConfig;
        store.accept(newConfig);
    }

    public static void setDebug(boolean on) {
        debug = on;
    }

    public static boolean debug() {
        return debug;
    }

    public static void setDebugSink(java.util.function.Consumer<String> sink) {
        debugSink = sink;
    }

    /** Writes one line to the log when the debug option is on. */
    public static void debug(String line) {
        if (debug) {
            debugSink.accept("Barely Sorts tweaks: " + line);
        }
    }

    public static TweakConfig get() {
        return config;
    }

    /** Called once at startup with whether the Mouse Tweaks mod is loaded. Returns true when we switched ourselves off. */
    public static boolean setOtherModLoaded(boolean loaded) {
        otherModLoaded = loaded;
        return loaded;
    }

    /** True when the tweaks may act: the master switch is on and Mouse Tweaks is not installed. */
    public static boolean active() {
        return config.enabled() && !otherModLoaded;
    }
}
