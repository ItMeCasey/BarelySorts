package com.itmecasey.barelysorts.forge;

import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.client.ScreenActions;
import com.itmecasey.barelysorts.compat.DrawImpl;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// core-bypass: Barely Core has no events for other mods' screens (draw, mouse, scroll, key on any container screen)
@Mod.EventBusSubscriber(modid = BarelySorts.MODID)
public final class ForgeEvents {
    private ForgeEvents() {
    }

    /** Client-side hooks: the buttons and the middle-click and R sorting on container screens. */
    @Mod.EventBusSubscriber(modid = BarelySorts.MODID, value = Dist.CLIENT)
    public static final class Screens {
        private Screens() {
        }

        @SubscribeEvent
        public static void onRender(ScreenEvent.Render.Post event) {
            if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
                ScreenActions.render(screen, new DrawImpl(event.getGuiGraphics()), event.getMouseX(), event.getMouseY());
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void onMouse(ScreenEvent.MouseButtonPressed.Pre event) {
            if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                    && ScreenActions.mouseButton(screen, event.getMouseX(), event.getMouseY(), event.getButton())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void onMouseRelease(ScreenEvent.MouseButtonReleased.Pre event) {
            if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                    && ScreenActions.mouseReleased(screen, event.getMouseX(), event.getMouseY(), event.getButton())) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
            if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                    && ScreenActions.mouseScrolled(screen, event.getMouseX(), event.getMouseY(), event.getScrollDelta())) {
                event.setCanceled(true);
            }
        }
        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void onKey(ScreenEvent.KeyPressed.Pre event) {
            if (event.getScreen() instanceof AbstractContainerScreen<?> screen
                    && ScreenActions.key(screen, event.getKeyCode(), m -> m.matches(event.getKeyCode(), event.getScanCode()))) {
                event.setCanceled(true);
            }
        }
    }
}
