package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.Platform;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Client-only wiring. It lives in its own class so a dedicated server never loads the client types it names.
 */
final class NeoForgeClientSetup {
    private NeoForgeClientSetup() {
    }

    static void install() {
        Platform.setKeyCodeReader(mapping -> mapping.getKey().getValue());
        com.itmecasey.barelysorts.client.ClientHooks.install();
        installTweaks();
        Platform.setGuiOrigin(new Platform.GuiOrigin() {
            @Override
            public int left(AbstractContainerScreen<?> screen) {
                return com.itmecasey.barelysorts.compat.GuiPosition.left(screen);
            }

            @Override
            public int top(AbstractContainerScreen<?> screen) {
                return com.itmecasey.barelysorts.compat.GuiPosition.top(screen);
            }
        });
    }

    /** The mouse tweaks: send clicks through this build's glue, and stand aside when the Mouse Tweaks mod is loaded. */
    private static void installTweaks() {
        if (com.itmecasey.barelysorts.compat.TweakGlueImpl.usable()) {
            com.itmecasey.barelysorts.client.MouseTweaks.install(new com.itmecasey.barelysorts.compat.TweakGlueImpl());
        }
        com.itmecasey.barelysorts.client.MouseTweaks.detectOtherMod(net.neoforged.fml.ModList.get()
                .isLoaded(com.itmecasey.barelysorts.tweaks.TweakSettings.MOUSE_TWEAKS_MOD_ID));
    }
}
