package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.compat.CompatImpl;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** NeoForge entry point. Everything shared lives in common/; this class only wires NeoForge into it. */
@Mod(BarelySorts.MODID)
public final class NeoForgeBarelySorts {
    public NeoForgeBarelySorts(IEventBus modBus, ModContainer container) {
        Compat.init(new CompatImpl());
        modBus.addListener(this::registerPayloads);
        // The client config: config/barelysorts-client.toml, with an in-game screen from the mod list.
        com.itmecasey.barelysorts.config.ClientConfigGlue.install(FMLPaths.CONFIGDIR.get(), NeoForgeConfig::read,
                NeoForgeConfig::write);
        container.registerConfig(ModConfig.Type.CLIENT, NeoForgeConfig.SPEC,
                com.itmecasey.barelysorts.config.SettingsSchema.FILE_NAME);
        modBus.addListener((ModConfigEvent.Loading e) -> onConfig(e.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading e) -> onConfig(e.getConfig()));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoForgeConfigScreen.register(container);
        }
        Platform.init(FMLPaths.CONFIGDIR::get,
                (containerId, group, method, key, lockedIds) -> ClientPacketDistributor.sendToServer(
                        new NeoForgeSortPayload(containerId, group, method, key, lockedIds)));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoForgeClientSetup.install();
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(NeoForgeSortPayload.TYPE, NeoForgeSortPayload.CODEC,
                NeoForgeSortPayload::handle);
    }

    private static void onConfig(ModConfig config) {
        if (config.getSpec() == NeoForgeConfig.SPEC) {
            com.itmecasey.barelysorts.config.ClientConfigGlue.loaded();
            com.itmecasey.barelysorts.tweaks.TweakSettings.set(NeoForgeConfig.readTweaks());
            com.itmecasey.barelysorts.tweaks.TweakSettings.setDebug(NeoForgeConfig.readDebug());
            com.itmecasey.barelysorts.tweaks.TweakSettings.setStore(NeoForgeConfig::writeTweaks);
        }
    }
}
