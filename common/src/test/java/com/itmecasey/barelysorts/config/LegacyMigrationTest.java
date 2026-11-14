package com.itmecasey.barelysorts.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.SortKey;
import com.itmecasey.barelysorts.SortMethod;
import com.itmecasey.barelysorts.client.ClientSettings;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The old {@code barelysorts.json} that released versions wrote, imported into the new toml. The fixtures are in the
 * exact shape the old code wrote (Gson, pretty printed): all five releases, 2026.11.1 to 2026.11.5, have identical
 * writer code, so the file is the same for every loader and Minecraft version.
 */
class LegacyMigrationTest {
    @AfterEach
    void reset() {
        ClientSettings.replaceAll(new HashMap<>());
        ClientSettings.setStore(all -> {
        });
    }

    static String fixture(String version) throws IOException {
        try (InputStream in = LegacyMigrationTest.class.getResourceAsStream("/legacy/" + version + "-barelysorts.json")) {
            assertNotNull(in, "fixture " + version);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Runs the real first-run path with an old file and returns what ends up in the new toml. */
    static SettingsCodec.Flat migrate(Path dir, String oldText) throws IOException {
        Files.writeString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME), oldText);
        SettingsCodec.Flat[] toml = {null};
        ClientConfigGlue.install(dir, () -> toml[0] == null ? SettingsCodec.Flat.defaults() : toml[0], flat -> {
            toml[0] = flat;
            try {
                Toml.save(dir.resolve(SettingsSchema.FILE_NAME), flat);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        ClientConfigGlue.loaded();
        return toml[0];
    }

    @Test
    void release20261101() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.1"));
        assertEquals("ROWS", toml.playerMethod());
        assertEquals("QUANTITY", toml.playerKey());
        assertFalse(toml.playerReplaceAtOne());
        assertTrue(toml.playerLocked().isEmpty());
        assertTrue(toml.overrides().isEmpty());
    }

    @Test
    void release20261102() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.2"));
        assertEquals("COLUMNS", toml.playerMethod());
        assertEquals("NAME", toml.playerKey());
        assertTrue(toml.playerReplaceAtOne());
        assertEquals(List.of(0, 1, 2), toml.playerLocked());
        assertEquals(List.of("minecraft:generic_9x3#63|ROWS|MOD|13"), toml.overrides());
        assertEquals(SortKey.MOD, ClientSettings.get("minecraft:generic_9x3#63").key());
        assertTrue(ClientSettings.get("minecraft:generic_9x3#63").isLocked(13));
    }

    @Test
    void release20261103() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.3"));
        assertEquals("ROWS", toml.playerMethod());
        assertEquals("MOD", toml.playerKey());
        assertTrue(toml.playerReplaceAtOne());
        assertEquals(List.of(27, 28), toml.playerLocked());
        assertEquals(List.of("minecraft:generic_9x6#90|COLUMNS|QUANTITY|0,53"), toml.overrides());
    }

    @Test
    void release20261104() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.4"));
        assertEquals("NAME", toml.playerKey());
        assertEquals(List.of(9), toml.playerLocked());
        assertEquals(2, toml.overrides().size());
        assertTrue(toml.overrides().contains("minecraft:shulker_box#63|COLUMNS|NAME|"));
        assertTrue(toml.overrides().contains("minecraft:generic_9x3#63|ROWS|QUANTITY|4,5,6"));
    }

    @Test
    void release20261105() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.5"));
        assertEquals("COLUMNS", toml.playerMethod());
        assertEquals("MOD", toml.playerKey());
        assertTrue(toml.playerReplaceAtOne());
        assertEquals(List.of(35, 34, 10), toml.playerLocked());
        assertEquals(List.of("net.example.CustomScreen#41|ROWS|MOD|40"), toml.overrides());
        // And the settings the game reads are the same values.
        assertTrue(ClientSettings.get("player").isLocked(34));
        assertTrue(ClientSettings.get("net.example.CustomScreen#41").isLocked(40));
    }

    @Test
    void theTomlTextHoldsTheImportedValues() throws IOException {
        SettingsCodec.Flat toml = migrate(dir(), fixture("v2026.11.2"));
        String text = Toml.write(toml);
        assertTrue(text.contains("method = \"COLUMNS\""));
        assertTrue(text.contains("replaceAtOne = true"));
        assertTrue(text.contains("lockedSlots = [0, 1, 2]"));
        assertTrue(text.contains("\"minecraft:generic_9x3#63|ROWS|MOD|13\""));
    }

    @Test
    void aSuccessfulMigrationLeavesTheTomlAndABackupAndNoOriginal() throws IOException {
        Path dir = dir();
        String old = fixture("v2026.11.4");
        migrate(dir, old);
        assertFalse(Files.exists(dir.resolve(SettingsSchema.LEGACY_FILE_NAME)), "the original is moved away");
        assertTrue(Files.isRegularFile(dir.resolve(SettingsSchema.FILE_NAME)));
        String backup = Files.readString(dir.resolve("barelysorts.json.back"));
        String header = backup.substring(0, backup.indexOf((char) 10) + 1);
        assertTrue(header.startsWith("# Migrated by Barely Sorts "), header);
        assertTrue(header.contains("to config/barelysorts-client.toml; this file is no longer read. Kept as a backup."));
        assertEquals(old, backup.substring(header.length()), "the exact original content follows the header");
        // The toml that was written holds every imported value.
        assertEquals(LegacyImport.parse(old, new ArrayList<>()),
                SettingsCodec.decode(Toml.read(Files.readString(dir.resolve(SettingsSchema.FILE_NAME)))).entrySet().stream()
                        .filter(e -> !e.getKey().equals("*")).collect(java.util.stream.Collectors.toMap(
                                Map.Entry::getKey, Map.Entry::getValue)));
    }

    @Test
    void aSecondLaunchDoesNothing() throws IOException {
        Path dir = dir();
        migrate(dir, fixture("v2026.11.5"));
        String toml = Files.readString(dir.resolve(SettingsSchema.FILE_NAME));
        String backup = Files.readString(dir.resolve("barelysorts.json.back"));
        assertNull(LegacyImport.pendingResult(dir));
        ClientConfigGlue.install(dir, () -> Toml.read(toml), flat -> {
            throw new AssertionError("nothing may be written on a second launch");
        });
        ClientConfigGlue.loaded();
        assertEquals(backup, Files.readString(dir.resolve("barelysorts.json.back")));
        try (var files = Files.list(dir)) {
            assertEquals(2, files.count(), "only the toml and the one backup");
        }
    }

    @Test
    void anExistingBackupIsNeverOverwritten() throws IOException {
        Path dir = dir();
        Files.writeString(dir.resolve("barelysorts.json.back"), "an older backup");
        Files.writeString(dir.resolve("barelysorts.json.back2"), "another one");
        migrate(dir, fixture("v2026.11.3"));
        assertEquals("an older backup", Files.readString(dir.resolve("barelysorts.json.back")));
        assertEquals("another one", Files.readString(dir.resolve("barelysorts.json.back2")));
        assertTrue(Files.readString(dir.resolve("barelysorts.json.back3")).contains(fixture("v2026.11.3")));
        assertFalse(Files.exists(dir.resolve(SettingsSchema.LEGACY_FILE_NAME)));
    }

    @Test
    void aCorruptOldFileStaysPutAndGetsNoBackup() throws IOException {
        Path dir = dir();
        String corrupt = "{\"player\": {\"method\": \"ROWS\", ";
        migrate(dir, corrupt);
        assertEquals(corrupt, Files.readString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME)));
        assertFalse(Files.exists(dir.resolve("barelysorts.json.back")));
        assertEquals(SortMethod.ROWS, ClientSettings.get("player").method(), "defaults");
    }

    @Test
    void aPartlyReadableOldFileImportsWhatItCanButStaysPut() throws IOException {
        Path dir = dir();
        String partly = "{\"player\": {\"method\": \"COLUMNS\", \"key\": \"WEIGHT\", \"lockedSlots\": [3]}}";
        SettingsCodec.Flat toml = migrate(dir, partly);
        assertEquals("COLUMNS", toml.playerMethod());
        assertEquals("QUANTITY", toml.playerKey(), "the unreadable key falls back to its default");
        assertEquals(List.of(3), toml.playerLocked());
        assertEquals(partly, Files.readString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME)));
        assertFalse(Files.exists(dir.resolve("barelysorts.json.back")));
    }

    @Test
    void aTomlThatDoesNotHoldTheImportedValuesKeepsTheOriginal() throws IOException {
        Path dir = dir();
        String old = fixture("v2026.11.2");
        Files.writeString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME), old);
        // The loader's write goes wrong: nothing reaches the disk.
        ClientConfigGlue.install(dir, SettingsCodec.Flat::defaults, flat -> {
        });
        ClientConfigGlue.loaded();
        assertEquals(old, Files.readString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME)));
        assertFalse(Files.exists(dir.resolve("barelysorts.json.back")));
    }

    @Test
    void onlyTheOldConfigFileIsTouched() throws IOException {
        Path dir = dir();
        Files.writeString(dir.resolve("other-mod.json"), "{}");
        Files.writeString(dir.resolve("barelysorts-scripts.json"), "{}");
        migrate(dir, fixture("v2026.11.1"));
        assertEquals("{}", Files.readString(dir.resolve("other-mod.json")));
        assertEquals("{}", Files.readString(dir.resolve("barelysorts-scripts.json")));
    }

    @Test
    void anExistingTomlIsNeverOverwrittenByTheImport() throws IOException {
        Path dir = dir();
        Files.writeString(dir.resolve(SettingsSchema.FILE_NAME), "# user edited\n");
        Files.writeString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME), fixture("v2026.11.5"));
        assertNull(LegacyImport.pendingResult(dir));
    }

    @Test
    void aMissingOldFileMeansTheDefaults() throws IOException {
        Path dir = dir();
        assertNull(LegacyImport.pendingResult(dir));
        SettingsCodec.Flat[] toml = {null};
        ClientConfigGlue.install(dir, SettingsCodec.Flat::defaults, flat -> toml[0] = flat);
        ClientConfigGlue.loaded();
        assertNull(toml[0], "nothing was written");
        assertEquals(SortMethod.ROWS, ClientSettings.get("player").method());
    }

    @Test
    void anEmptyOldFileMeansTheDefaults() throws IOException {
        for (String text : new String[] {"", "   \n", "{}", "null"}) {
            Path dir = Files.createTempDirectory("bs-legacy");
            Files.writeString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME), text);
            assertNull(LegacyImport.pending(dir), "text: [" + text + "]");
        }
    }

    @Test
    void aCorruptOldFileMeansTheDefaultsAndIsLogged() {
        List<String> log = new ArrayList<>();
        assertNull(LegacyImport.parse("{\"player\": {\"method\": \"ROWS\", ", log));
        assertTrue(log.get(0).contains("corrupt"));
        log.clear();
        assertNull(LegacyImport.parse("[1, 2, 3]", log));
        assertTrue(log.get(0).contains("not an object"));
    }

    @Test
    void aPartiallyFilledOldFileKeepsWhatIsThereAndDefaultsTheRest() {
        List<String> log = new ArrayList<>();
        Map<String, GroupSettings> groups = LegacyImport.parse("{\"player\": {\"key\": \"NAME\"}}", log);
        GroupSettings player = groups.get("player");
        assertEquals(SortKey.NAME, player.key());
        assertEquals(SortMethod.ROWS, player.method());
        assertTrue(player.lockedSlots().isEmpty());
        assertFalse(player.replaceAtOne());
    }

    @Test
    void invalidValuesFallBackToTheDefaultAndAreLogged() {
        List<String> log = new ArrayList<>();
        String json = "{\"player\": {\"method\": \"SIDEWAYS\", \"key\": 7, \"replaceAtOne\": \"yes\","
                + " \"lockedSlots\": [3, \"x\", 2.5, 5000, -4, 3]}}";
        GroupSettings player = LegacyImport.parse(json, log).get("player");
        assertEquals(SortMethod.ROWS, player.method());
        assertEquals(SortKey.QUANTITY, player.key());
        assertFalse(player.replaceAtOne());
        assertEquals(List.of(3, 4096, 0), player.lockedSlots(), "bad ones skipped, out of range clamped, no duplicates");
        String all = String.join("\n", log);
        assertTrue(all.contains("method") && all.contains("key") && all.contains("replaceAtOne"));
        assertTrue(all.contains("clamped to 4096") && all.contains("clamped to 0"));
        assertTrue(all.contains("skipped"));
    }

    @Test
    void unknownKeysAreIgnoredAndOtherEntriesStillImport() {
        List<String> log = new ArrayList<>();
        String json = "{\"player\": {\"method\": \"COLUMNS\", \"mystery\": 1}, \"broken\": 5, \"bad|name\": {}}";
        Map<String, GroupSettings> groups = LegacyImport.parse(json, log);
        assertEquals(SortMethod.COLUMNS, groups.get("player").method());
        assertEquals(1, groups.size());
        assertTrue(String.join("\n", log).contains("broken"));
    }

    @Test
    void theImportIsLoggedLineByLine() {
        List<String> log = new ArrayList<>();
        LegacyImport.parse("{\"player\": {}}", log);
        assertEquals(List.of("imported 1 group"), log);
    }

    private static Path dir() throws IOException {
        return Files.createTempDirectory("bs-legacy");
    }
}
