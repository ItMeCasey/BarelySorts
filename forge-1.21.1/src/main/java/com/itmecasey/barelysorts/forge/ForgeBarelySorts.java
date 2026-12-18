package com.itmecasey.barelysorts.forge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.ServerHooks;
import com.itmecasey.barelysorts.compat.SortNetwork;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge entry point. Everything shared lives in common/ and Barely Core; this class only starts them. */
@Mod(BarelySorts.MODID)
public final class ForgeBarelySorts {
    public ForgeBarelySorts(FMLJavaModLoadingContext context) {
        com.itmecasey.barelysorts.Compat.init(new com.itmecasey.barelysorts.compat.CompatImpl());
        // Settings (with the settings screen the mod list's Config button opens), the packet and the server side.
        CoreSettings.init(FMLPaths.CONFIGDIR.get());
        Platform.init(FMLPaths.CONFIGDIR::get, (containerId, group, method, key, lockedIds) -> {
        });
        SortNetwork.install();
        ServerHooks.install();
        Platform.setKeyCodeReader(mapping -> mapping.getKey().getValue());
        if (FMLEnvironment.dist.isClient()) {
            com.itmecasey.barelysorts.client.ClientHooks.install();
            com.itmecasey.barelysorts.compat.TweakGlueImpl.setup(net.minecraftforge.fml.ModList.get()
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
