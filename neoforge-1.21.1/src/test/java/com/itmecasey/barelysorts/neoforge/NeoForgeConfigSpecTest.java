package com.itmecasey.barelysorts.neoforge;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import org.junit.jupiter.api.Test;

/** The NeoForge spec accepts an empty config file (a new install) and fills in every key. */
class NeoForgeConfigSpecTest {
    @Test
    void anEmptyConfigIsCorrectedToTheDefaults() {
        CommentedConfig config = CommentedConfig.inMemory();
        NeoForgeConfig.SPEC.correct(config);
        assertTrue(config.contains("player.method"));
        assertTrue(config.contains("player.lockedSlots"));
        assertTrue(config.contains("containers.overrides"));
    }
}
