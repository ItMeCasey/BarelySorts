package com.itmecasey.barelysorts.neoforge;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** The in-game config screen (Mods, then Barely Sorts, then Config). Client only, so it has its own class. */
final class NeoForgeConfigScreen {
    private NeoForgeConfigScreen() {
    }

    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
