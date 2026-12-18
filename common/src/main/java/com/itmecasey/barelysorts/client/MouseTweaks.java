package com.itmecasey.barelysorts.client;

import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Sorter;
import com.itmecasey.barelysorts.config.ClientConfigGlue;
import com.itmecasey.barelysorts.tweaks.TweakClicks;
import com.itmecasey.barelysorts.tweaks.TweakConfig;
import com.itmecasey.barelysorts.tweaks.TweakLogic;
import com.itmecasey.barelysorts.tweaks.TweakOptOut;
import com.itmecasey.barelysorts.tweaks.TweakSettings;
import com.itmecasey.barelysorts.tweaks.TweakSlots;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mouse tweaks on container screens: right-drag spreads one item per slot, left-drag gathers the same item into the
 * cursor stack, Shift+left-drag quick-moves every slot crossed, the wheel moves single items between inventories,
 * Ctrl+click tops up existing stacks in the other inventory, and Ctrl+Shift+click moves every item of that type.
 * Everything is sent as ordinary container clicks, so any server accepts it. The logic is in {@link TweakLogic}; this
 * class reads the game's menu, tracks which drag is running, and forwards the loader layers' screen events.
 */
public final class MouseTweaks {
    /** The version-specific part: how to send one container click, and the state of the right button. */
    public interface Glue {
        /** Sends a container click for the slot, as if the player clicked it. {@code button} is 0 left, 1 right. */
        void click(AbstractContainerScreen<?> screen, int slotIndex, int button, boolean quickMove);

        boolean rightMouseDown();

        /** False on screens where container clicks do not mean what they do in a plain menu (creative item tabs). */
        boolean supports(AbstractContainerScreen<?> screen);
    }

    private enum Mode { NONE, DISTRIBUTE, GATHER, SHIFT }

    /** Quick moves sent per frame by a Ctrl+Shift+click, so a big move is spread over a few frames. */
    private static final int JOB_BUDGET = 6;
    private static final int MAX_SLOTS_PER_FRAME = 16;

    private static Glue glue;
    private static Mode mode = Mode.NONE;
    private static AbstractContainerScreen<?> modeScreen;
    private static final Set<Integer> visited = new HashSet<>();
    private static double lastX;
    private static double lastY;
    private static int swallowButton = -1;
    private static TweakLogic.MoveAllJob job;
    private static AbstractContainerScreen<?> jobScreen;
    /** Dev tour only: stands in for the physical button and Shift state, which a test must not touch. Null means read the real state. */
    private static Boolean testHeld;
    private static Boolean testShift;

    private MouseTweaks() {
    }

    /** Dev tour only: fakes the held button and the Shift key for drags. Pass nulls to read the real state again. */
    public static void setTestInput(Boolean held, Boolean shift) {
        testHeld = held;
        testShift = shift;
    }

    public static void install(Glue implementation) {
        glue = implementation;
    }

    /** Call once at startup. Switches the tweaks off, with one log line, when the Mouse Tweaks mod is loaded. */
    public static void detectOtherMod(boolean mouseTweaksLoaded) {
        if (TweakSettings.setOtherModLoaded(mouseTweaksLoaded)) {
            ClientConfigGlue.logInfo("Barely Sorts: the Mouse Tweaks mod is installed, so Barely Sorts' own mouse "
                    + "tweaks are switched off");
        }
    }

    /** True when the tweaks can act at all: a build with the glue, the master switch on, no Mouse Tweaks mod. */
    public static boolean available() {
        return glue != null && TweakSettings.active();
    }

    /**
     * True when the tweaks handle clicks on this screen, which replaces the older Ctrl and Shift click moves that went
     * through the server.
     */
    public static boolean handles(AbstractContainerScreen<?> screen) {
        return available() && glue.supports(screen) && !optedOut(screen);
    }

    private static boolean optedOut(AbstractContainerScreen<?> screen) {
        List<String> names = new ArrayList<>();
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            names.add(c.getName());
        }
        for (Class<?> c = screen.getMenu().getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            names.add(c.getName());
        }
        String type;
        try {
            type = String.valueOf(BuiltInRegistries.MENU.getKey(screen.getMenu().getType()));
        } catch (UnsupportedOperationException e) {
            type = null;
        }
        return TweakOptOut.matches(names, type);
    }

    // ---- the menu as the tweak logic sees it ----

    private static final class Menu implements TweakSlots, TweakClicks {
        private final AbstractContainerScreen<?> screen;
        private final AbstractContainerMenu menu;
        private final Set<Integer> locked;
        private final Map<String, ItemStack> samples = new HashMap<>();
        private final Map<Object, Integer> sides = new IdentityHashMap<>();

        Menu(AbstractContainerScreen<?> screen) {
            this.screen = screen;
            this.menu = screen.getMenu();
            this.locked = ScreenActions.lockedMenuSlots(screen);
        }

        String keyOf(ItemStack stack) {
            if (stack.isEmpty()) {
                return null;
            }
            String key = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "#" + Compat.dataHash(stack);
            samples.putIfAbsent(key, stack.copy());
            return key;
        }

        @Override public int size() { return menu.slots.size(); }
        @Override public String key(int slot) { return keyOf(menu.getSlot(slot).getItem()); }
        @Override public int count(int slot) { return menu.getSlot(slot).getItem().getCount(); }

        @Override
        public int limit(int slot, String key) {
            ItemStack sample = samples.get(key);
            Slot s = menu.getSlot(slot);
            if (sample == null || !s.isActive() || !s.mayPlace(sample)) {
                return 0;
            }
            return Math.min(s.getMaxStackSize(sample), sample.getMaxStackSize());
        }

        @Override
        public int side(int slot) {
            return sides.computeIfAbsent(menu.getSlot(slot).container, c -> sides.size());
        }

        @Override public int y(int slot) { return menu.getSlot(slot).y; }

        @Override
        public boolean output(int slot) {
            Slot s = menu.getSlot(slot);
            return !s.isActive() || Sorter.isOutputSlot(s);
        }

        @Override
        public boolean canTake(int slot) {
            return menu.getSlot(slot).mayPickup(Minecraft.getInstance().player);
        }

        @Override public boolean locked(int slot) { return locked.contains(slot); }

        @Override
        public void click(int slot, int button, Kind kind) {
            glue.click(screen, slot, button, kind == Kind.QUICK_MOVE);
        }
    }

    private static int slotIndexAt(AbstractContainerScreen<?> screen, double x, double y) {
        Slot slot = ScreenActions.slotUnder(screen, x, y);
        return slot == null || !slot.isActive() ? -1 : slot.index;
    }

    // ---- events ----

    private static void reset() {
        mode = Mode.NONE;
        modeScreen = null;
        visited.clear();
    }

    /**
     * A mouse button went down. Returns true when the click was used (the loader cancels it); the matching release is
     * then swallowed too, so the game never sees half of a click.
     */
    public static boolean onPress(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int button,
                                  boolean ctrl, boolean shift) {
        reset();
        if (!handles(screen)) {
            return false;
        }
        int hovered = slotIndexAt(screen, mouseX, mouseY);
        if (hovered < 0) {
            return false;
        }
        TweakConfig cfg = TweakSettings.get();
        Menu m = new Menu(screen);
        ItemStack carried = screen.getMenu().getCarried();
        String carriedKey = m.keyOf(carried);
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
        boolean right = button == InputConstants.MOUSE_BUTTON_RIGHT;
        if (left && ctrl && !m.output(hovered)) {
            if (!carried.isEmpty()) {
                return false;
            }
            if (shift && cfg.ctrlShiftClickMoveAll()) {
                job = new TweakLogic.MoveAllJob(m, hovered);
                jobScreen = screen;
                job.step(m, m, JOB_BUDGET);
                swallowButton = button;
                return true;
            }
            if (!shift && cfg.ctrlClickRestock()) {
                TweakLogic.restock(m, hovered, m);
                swallowButton = button;
                return true;
            }
            return false;
        }
        if (left && shift && !ctrl && cfg.lmbTweakWithoutItem() && carried.isEmpty() && !m.output(hovered)) {
            mode = Mode.SHIFT;
            modeScreen = screen;
            visited.add(hovered);
            lastX = mouseX;
            lastY = mouseY;
            TweakLogic.quickMove(m, hovered, m);
            swallowButton = button;
            return true;
        }
        if (left && !shift && !ctrl && cfg.lmbTweakWithItem()) {
            if (carried.isEmpty()) {
                // The game picks the stack up; the drag that follows gathers more of it.
                if (TweakLogic.movable(m, hovered)) {
                    mode = Mode.GATHER;
                    modeScreen = screen;
                    visited.add(hovered);
                    lastX = mouseX;
                    lastY = mouseY;
                }
                return false;
            }
            if (carriedKey.equals(m.key(hovered))
                    && TweakLogic.gather(m, carriedKey, carried.getCount(), hovered, m)) {
                mode = Mode.GATHER;
                modeScreen = screen;
                visited.add(hovered);
                lastX = mouseX;
                lastY = mouseY;
                swallowButton = button;
                return true;
            }
            return false;
        }
        if (right && !shift && !ctrl && cfg.rmbTweak() && !carried.isEmpty()
                && TweakLogic.distribute(m, carriedKey, hovered, m)) {
            mode = Mode.DISTRIBUTE;
            modeScreen = screen;
            visited.add(hovered);
            lastX = mouseX;
            lastY = mouseY;
            swallowButton = button;
            return true;
        }
        return false;
    }

    /** A mouse button went up. Returns true when it ends a click the tweaks used, so the loader cancels it. */
    public static boolean onRelease(int button) {
        if (mode == Mode.DISTRIBUTE ? button == InputConstants.MOUSE_BUTTON_RIGHT
                : button == InputConstants.MOUSE_BUTTON_LEFT) {
            reset();
        }
        if (button == swallowButton) {
            swallowButton = -1;
            return true;
        }
        return false;
    }

    /** Called every frame from the screen's draw hook with the pointer position. Follows a drag in progress. */
    public static void onFrame(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (testHeld == null) {
            frame(screen, mouseX, mouseY);
        }
    }

    /** Dev tour only: the same as a frame, driven by the test with the faked input. */
    public static void frameForTest(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        frame(screen, mouseX, mouseY);
    }

    private static void frame(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!handles(screen)) {
            job = null;
            reset();
            return;
        }
        if (job != null) {
            if (jobScreen != screen || job.step(new Menu(screen), new Menu(screen), JOB_BUDGET)) {
                job = null;
            }
        }
        if (mode == Mode.NONE) {
            return;
        }
        boolean held = testHeld != null ? testHeld
                : mode == Mode.DISTRIBUTE ? glue.rightMouseDown() : Compat.leftMouseDown();
        boolean shiftHeld = testShift != null ? testShift : KeyBindings.shiftDown();
        if (modeScreen != screen || !held || (mode == Mode.SHIFT && !shiftHeld)) {
            reset();
            return;
        }
        Menu m = new Menu(screen);
        List<Integer> path = TweakLogic.crossed(lastX, lastY, mouseX, mouseY, 4,
                (x, y) -> slotIndexAt(screen, x, y));
        lastX = mouseX;
        lastY = mouseY;
        int handled = 0;
        for (int slot : path) {
            if (handled >= MAX_SLOTS_PER_FRAME) {
                break;
            }
            if (!visited.add(slot)) {
                continue;
            }
            handled++;
            ItemStack carried = screen.getMenu().getCarried();
            switch (mode) {
                case DISTRIBUTE -> {
                    if (carried.isEmpty()) {
                        reset();
                        return;
                    }
                    TweakLogic.distribute(m, m.keyOf(carried), slot, m);
                }
                case GATHER -> {
                    if (!carried.isEmpty()) {
                        TweakLogic.gather(m, m.keyOf(carried), carried.getCount(), slot, m);
                    }
                }
                case SHIFT -> TweakLogic.quickMove(m, slot, m);
                default -> {
                }
            }
        }
    }

    /** The wheel turned over the screen. Returns true when it moved items, so the loader cancels the scroll. */
    public static boolean onScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {
        if (!handles(screen) || !TweakSettings.get().wheelTweak() || !screen.getMenu().getCarried().isEmpty()) {
            return false;
        }
        int hovered = slotIndexAt(screen, mouseX, mouseY);
        if (hovered < 0) {
            return false;
        }
        Menu m = new Menu(screen);
        return TweakLogic.wheel(m, hovered, scrollY, TweakSettings.get(), m) > 0;
    }
}
