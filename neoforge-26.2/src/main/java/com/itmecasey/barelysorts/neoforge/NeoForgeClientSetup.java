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
        com.itmecasey.barelysorts.compat.TweakGlueImpl.setup(net.neoforged.fml.ModList.get()
                .isLoaded(com.itmecasey.barelysorts.tweaks.TweakSettings.MOUSE_TWEAKS_MOD_ID));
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
}
