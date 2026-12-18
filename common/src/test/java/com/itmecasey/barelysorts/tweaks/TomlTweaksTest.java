package com.itmecasey.barelysorts.tweaks;

import com.itmecasey.barelysorts.config.SettingsCodec;
import com.itmecasey.barelysorts.config.Toml;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TomlTweaksTest {
    @Test
    void tweakSectionRoundTrips() {
        TweakConfig c = new TweakConfig(false, true, false, true, false, true, false,
                WheelDirection.POSITION_AWARE_INVERTED, SearchOrder.LAST_TO_FIRST, ItemScaling.ALWAYS_ONE);
        assertEquals(c, Toml.readTweaks(Toml.writeTweaks(c)));
    }

    @Test
    void anOldFileWithoutTheSectionGivesDefaults() {
        assertEquals(TweakConfig.defaults(), Toml.readTweaks(Toml.write(SettingsCodec.Flat.defaults())));
    }

    @Test
    void sortSettingsStillReadBackNextToTheTweakSection() {
        SettingsCodec.Flat flat = SettingsCodec.Flat.defaults();
        String file = Toml.write(flat) + "\n" + Toml.writeTweaks(TweakConfig.defaults());
        assertEquals(flat, Toml.read(file));
        assertTrue(file.contains("[tweaks]"));
    }
}
