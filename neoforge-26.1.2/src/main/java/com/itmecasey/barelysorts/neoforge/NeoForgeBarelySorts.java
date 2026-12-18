package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.ServerHooks;
import com.itmecasey.barelysorts.compat.CompatImpl;
import com.itmecasey.barelysorts.compat.SortNetwork;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

/** NeoForge entry point. Everything shared lives in common/ and Barely Core; this class only starts them. */
@Mod(BarelySorts.MODID)
public final class NeoForgeBarelySorts {
    public NeoForgeBarelySorts(IEventBus modBus, ModContainer container) {
        Compat.init(new CompatImpl());
        // Settings (with the settings screen the mod list's Config button opens), the packet and the server side.
        CoreSettings.init(FMLPaths.CONFIGDIR.get());
        Platform.init(FMLPaths.CONFIGDIR::get, (containerId, group, method, key, lockedIds) -> {
        });
        SortNetwork.install();
        ServerHooks.install();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoForgeClientSetup.install();
        }
    }
}
