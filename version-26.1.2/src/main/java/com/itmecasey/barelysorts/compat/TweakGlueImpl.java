package com.itmecasey.barelysorts.compat;

import com.itmecasey.barelysorts.client.MouseTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Minecraft 26.1.2: sends a container click through the screen's own {@code slotClicked}, so screens that override it
 * (the creative inventory, modded screens) see the same call a real click makes. The method is protected and its name
 * differs between the development and the shipped game, so it is found by its parameter types. Container click
 * buttons are 0 (left) and 1 (right); the mouse button numbers of the screen events are not used for clicks.
 */
public final class TweakGlueImpl implements MouseTweaks.Glue {
    private static final Method SLOT_CLICKED = find();

    private static Method find() {
        try {
            for (Method m : AbstractContainerScreen.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!Modifier.isStatic(m.getModifiers()) && m.getReturnType() == void.class && p.length == 4
                        && p[0] == Slot.class && p[1] == int.class && p[2] == int.class && p[3] == ContainerInput.class) {
                    m.setAccessible(true);
                    return m;
                }
            }
        } catch (RuntimeException e) {
            // Falls through: the tweaks stay off.
        }
        return null;
    }

    /** False when this build could not reach the click method; the tweaks then stay off. */
    public static boolean usable() {
        return SLOT_CLICKED != null;
    }

    /** Client startup: installs the glue (when usable) and switches the tweaks off if the Mouse Tweaks mod is loaded. */
    public static void setup(boolean mouseTweaksLoaded) {
        if (usable()) {
            MouseTweaks.install(new TweakGlueImpl());
        }
        MouseTweaks.detectOtherMod(mouseTweaksLoaded);
    }

    @Override
    public void click(AbstractContainerScreen<?> screen, int slotIndex, int button, boolean quickMove) {
        ContainerInput input = quickMove ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
        Slot slot = screen.getMenu().getSlot(slotIndex);
        try {
            SLOT_CLICKED.invoke(screen, slot, slotIndex, button, input);
        } catch (ReflectiveOperationException e) {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.handleContainerInput(screen.getMenu().containerId, slotIndex, button, input, mc.player);
        }
    }

    @Override
    public boolean buttonDown(boolean right) {
        return org.lwjgl.glfw.GLFW.glfwGetMouseButton(com.itmecasey.barelysorts.Compat.windowHandle(),
                right ? org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT : org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT)
                == org.lwjgl.glfw.GLFW.GLFW_PRESS;
    }

    @Override
    public boolean supports(AbstractContainerScreen<?> screen) {
        // The creative item tabs hand out copies of items; only its inventory tab is a plain inventory.
        return !(screen instanceof CreativeModeInventoryScreen creative) || creative.isInventoryOpen();
    }
}
