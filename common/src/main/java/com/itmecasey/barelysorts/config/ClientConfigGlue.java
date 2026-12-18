package com.itmecasey.barelysorts.config;

import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.client.ClientSettings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * What every loader layer does with its config spec, in one place: push the values into {@link ClientSettings} when
 * the config loads or reloads, write changes back, and migrate an old {@code barelysorts.json} the first time.
 *
 * <p>Migration, in order: write the new toml, read it back from disk and check every imported value, check that the
 * old file parsed cleanly, write {@code barelysorts.json.back} (a header line, then the exact original bytes), check
 * the backup, and only then remove the original. If any step fails the original stays exactly where it is.
 */
public final class ClientConfigGlue {

    private static Supplier<SettingsCodec.Flat> reader = SettingsCodec.Flat::defaults;
    private static Consumer<SettingsCodec.Flat> writer = flat -> {
    };
    private static Path configDir;
    private static LegacyImport.Result legacy;

    private ClientConfigGlue() {
    }

    /**
     * Call once at startup, before the config file is created, so an old file can still be told apart from a new
     * install. {@code read} returns the spec's current values; {@code write} stores values and saves the file.
     */
    public static synchronized void install(Path dir, Supplier<SettingsCodec.Flat> read,
                                            Consumer<SettingsCodec.Flat> write) {
        configDir = dir;
        reader = read;
        writer = write;
        legacy = LegacyImport.pendingResult(dir);
        ClientSettings.setStore(all -> writer.accept(SettingsCodec.encode(all)));
    }

    /** Writes one line to the game log. */
    public static void logInfo(String message) {
        Log.info(message);
    }

    /** Call when the config has loaded or reloaded from disk. */
    public static synchronized void loaded() {
        try {
            loadedUnsafe();
        } catch (RuntimeException e) {
            // A config problem must never stop the game from starting; the settings just stay at their defaults.
            Log.warn("Barely Sorts: could not load the client config", e);
        }
    }

    private static void loadedUnsafe() {
        if (legacy != null) {
            LegacyImport.Result imported = legacy;
            legacy = null;
            ClientSettings.replaceAll(imported.groups());
            SettingsCodec.Flat flat = SettingsCodec.encode(imported.groups());
            writer.accept(flat);
            finishMigration(imported, flat);
            return;
        }
        ClientSettings.replaceAll(SettingsCodec.decode(reader.get()));
    }

    private static void finishMigration(LegacyImport.Result imported, SettingsCodec.Flat expected) {
        Path toml = configDir.resolve(SettingsSchema.FILE_NAME);
        Path original = configDir.resolve(SettingsSchema.LEGACY_FILE_NAME);
        try {
            SettingsCodec.Flat onDisk = Toml.read(Files.readString(toml));
            if (!onDisk.equals(expected)) {
                Log.warn("Barely Sorts: the new " + toml + " does not hold the imported values; "
                        + original + " stays where it is");
                return;
            }
            if (!imported.clean()) {
                Log.warn("Barely Sorts: " + original + " was only partly readable; imported what could be read, "
                        + "the original stays where it is");
                return;
            }
            byte[] bytes = Files.readAllBytes(original);
            Path backup = freeBackupName(original);
            String header = "# Migrated by Barely Sorts " + ModVersion.read() + " on " + LocalDate.now() + " to config/"
                    + SettingsSchema.FILE_NAME + "; this file is no longer read. Kept as a backup.\n";
            byte[] head = header.getBytes(StandardCharsets.UTF_8);
            byte[] all = Arrays.copyOf(head, head.length + bytes.length);
            System.arraycopy(bytes, 0, all, head.length, bytes.length);
            Files.write(backup, all, java.nio.file.StandardOpenOption.CREATE_NEW, java.nio.file.StandardOpenOption.WRITE);
            if (!Arrays.equals(Files.readAllBytes(backup), all)) {
                Log.warn("Barely Sorts: the backup " + backup + " did not verify; " + original + " stays where it is");
                return;
            }
            Files.delete(original);
            Log.info("Barely Sorts: migrated " + original + " to " + toml + "; the old file is now " + backup);
        } catch (IOException | RuntimeException e) {
            Log.warn("Barely Sorts: could not finish moving " + original + " to a backup, it stays where it is: " + e);
        }
    }

    /** {@code name.back}, or {@code name.back2}, {@code name.back3} and so on; never an existing file. */
    static Path freeBackupName(Path original) {
        Path candidate = original.resolveSibling(original.getFileName() + ".back");
        for (int i = 2; Files.exists(candidate); i++) {
            candidate = original.resolveSibling(original.getFileName() + ".back" + i);
        }
        return candidate;
    }

    /**
     * For loaders without a config system (Fabric): keeps the same {@code barelysorts-client.toml} by reading and
     * writing it directly, then loads it. A file that is missing or unreadable gives the defaults.
     */
    public static void installFile(Path configDir) {
        Path file = configDir.resolve(SettingsSchema.FILE_NAME);
        install(configDir, () -> {
            try {
                return Files.isRegularFile(file) ? Toml.read(Files.readString(file)) : SettingsCodec.Flat.defaults();
            } catch (IOException | RuntimeException e) {
                return SettingsCodec.Flat.defaults();
            }
        }, flat -> {
            try {
                Toml.save(file, flat);
            } catch (IOException e) {
                // Settings still work for this session; they just will not survive a restart.
            }
        });
        loaded();
        // The mouse tweak settings live in the same file, in their own [tweaks] section.
        String text = "";
        try {
            text = Files.isRegularFile(file) ? Files.readString(file) : "";
        } catch (IOException | RuntimeException e) {
            text = "";
        }
        com.itmecasey.barelysorts.tweaks.TweakSettings.set(Toml.readTweaks(text));
        com.itmecasey.barelysorts.tweaks.TweakSettings.setDebug(Toml.readDebug(text));
        com.itmecasey.barelysorts.tweaks.TweakSettings.setStore(t -> {
            try {
                Toml.save(file, Toml.read(Files.isRegularFile(file) ? Files.readString(file) : ""), t);
            } catch (IOException | RuntimeException e) {
                // The setting still holds for this session.
            }
        });
        if (Files.exists(file) && !text.contains("[" + com.itmecasey.barelysorts.tweaks.TweakConfig.SECTION + "]")) {
            // An older file: add the new section without touching the rest.
            ClientSettings.put(SettingsCodec.PLAYER_KEY, ClientSettings.get(SettingsCodec.PLAYER_KEY));
        }
        if (!Files.exists(file)) {
            // First run: write the file with its comments so it can be edited by hand.
            ClientSettings.put(SettingsCodec.PLAYER_KEY, ClientSettings.get(SettingsCodec.PLAYER_KEY));
        }
    }
}
