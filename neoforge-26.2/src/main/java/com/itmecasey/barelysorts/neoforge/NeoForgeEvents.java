package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.Autofill;
import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.client.AutofillSync;
import com.itmecasey.barelysorts.client.KeyBindings;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.itmecasey.barelysorts.client.ScreenActions;
import com.itmecasey.barelysorts.compat.DrawImpl;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-side hooks: autofill runs each player tick, and its state is dropped on logout. */
@EventBusSubscriber(modid = BarelySorts.MODID)
public final class NeoForgeEvents {
    private NeoForgeEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Autofill.tick(player);
        }
    }

    /** A listed item is deleted before the pickup, so it never enters the inventory. */
    @SubscribeEvent
    public static void onPickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof ServerPlayer player
                && com.itmecasey.barelysorts.VoidList.capture(player, event.getItemEntity())) {
            event.setCanPickup(net.minecraft.util.TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Autofill.forget(event.getEntity().getUUID());
    }
}

/** Client-side hooks: the buttons and the middle-click and R sorting on container screens. */
@EventBusSubscriber(modid = BarelySorts.MODID, value = Dist.CLIENT)
final class NeoForgeScreenEvents {
    private NeoForgeScreenEvents() {
    }

    @SubscribeEvent
    // Foreground, not Post: it fires before the game queues its tooltip, so tooltips stay on top.
    public static void onRender(ScreenEvent.Render.Foreground event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            ScreenActions.render(screen, new DrawImpl(event.getGuiGraphics()), event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && ScreenActions.mouseButton(screen, event.getMouseX(), event.getMouseY(), event.getMouseButtonEvent().button())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onMouseRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && ScreenActions.mouseReleased(screen, event.getMouseX(), event.getMouseY(), event.getMouseButtonEvent().button())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && ScreenActions.mouseScrolled(screen, event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    /** Tells the server the saved autofill setting on every join. */
    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        AutofillSync.sendSaved();
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && ScreenActions.key(screen, event.getKeyCode(), m -> m.matches(
                        new net.minecraft.client.input.KeyEvent(event.getKeyCode(), event.getScanCode(), 0)))) {
            event.setCanceled(true);
        }
    }
}

/** Key mappings are registered on the mod bus, on the client only. */
@EventBusSubscriber(modid = BarelySorts.MODID, value = Dist.CLIENT)
final class NeoForgeKeys {
    private NeoForgeKeys() {
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        KeyBindings.all().forEach(event::register);
    }
}
