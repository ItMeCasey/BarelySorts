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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsConfigTest {
    @AfterEach
    void reset() {
        ClientSettings.replaceAll(new HashMap<>());
        ClientSettings.setStore(all -> {
        });
    }

    static Map<String, GroupSettings> sample() {
        Map<String, GroupSettings> groups = new HashMap<>();
        groups.put("player", new GroupSettings(SortMethod.COLUMNS, SortKey.NAME, List.of(9, 10), true));
        groups.put("*", new GroupSettings(SortMethod.ROWS, SortKey.MOD, List.of(), false));
        groups.put("minecraft:generic_9x3#63", new GroupSettings(SortMethod.COLUMNS, SortKey.QUANTITY, List.of(4, 5), false));
        return groups;
    }

    @Test
    void codecRoundTripsPlayerContainerDefaultsAndOverrides() {
        Map<String, GroupSettings> back = SettingsCodec.decode(SettingsCodec.encode(sample()));
        assertEquals(sample(), back);
    }

    @Test
    void badValuesFallBackToDefaultsAndBadOverridesAreSkipped() {
        SettingsCodec.Flat flat = new SettingsCodec.Flat("SIDEWAYS", "WEIGHT", false, List.of(), "ROWS", "NAME",
                List.of("no-separators", "|ROWS|NAME|1", "ok#3|COLUMNS|MOD|1,x,2"));
        Map<String, GroupSettings> groups = SettingsCodec.decode(flat);
        assertEquals(SortMethod.ROWS, groups.get("player").method());
        assertEquals(SortKey.QUANTITY, groups.get("player").key());
        assertEquals(List.of(1, 2), groups.get("ok#3").lockedSlots());
        assertEquals(3, groups.size(), "player, the container default and the one good override");
    }

    @Test
    void tomlFileRoundTripsAndKeepsItsComments() {
        SettingsCodec.Flat flat = SettingsCodec.encode(sample());
        String text = Toml.write(flat);
        assertTrue(text.contains("[player]") && text.contains("[containers]"));
        assertTrue(text.contains("#" + SettingsSchema.METHOD_COMMENT));
        assertEquals(flat, Toml.read(text));
    }

    @Test
    void anEmptyOrMissingTomlGivesTheDefaults() {
        assertEquals(SettingsCodec.Flat.defaults(), Toml.read(""));
    }

    @Test
    void clientSettingsReadTheConfigAndWriteChangesBack() {
        Map<String, GroupSettings>[] saved = new Map[1];
        ClientSettings.setStore(all -> saved[0] = all);
        ClientSettings.replaceAll(sample());
        assertTrue(ClientSettings.get("player").isLocked(9));
        assertEquals(SortKey.MOD, ClientSettings.get("some:unknown#27").key(), "container default applies");
        ClientSettings.put("player", ClientSettings.get("player").toggleSlot(11));
        assertNotNull(saved[0]);
        assertTrue(saved[0].get("player").isLocked(11));
    }

    @Test
    void anOldJsonFileIsImportedOnceAndNeverTouched(@TempDir Path dir) throws IOException {
        String json = "{\"player\":{\"method\":\"COLUMNS\",\"key\":\"NAME\",\"lockedSlots\":[3],\"replaceAtOne\":true}}";
        Path legacy = dir.resolve(SettingsSchema.LEGACY_FILE_NAME);
        Files.writeString(legacy, json);
        Map<String, GroupSettings> imported = LegacyImport.pending(dir);
        assertNotNull(imported);
        assertEquals(SortMethod.COLUMNS, imported.get("player").method());
        assertTrue(imported.get("player").isLocked(3));
        assertTrue(imported.get("player").replaceAtOne());
        assertEquals(json, Files.readString(legacy), "the old file is left exactly as it was");

        // Once the new file exists nothing is imported again.
        Files.writeString(dir.resolve(SettingsSchema.FILE_NAME), "");
        assertNull(LegacyImport.pending(dir));
    }

    @Test
    void noOldFileMeansNothingToImport(@TempDir Path dir) {
        assertNull(LegacyImport.pending(dir));
    }

    @Test
    void theGlueImportsTheOldFileOnTheFirstLoadAndReadsTheSpecAfter(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(SettingsSchema.LEGACY_FILE_NAME),
                "{\"player\":{\"method\":\"COLUMNS\",\"key\":\"MOD\",\"lockedSlots\":[7],\"replaceAtOne\":false}}");
        SettingsCodec.Flat[] spec = {SettingsCodec.Flat.defaults()};
        ClientConfigGlue.install(dir, () -> spec[0], flat -> spec[0] = flat);

        ClientConfigGlue.loaded();
        assertTrue(ClientSettings.get("player").isLocked(7));
        assertEquals("COLUMNS", spec[0].playerMethod(), "the imported values are written to the new config");

        spec[0] = new SettingsCodec.Flat("ROWS", "NAME", false, List.of(), "ROWS", "NAME", List.of());
        ClientConfigGlue.loaded();
        assertFalse(ClientSettings.get("player").isLocked(7), "a reload reads the new config, not the old file");
        assertEquals(SortKey.NAME, ClientSettings.get("player").key());

        ClientSettings.put("player", ClientSettings.get("player").withKey(SortKey.MOD));
        assertEquals("MOD", spec[0].playerKey(), "changes go back through the spec");
    }
}
