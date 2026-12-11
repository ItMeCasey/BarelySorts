package com.itmecasey.barelysorts.compat.jei;

import com.itmecasey.barelysorts.client.ScreenActions;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** JEI support: items dragged out of JEI's lists drop onto the void list panel. */
@JeiPlugin
public class SortsJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("barelysorts", "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler((Class) AbstractContainerScreen.class, new Handler());
    }

    private static final class Handler implements IGhostIngredientHandler<AbstractContainerScreen<?>> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(AbstractContainerScreen<?> gui, ITypedIngredient<I> ingredient,
                                                   boolean doStart) {
            int[] area = ScreenActions.voidTargetArea();
            if (area == null || ScreenActions.voidTargetScreen() != gui) {
                return List.of();
            }
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                return List.of();
            }
            Rect2i rect = new Rect2i(area[0], area[1], area[2], area[3]);
            return List.of(new Target<I>() {
                @Override
                public Rect2i getArea() {
                    return rect;
                }

                @Override
                public void accept(I ignored) {
                    ScreenActions.voidDrop(stack);
                }
            });
        }

        // Called when a drag ends; nothing to clean up.
        public void onComplete() {
        }
    }
}
