package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.ServerHooks;
import com.itmecasey.barelysorts.compat.SortNetwork;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

/** NeoForge entry point. Everything shared lives in common/ and Barely Core; this class only starts them. */
@Mod(BarelySorts.MODID)
public final class NeoForgeBarelySorts {
    public NeoForgeBarelySorts(IEventBus modBus, ModContainer container) {
        com.itmecasey.barelysorts.Compat.init(new com.itmecasey.barelysorts.compat.CompatImpl());
        // Settings (with the settings screen the mod list's Config button opens), the packet and the server side.
        CoreSettings.init(FMLPaths.CONFIGDIR.get());
        Platform.init(FMLPaths.CONFIGDIR::get, (containerId, group, method, key, lockedIds) -> {
        });
        SortNetwork.install();
        ServerHooks.install();
        Platform.setKeyCodeReader(mapping -> mapping.getKey().getValue());
        if (FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.itmecasey.barelysorts.client.ClientHooks.install();
            com.itmecasey.barelysorts.compat.TweakGlueImpl.setup(net.neoforged.fml.ModList.get()
                    .isLoaded(com.itmecasey.barelysorts.tweaks.TweakSettings.MOUSE_TWEAKS_MOD_ID));
        }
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
