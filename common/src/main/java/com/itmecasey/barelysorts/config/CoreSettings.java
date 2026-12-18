package com.itmecasey.barelysorts.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.config.ConfigEntry;
import com.itmecasey.barelysorts.SortKey;
import com.itmecasey.barelysorts.SortMethod;
import com.itmecasey.barelysorts.tweaks.ItemScaling;
import com.itmecasey.barelysorts.tweaks.SearchOrder;
import com.itmecasey.barelysorts.tweaks.TweakConfig;
import com.itmecasey.barelysorts.tweaks.TweakSettings;
import com.itmecasey.barelysorts.tweaks.WheelDirection;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Every Barely Sorts setting, defined once through Barely Core's config (file {@code barelysorts.toml}, with the
 * in-game settings screen built from the same definitions). The lists the sort remembers per player (locked slots and
 * the per container overrides) are not settings, so they live next to it in {@code barelysorts-locks.json}.
 *
 * <p>An older {@code barelysorts-client.toml} is imported once the first time: its sort choices and mouse tweak
 * options become values of the new file, its locks and overrides move to the json file, and the old file is renamed
 * to {@code .back}.
 */
public final class CoreSettings {
    public static final String MOD_ID = "barelysorts";
    public static final String FILE = "barelysorts.toml";
    public static final String LOCKS_FILE = "barelysorts-locks.json";
    public static final String OLD_FILE = SettingsSchema.FILE_NAME;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path dir;
    private static Supplier<SortMethod> playerMethod;
    private static Supplier<SortKey> playerKey;
    private static Supplier<SortMethod> containerMethod;
    private static Supplier<SortKey> containerKey;
    private static Supplier<Boolean> toolSwap;
    private static Supplier<Boolean> tEnabled;
    private static Supplier<Boolean> tRmb;
    private static Supplier<Boolean> tLmbWith;
    private static Supplier<Boolean> tLmbWithout;
    private static Supplier<Boolean> tWheel;
    private static Supplier<Boolean> tCtrl;
    private static Supplier<Boolean> tCtrlShift;
    private static Supplier<WheelDirection> tDirection;
    private static Supplier<SearchOrder> tOrder;
    private static Supplier<ItemScaling> tScaling;
    private static Supplier<Boolean> tDebug;
    private static Supplier<Boolean> showSort;
    private static Supplier<Boolean> showGroup;
    private static Supplier<Boolean> showSettings;
    private static boolean loaded;
    private static Runnable pendingImport;

    private CoreSettings() {
    }

    public static boolean showSortButton() {
        return showSort == null || !loaded || showSort.get();
    }

    public static boolean showGroupButton() {
        return showGroup == null || !loaded || showGroup.get();
    }

    public static boolean showSettingsButton() {
        return showSettings == null || !loaded || showSettings.get();
    }

    /** Call once while the mod is being constructed, on the client. */
    public static void init(Path configDir) {
        dir = configDir;
        importOldFile();
        ClientConfigGlue.install(configDir, CoreSettings::read, CoreSettings::write);
        TweakSettings.setStore(CoreSettings::writeTweaks);

        BarelyCoreConfigs.Builder b = BarelyCoreConfigs.builder(MOD_ID, BarelyCoreConfigs.Side.CLIENT, FILE);
        b.push("sorting");
        playerMethod = b.define("inventoryMethod", SortMethod.ROWS);
        playerKey = b.define("inventoryKey", SortKey.QUANTITY);
        containerMethod = b.define("containerMethod", SortMethod.ROWS);
        containerKey = b.define("containerKey", SortKey.QUANTITY);
        b.pop();
        b.push("autofill");
        toolSwap = b.define("swapToolAtOneDurability", false);
        b.pop();
        b.push(TweakConfig.SECTION);
        tEnabled = b.define(TweakConfig.ENABLED, true);
        tRmb = b.define(TweakConfig.RMB, true);
        tLmbWith = b.define(TweakConfig.LMB_WITH_ITEM, true);
        tLmbWithout = b.define(TweakConfig.LMB_WITHOUT_ITEM, true);
        tWheel = b.define(TweakConfig.WHEEL, true);
        tCtrl = b.define(TweakConfig.CTRL_CLICK, true);
        tCtrlShift = b.define(TweakConfig.CTRL_SHIFT_CLICK, true);
        tDirection = b.define(TweakConfig.DIRECTION, WheelDirection.NORMAL);
        tOrder = b.define(TweakConfig.ORDER, SearchOrder.FIRST_TO_LAST);
        tScaling = b.define(TweakConfig.SCALING, ItemScaling.PROPORTIONAL);
        tDebug = b.define(TweakConfig.DEBUG, false);
        b.pop();
        b.push("display");
        showSort = b.define("sortButton", true);
        showGroup = b.define("groupMenuButton", true);
        showSettings = b.define("settingsButton", true);
        b.pop();
        b.onChange(CoreSettings::onLoaded).register();
    }

    /** The file has loaded or reloaded. */
    private static void onLoaded() {
        loaded = true;
        Runnable apply = pendingImport;
        pendingImport = null;
        if (apply != null) {
            apply.run();
        }
        ClientConfigGlue.loaded();
        TweakSettings.set(readTweaks());
        TweakSettings.setDebug(tDebug.get());
    }

    // ---- sort settings: the Core values plus the json lists ----

    private static SettingsCodec.Flat read() {
        List<Integer> locked = new ArrayList<>();
        List<String> overrides = new ArrayList<>();
        readLists(locked, overrides);
        return new SettingsCodec.Flat(playerMethod.get().name(), playerKey.get().name(), toolSwap.get(), locked,
                containerMethod.get().name(), containerKey.get().name(), overrides);
    }

    private static void write(SettingsCodec.Flat f) {
        writeLists(f.playerLocked(), f.overrides());
        set("sorting", "inventoryMethod", SortMethod.parse(f.playerMethod()));
        set("sorting", "inventoryKey", SortKey.parse(f.playerKey()));
        set("sorting", "containerMethod", SortMethod.parse(f.containerMethod()));
        set("sorting", "containerKey", SortKey.parse(f.containerKey()));
        set("autofill", "swapToolAtOneDurability", f.playerReplaceAtOne());
    }

    static TweakConfig readTweaks() {
        return new TweakConfig(tEnabled.get(), tRmb.get(), tLmbWith.get(), tLmbWithout.get(), tWheel.get(), tCtrl.get(),
                tCtrlShift.get(), tDirection.get(), tOrder.get(), tScaling.get());
    }

    private static void writeTweaks(TweakConfig t) {
        set(TweakConfig.SECTION, TweakConfig.ENABLED, t.enabled());
        set(TweakConfig.SECTION, TweakConfig.RMB, t.rmbTweak());
        set(TweakConfig.SECTION, TweakConfig.LMB_WITH_ITEM, t.lmbTweakWithItem());
        set(TweakConfig.SECTION, TweakConfig.LMB_WITHOUT_ITEM, t.lmbTweakWithoutItem());
        set(TweakConfig.SECTION, TweakConfig.WHEEL, t.wheelTweak());
        set(TweakConfig.SECTION, TweakConfig.CTRL_CLICK, t.ctrlClickRestock());
        set(TweakConfig.SECTION, TweakConfig.CTRL_SHIFT_CLICK, t.ctrlShiftClickMoveAll());
        set(TweakConfig.SECTION, TweakConfig.DIRECTION, t.wheelScrollDirection());
        set(TweakConfig.SECTION, TweakConfig.ORDER, t.wheelSearchOrder());
        set(TweakConfig.SECTION, TweakConfig.SCALING, t.scrollItemScaling());
    }

    /** Sets one value through Core's entry list; a value that is already there is left alone (no reload). */
    private static void set(String section, String name, Object value) {
        for (ConfigEntry e : BarelyCoreConfigs.entries(MOD_ID)) {
            if (e.name().equals(name) && e.path().contains(section)) {
                if (!value.equals(e.value())) {
                    e.set(value);
                }
                return;
            }
        }
    }

    // ---- the lists ----

    private static void readLists(List<Integer> locked, List<String> overrides) {
        Path file = dir.resolve(LOCKS_FILE);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : o.getAsJsonArray("playerLocked")) {
                locked.add(e.getAsInt());
            }
            for (JsonElement e : o.getAsJsonArray("overrides")) {
                overrides.add(e.getAsString());
            }
        } catch (IOException | RuntimeException e) {
            // A file that cannot be read gives no locks; the next save writes a fresh one.
        }
    }

    private static void writeLists(List<Integer> locked, List<String> overrides) {
        JsonObject o = new JsonObject();
        JsonArray l = new JsonArray();
        locked.forEach(l::add);
        JsonArray v = new JsonArray();
        overrides.forEach(v::add);
        o.add("playerLocked", l);
        o.add("overrides", v);
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(LOCKS_FILE), GSON.toJson(o), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // The locks still hold for this session.
        }
    }

    // ---- the one-time import of barelysorts-client.toml ----

    private static void importOldFile() {
        Path old = dir.resolve(OLD_FILE);
        if (!Files.isRegularFile(old) || Files.exists(dir.resolve(FILE))) {
            return;
        }
        try {
            String text = Files.readString(old, StandardCharsets.UTF_8);
            SettingsCodec.Flat flat = Toml.read(text);
            TweakConfig tweaks = Toml.readTweaks(text);
            boolean debug = Toml.readDebug(text);
            writeLists(flat.playerLocked(), flat.overrides());
            pendingImport = () -> {
                write(flat);
                writeTweaks(tweaks);
                set(TweakConfig.SECTION, TweakConfig.DEBUG, debug);
            };
            Files.move(old, ClientConfigGlue.freeBackupName(old));
            ClientConfigGlue.logInfo("Barely Sorts: imported " + old + " into " + FILE + "; the old file is now a .back");
        } catch (IOException | RuntimeException e) {
            ClientConfigGlue.logInfo("Barely Sorts: could not import " + old + ", it stays where it is: " + e);
            pendingImport = null;
        }
    }
}
