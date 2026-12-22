package com.itmecasey.barelysorts.client;

import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Sorter;
import com.itmecasey.barelysorts.config.ClientConfigGlue;
import com.itmecasey.barelysorts.tweaks.DragState;
import com.itmecasey.barelysorts.tweaks.GuardedSlots;
import com.itmecasey.barelysorts.tweaks.TweakRules;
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
 * Ctrl+click moves one item at a time into the other inventory, and Ctrl+Shift+click moves every item of that type.
 * Everything is sent as ordinary container clicks, so any server accepts it. The logic is in {@link TweakLogic}; this
 * class reads the game's menu, tracks which drag is running, and forwards the loader layers' screen events.
 */
public final class MouseTweaks {
    /** The version-specific part: how to send one container click, and the state of the right button. */
    public interface Glue {
        /** Sends a container click for the slot, as if the player clicked it. {@code button} is 0 left, 1 right. */
        void click(AbstractContainerScreen<?> screen, int slotIndex, int button, boolean quickMove);

        /** Whether a mouse button is physically down; a safety net for a release event that never came. */
        boolean buttonDown(boolean right);

        /** False on screens where container clicks do not mean what they do in a plain menu (creative item tabs). */
        boolean supports(AbstractContainerScreen<?> screen);
    }

    /** Quick moves sent per frame by a Ctrl+Shift+click, so a big move is spread over a few frames. */
    private static final int JOB_BUDGET = 6;
    private static final int MAX_SLOTS_PER_FRAME = 16;

    private static Glue glue;
    private static final DragState drag = new DragState();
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
        TweakSettings.setDebugSink(ClientConfigGlue::logInfo);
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

    private static final class Raw implements TweakSlots, TweakClicks {
        private final AbstractContainerScreen<?> screen;
        private final AbstractContainerMenu menu;
        private final Set<Integer> locked;
        private final Map<String, ItemStack> samples = new HashMap<>();
        private final Map<Object, Integer> sides = new IdentityHashMap<>();

        Raw(AbstractContainerScreen<?> screen) {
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

    /** Whether the menu or its screen has its own click handling; remembered per class. */
    private static final Map<Class<?>, Boolean> CUSTOM_CLICKS = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean customClicks(AbstractContainerScreen<?> screen) {
        return CUSTOM_CLICKS.computeIfAbsent(screen.getMenu().getClass(), menuClass ->
                TweakRules.declaresClickOverride(menuClass, AbstractContainerMenu.class,
                        net.minecraft.world.entity.player.Player.class))
                || CUSTOM_CLICKS.computeIfAbsent(screen.getClass(), screenClass ->
                TweakRules.declaresClickOverride(screenClass, AbstractContainerScreen.class,
                        net.minecraft.world.entity.player.Player.class) || declaresSlotClicked(screenClass));
    }

    /** A screen that overrides {@code slotClicked} (found by its parameters: Slot, int, int, and the click type). */
    private static boolean declaresSlotClicked(Class<?> screenClass) {
        for (Class<?> c = screenClass; c != null && c != AbstractContainerScreen.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraft.")) {
                continue;
            }
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!m.isSynthetic() && p.length == 4 && p[0] == Slot.class && p[1] == int.class && p[2] == int.class) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The role a mod gave this slot (by interface or by registered class), or null. */
    private static com.itmecasey.barelysorts.api.TweakRole explicitRole(Slot slot) {
        if (slot instanceof com.itmecasey.barelysorts.api.TweakSlot marked) {
            return marked.tweakRole();
        }
        List<String> names = new ArrayList<>();
        for (Class<?> c = slot.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            names.add(c.getName());
        }
        return com.itmecasey.barelysorts.tweaks.TweakRoles.find(names);
    }

    /** The menu as the tweaks see it: the raw slots with {@link GuardedSlots} applied, and clicks sent to the game. */
    private static final class Menu implements TweakSlots, TweakClicks {
        private final Raw raw;
        private final TweakSlots guarded;

        Menu(AbstractContainerScreen<?> screen) {
            this.raw = new Raw(screen);
            AbstractContainerMenu menu = screen.getMenu();
            net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
            this.guarded = new GuardedSlots(raw, customClicks(screen),
                    i -> menu.getSlot(i).container == player.getInventory(), i -> explicitRole(menu.getSlot(i)));
        }

        String keyOf(ItemStack stack) { return raw.keyOf(stack); }
        @Override public int size() { return guarded.size(); }
        @Override public String key(int slot) { return guarded.key(slot); }
        @Override public int count(int slot) { return guarded.count(slot); }
        @Override public int limit(int slot, String key) { return guarded.limit(slot, key); }
        @Override public int side(int slot) { return guarded.side(slot); }
        @Override public int y(int slot) { return guarded.y(slot); }
        @Override public boolean output(int slot) { return guarded.output(slot); }
        @Override public boolean canTake(int slot) { return guarded.canTake(slot); }
        @Override public boolean locked(int slot) { return guarded.locked(slot); }
        @Override public void click(int slot, int button, Kind kind) { raw.click(slot, button, kind); }
    }

    private static int slotIndexAt(AbstractContainerScreen<?> screen, double x, double y) {
        Slot slot = ScreenActions.slotUnder(screen, x, y);
        return slot == null || !slot.isActive() ? -1 : slot.index;
    }

    // ---- events ----

    private static void reset() {
        drag.reset("new press");
    }

    /**
     * A mouse button went down. Returns true when the click was used (the loader cancels it); the matching release is
     * then swallowed too, so the game never sees half of a click.
     */
    public static boolean onPress(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int button,
                                  boolean ctrl, boolean shift) {
        reset();
        if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            drag.pressed(button == InputConstants.MOUSE_BUTTON_RIGHT);
        }
        TweakSettings.debug("press button " + button + " at " + (int) mouseX + "," + (int) mouseY + " ctrl=" + ctrl + " shift=" + shift
                + " handles=" + handles(screen) + " slot=" + slotIndexAt(screen, mouseX, mouseY));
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
                TweakLogic.pushOne(m, hovered, cfg.wheelSearchOrder(), m);
                swallowButton = button;
                return true;
            }
            return false;
        }
        if (left && shift && !ctrl && cfg.lmbTweakWithoutItem() && carried.isEmpty() && !m.output(hovered)) {
            drag.start(DragState.Mode.SHIFT, screen, hovered, mouseX, mouseY);
            TweakSettings.debug("drag " + DragState.Mode.SHIFT + " started on slot " + hovered);
            TweakLogic.quickMove(m, hovered, m);
            swallowButton = button;
            return true;
        }
        if (left && !shift && !ctrl && cfg.lmbTweakWithItem()) {
            if (carried.isEmpty()) {
                // The game picks the stack up; the drag that follows gathers more of it.
                if (TweakLogic.movable(m, hovered)) {
                    drag.start(DragState.Mode.GATHER, screen, hovered, mouseX, mouseY);
            TweakSettings.debug("drag " + DragState.Mode.GATHER + " started on slot " + hovered);
                }
                return false;
            }
            if (carriedKey.equals(m.key(hovered))
                    && TweakLogic.gather(m, carriedKey, carried.getCount(), hovered, m)) {
                drag.start(DragState.Mode.GATHER, screen, hovered, mouseX, mouseY);
            TweakSettings.debug("drag " + DragState.Mode.GATHER + " started on slot " + hovered);
                swallowButton = button;
                return true;
            }
            return false;
        }
        if (right && !shift && !ctrl && cfg.rmbTweak() && !carried.isEmpty()
                && TweakLogic.distribute(m, carriedKey, hovered, m)) {
            drag.start(DragState.Mode.DISTRIBUTE, screen, hovered, mouseX, mouseY);
            TweakSettings.debug("drag " + DragState.Mode.DISTRIBUTE + " started on slot " + hovered);
            swallowButton = button;
            return true;
        }
        return false;
    }

    /** A mouse button went up. Returns true when it ends a click the tweaks used, so the loader cancels it. */
    public static boolean onRelease(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            TweakSettings.debug("release button " + button + (drag.lastResetReason().isEmpty() ? "" : "; drag ended: " + drag.lastResetReason()));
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

    /** Whether a button is physically down, from the version glue (the game's own flag is not kept inside a screen on 26.x). */
    private static boolean physicallyDown(boolean right) {
        return glue == null || glue.buttonDown(right);
    }

    /** Whether the left button is held now, for the older shift drag too. Tracked from the press and release events. */
    /** Called for every mouse press on a container screen, whether or not anything handles it. */
    public static void trackPress(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            drag.pressed(button == InputConstants.MOUSE_BUTTON_RIGHT);
        }
    }

    /** Called for every mouse release on a container screen. */
    public static void trackRelease(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            drag.released(button == InputConstants.MOUSE_BUTTON_RIGHT);
        }
    }

    public static boolean leftHeld() {
        return testHeld != null ? testHeld : drag.leftDown() && physicallyDown(false);
    }

    private static void frame(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!handles(screen)) {
            job = null;
            drag.reset("tweaks not handling this screen");
            return;
        }
        if (job != null) {
            if (jobScreen != screen || job.step(new Menu(screen), new Menu(screen), JOB_BUDGET)) {
                job = null;
            }
        }
        if (drag.mode() == DragState.Mode.NONE) {
            return;
        }
        DragState.Mode mode = drag.mode();
        boolean right = mode == DragState.Mode.DISTRIBUTE;
        boolean shiftHeld = testShift != null ? testShift : KeyBindings.shiftDown();
        java.util.function.BooleanSupplier physical = testHeld != null ? () -> testHeld : () -> physicallyDown(right);
        List<Integer> slots = drag.frame(screen, mouseX, mouseY, (x, y) -> slotIndexAt(screen, x, y), physical, shiftHeld);
        if (drag.mode() == DragState.Mode.NONE) {
            TweakSettings.debug("drag " + mode + " ended: " + drag.lastResetReason());
            return;
        }
        Menu m = new Menu(screen);
        for (int slot : slots) {
            ItemStack carried = screen.getMenu().getCarried();
            TweakSettings.debug("drag " + mode + " over slot " + slot);
            switch (mode) {
                case DISTRIBUTE -> {
                    if (carried.isEmpty()) {
                        drag.reset("cursor empty");
                        TweakSettings.debug("drag ended: cursor empty");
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

    /** Dev tour only: the menu slot indexes the tweaks may use on this screen. */
    public static List<Integer> usableSlotsForTest(AbstractContainerScreen<?> screen) {
        Menu m = new Menu(screen);
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < m.size(); i++) {
            if (!m.output(i)) {
                out.add(i);
            }
        }
        return out;
    }

    /** Dev tour only: whether the screen counts as having its own click handling. */
    public static boolean customClicksForTest(AbstractContainerScreen<?> screen) {
        return customClicks(screen);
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
