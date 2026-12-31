package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.client.ClientHooks;
import com.itmecasey.barelysorts.compat.TweakGlueImpl;
import com.itmecasey.barelysorts.tweaks.TweakSettings;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.fml.ModList;

/**
 * Client-only wiring. It lives in its own class so a dedicated server never loads the client types it names.
 */
final class NeoForgeClientSetup {
    private NeoForgeClientSetup() {
    }

    static void install() {
        Platform.setKeyCodeReader(mapping -> mapping.getKey().getValue());
        ClientHooks.install();
        TweakGlueImpl.setup(ModList.get().isLoaded(TweakSettings.MOUSE_TWEAKS_MOD_ID));
        Platform.setGuiOrigin(new Platform.GuiOrigin() {
            @Override
            public int left(AbstractContainerScreen<?> screen) {
                return screen.getGuiLeft();
            }

            @Override
            public int top(AbstractContainerScreen<?> screen) {
                return screen.getGuiTop();
            }
        });
    }
}
