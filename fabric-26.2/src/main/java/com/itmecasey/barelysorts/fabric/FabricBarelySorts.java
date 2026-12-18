package com.itmecasey.barelysorts.fabric;

import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.ServerHooks;
import com.itmecasey.barelysorts.compat.CompatImpl;
import com.itmecasey.barelysorts.compat.SortNetwork;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric entry point. Everything shared lives in common/ and Barely Core; this class only starts them. */
public final class FabricBarelySorts implements ModInitializer {
    @Override
    public void onInitialize() {
        Compat.init(new CompatImpl());
        // Settings (with the settings screen Mod Menu shows), the packet and the server side.
        CoreSettings.init(FabricLoader.getInstance().getConfigDir());
        Platform.init(() -> FabricLoader.getInstance().getConfigDir(), (containerId, group, method, key, lockedIds) -> {
        });
        SortNetwork.install();
        ServerHooks.install();
    }
}
