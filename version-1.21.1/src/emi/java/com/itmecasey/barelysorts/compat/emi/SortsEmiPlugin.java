package com.itmecasey.barelysorts.compat.emi;

import com.itmecasey.barelysorts.client.ScreenActions;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/** EMI support: items dragged out of EMI's lists drop onto the void list panel. */
@EmiEntrypoint
public class SortsEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericDragDropHandler(new Handler());
        // Keeps EMI's item list off the open panel.
        registry.addGenericExclusionArea((screen, consumer) -> {
            int[] area = ScreenActions.voidTargetArea();
            if (area != null && ScreenActions.voidTargetScreen() == screen) {
                consumer.accept(new Bounds(area[0], area[1], area[2], area[3]));
            }
        });
    }

    private static final class Handler implements EmiDragDropHandler<Screen> {
        @Override
        public boolean dropStack(Screen screen, EmiIngredient ingredient, int x, int y) {
            int[] area = ScreenActions.voidTargetArea();
            if (area == null || ScreenActions.voidTargetScreen() != screen
                    || x < area[0] || y < area[1] || x >= area[0] + area[2] || y >= area[1] + area[3]) {
                return false;
            }
            for (EmiStack stack : ingredient.getEmiStacks()) {
                ItemStack item = stack.getItemStack();
                if (!item.isEmpty()) {
                    ScreenActions.voidDrop(item);
                    return true;
                }
            }
            return false;
        }
    }
}
