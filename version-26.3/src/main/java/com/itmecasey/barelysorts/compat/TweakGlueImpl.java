package com.itmecasey.barelysorts.compat;

import com.itmecasey.barelysorts.client.MouseTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Method;

/**
 * Minecraft 26.3: sends a container click through the screen's own {@code slotClicked}, so screens that override it
 * (the creative inventory, modded screens) see the same call a real click makes. The method is protected, so it is
 * reached by reflection; Minecraft 26 ships with its names intact. Container click buttons are 0 (left) and 1
 * (right); the mouse button numbers of the screen events (1 left, 2 middle, 3 right here) are not used for clicks.
 */
public final class TweakGlueImpl implements MouseTweaks.Glue {
    private static final Method SLOT_CLICKED = find();

    private static Method find() {
        try {
            Method m = AbstractContainerScreen.class.getDeclaredMethod("slotClicked", Slot.class, int.class, int.class,
                    ContainerInput.class);
            m.setAccessible(true);
            return m;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** False when this build could not reach the click method; the tweaks then stay off. */
    public static boolean usable() {
        return SLOT_CLICKED != null;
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
    public boolean rightMouseDown() {
        return Minecraft.getInstance().mouseHandler.isRightPressed();
    }

    @Override
    public boolean supports(AbstractContainerScreen<?> screen) {
        // The creative item tabs hand out copies of items; only its inventory tab is a plain inventory.
        return !(screen instanceof CreativeModeInventoryScreen creative) || creative.isInventoryOpen();
    }
}
