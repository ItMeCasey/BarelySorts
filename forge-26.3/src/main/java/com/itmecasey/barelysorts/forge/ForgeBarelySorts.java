package com.itmecasey.barelysorts.forge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.ServerHooks;
import com.itmecasey.barelysorts.compat.CompatImpl;
import com.itmecasey.barelysorts.compat.SortNetwork;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Forge entry point. Everything shared lives in common/ and Barely Core; this class only starts them.
 */
@Mod(BarelySorts.MODID)
public final class ForgeBarelySorts {
    public ForgeBarelySorts(FMLJavaModLoadingContext context) {
        Compat.init(new CompatImpl());
        // Settings (with the settings screen the mod list's Config button opens), the packet and the server side.
        CoreSettings.init(FMLPaths.CONFIGDIR.get());
        Platform.init(FMLPaths.CONFIGDIR::get, (containerId, group, method, key, lockedIds) -> {
        });
        SortNetwork.install();
        ServerHooks.install();
        if (FMLEnvironment.dist.isClient()) {
            ClientSetup.install(context.getModBusGroup());
        }
    }
}
