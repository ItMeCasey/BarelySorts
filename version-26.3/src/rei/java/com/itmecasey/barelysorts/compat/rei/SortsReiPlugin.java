package com.itmecasey.barelysorts.compat.rei;

import com.itmecasey.barelysorts.client.ScreenActions;
import java.util.List;
import java.util.stream.Stream;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.drag.DraggableStack;
import me.shedaniel.rei.api.client.gui.drag.DraggableStackVisitor;
import me.shedaniel.rei.api.client.gui.drag.DraggedAcceptorResult;
import me.shedaniel.rei.api.client.gui.drag.DraggingContext;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

/** REI support: items dragged out of REI's lists drop onto the void list panel. */
public class SortsReiPlugin implements REIClientPlugin {
    /** Keeps REI's item list off the open panel. */
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void registerExclusionZones(ExclusionZones zones) {
        zones.register((Class) AbstractContainerScreen.class, screen -> {
            int[] area = ScreenActions.voidTargetArea();
            if (area == null || ScreenActions.voidTargetScreen() != screen) {
                return List.of();
            }
            return List.of(new Rectangle(area[0], area[1], area[2], area[3]));
        });
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        registry.registerDraggableStackVisitor(new Visitor());
    }

    private static final class Visitor implements DraggableStackVisitor<Screen> {
        @Override
        public <R extends Screen> boolean isHandingScreen(R screen) {
            return screen != null && ScreenActions.voidTargetScreen() == screen;
        }

        @Override
        public Stream<BoundsProvider> getDraggableAcceptingBounds(DraggingContext<Screen> context,
                                                                  DraggableStack stack) {
            int[] area = ScreenActions.voidTargetArea();
            if (area == null || !(stack.getStack().getValue() instanceof ItemStack)) {
                return Stream.empty();
            }
            return Stream.of(BoundsProvider.ofRectangle(new Rectangle(area[0], area[1], area[2], area[3])));
        }

        @Override
        public DraggedAcceptorResult acceptDraggedStack(DraggingContext<Screen> context, DraggableStack stack) {
            if (stack.getStack().getValue() instanceof ItemStack item && ScreenActions.voidDrop(item)) {
                return DraggedAcceptorResult.ACCEPTED;
            }
            return DraggedAcceptorResult.PASS;
        }
    }
}
