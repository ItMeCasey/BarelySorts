package com.itmecasey.barelysorts.forge;

import com.itmecasey.barelysorts.Autofill;
import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.client.AutofillSync;
import com.itmecasey.barelysorts.compat.CompatImpl;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/**
 * Forge entry point for Minecraft 26.1.2. Everything shared lives in common/; this class only wires Forge into it.
 */
@Mod(BarelySorts.MODID)
public final class ForgeBarelySorts {
    private static final int PROTOCOL = 1;
    private static SimpleChannel channel;

    public ForgeBarelySorts(FMLJavaModLoadingContext context) {
        Compat.init(new CompatImpl());
        channel = ChannelBuilder.named(Identifier.fromNamespaceAndPath(BarelySorts.MODID, "sort"))
                .networkProtocolVersion(PROTOCOL)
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
        ModConfigEvent.Loading.getBus(context.getModBusGroup()).addListener((ModConfigEvent.Loading e) -> onConfig(e.getConfig()));
        ModConfigEvent.Reloading.getBus(context.getModBusGroup()).addListener((ModConfigEvent.Reloading e) -> onConfig(e.getConfig()));

        Platform.init(FMLPaths.CONFIGDIR::get,
                (containerId, group, method, key, lockedIds) -> channel.send(
                        new ForgeSortMessage(containerId, group, method, key, lockedIds),
                        PacketDistributor.SERVER.noArg()));

        TickEvent.PlayerTickEvent.Post.BUS.addListener((TickEvent.PlayerTickEvent.Post e) -> {
            if (e.player() instanceof ServerPlayer player) {
                Autofill.tick(player);
            }
        });
        // A listed item is deleted before the pickup, so it never enters the inventory.
        net.minecraftforge.event.entity.player.EntityItemPickupEvent.BUS.addListener(
                (net.minecraftforge.event.entity.player.EntityItemPickupEvent e) ->
                        e.getEntity() instanceof ServerPlayer player
                                && com.itmecasey.barelysorts.VoidList.capture(player, e.getItem()));
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) ->
                Autofill.forget(e.getEntity().getUUID()));

        if (FMLEnvironment.dist.isClient()) {
            ClientSetup.install(context.getModBusGroup());
        }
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
