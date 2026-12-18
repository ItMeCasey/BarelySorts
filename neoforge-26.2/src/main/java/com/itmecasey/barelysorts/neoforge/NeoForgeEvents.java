package com.itmecasey.barelysorts.neoforge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.client.ScreenActions;
import com.itmecasey.barelysorts.compat.DrawImpl;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

// core-bypass: Barely Core has no events for other mods' screens (draw, mouse, scroll, key on any container screen)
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
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                && ScreenActions.key(screen, event.getKeyCode(), m -> m.matches(
                        new net.minecraft.client.input.KeyEvent(event.getKeyCode(), event.getScanCode(), 0)))) {
            event.setCanceled(true);
        }
    }
}

