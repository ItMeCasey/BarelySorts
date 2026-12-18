package com.itmecasey.barelysorts.forge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Platform;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraft.resources.ResourceLocation;

/** Forge entry point. Everything shared lives in common/; this class only wires Forge into it. */
@Mod(BarelySorts.MODID)
public final class ForgeBarelySorts {
    private static SimpleChannel channel;

    public ForgeBarelySorts(FMLJavaModLoadingContext context) {
        com.itmecasey.barelysorts.Compat.init(new com.itmecasey.barelysorts.compat.CompatImpl());
        channel = ChannelBuilder.named(ResourceLocation.fromNamespaceAndPath(BarelySorts.MODID, "sort"))
                .networkProtocolVersion(1)
                .optional()
                .simpleChannel();
        channel.messageBuilder(ForgeSortMessage.class)
                .codec(ForgeSortMessage.CODEC)
                .consumerMainThread(ForgeSortMessage::handle)
                .add();

        // The client config: config/barelysorts-client.toml.
        com.itmecasey.barelysorts.config.ClientConfigGlue.install(FMLPaths.CONFIGDIR.get(), ForgeConfig::read,
                ForgeConfig::write);
        context.registerConfig(ModConfig.Type.CLIENT, ForgeConfig.SPEC,
                com.itmecasey.barelysorts.config.SettingsSchema.FILE_NAME);
        context.getModEventBus().addListener((ModConfigEvent.Loading e) -> onConfig(e.getConfig()));
        context.getModEventBus().addListener((ModConfigEvent.Reloading e) -> onConfig(e.getConfig()));

        Platform.init(FMLPaths.CONFIGDIR::get,
                (containerId, group, method, key, lockedIds) -> channel.send(
                        new ForgeSortMessage(containerId, group, method, key, lockedIds), PacketDistributor.SERVER.noArg()));
        Platform.setKeyCodeReader(mapping -> mapping.getKey().getValue());
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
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

    private static void onConfig(ModConfig config) {
        if (config.getSpec() == ForgeConfig.SPEC) {
            com.itmecasey.barelysorts.config.ClientConfigGlue.loaded();
            com.itmecasey.barelysorts.tweaks.TweakSettings.set(ForgeConfig.readTweaks());
            com.itmecasey.barelysorts.tweaks.TweakSettings.setDebug(ForgeConfig.readDebug());
            com.itmecasey.barelysorts.tweaks.TweakSettings.setStore(ForgeConfig::writeTweaks);
        }
    }
}
