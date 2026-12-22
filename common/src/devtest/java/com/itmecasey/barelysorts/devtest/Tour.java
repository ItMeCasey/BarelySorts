package com.itmecasey.barelysorts.devtest;

import com.itmecasey.barelysorts.Compat;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.client.Group;
import com.itmecasey.barelysorts.client.KeyBindings;
import com.itmecasey.barelysorts.client.ScreenActions;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Development-only client tour, compiled in only with {@code -Ptour} and run only when the environment variable
 * {@code BARELYSORTS_TOUR} names the layer. It loads the world given with {@code --quickPlaySingleplayer}, then drives
 * the mod through the game's own mouse handler (so each loader's event hooks run), saves screenshots into
 * {@code run/screenshots} and quits. It never touches the real cursor or keyboard. Progress goes to the log as
 * {@code BS-TOUR} lines. Version-specific calls are found by reflection so one file serves every Minecraft version.
 */
public final class Tour {
    private static final String LAYER = System.getenv("BARELYSORTS_TOUR");
    /** The game's own value: 26.3 renumbered the mouse buttons. */
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static volatile boolean forceMark;
    private static volatile boolean forceShift;
    private static Minecraft mc;

    private Tour() {
    }

    public static void start() {
        Thread thread = new Thread(Tour::run, "barelysorts-tour");
        thread.setDaemon(true);
        thread.start();
    }

    private static void log(String text) {
        System.out.println("BS-TOUR " + text);
    }

    private static void run() {
        try {
            while ((mc = Minecraft.getInstance()) == null) {
                settle(200);
            }
            installKeyOverride();
            settle(2000);
            if ("release".equals(System.getenv("BS_TOUR_PART"))) {
                // A list from before lists were kept per world: the first world opened must take it over.
                java.nio.file.Files.writeString(Platform.configDir().resolve("barelysorts-void.json"),
                        "{\"player\":[\"minecraft:cobblestone\"]}");
            }
            openWorld("barelysorts_tour");
            log("in the world");
            Thread.sleep(1500);
            tour();
            log("DONE");
        } catch (Throwable t) {
            log("FAILED " + t);
            t.printStackTrace();
        } finally {
            if (mc != null) {
                mc.execute(() -> mc.stop());
            }
            try {
                settle(10000);
            } catch (InterruptedException ignored) {
                // Going down anyway.
            }
            Runtime.getRuntime().halt(0);
        }
    }

    /** Waits for the title screen, then creates the test world. */
    private static void openWorld(String name) throws Exception {
        while (mc.level != null || currentScreen() == null) {
            settle(500);
        }
        Thread.sleep(1500);
        log("creating a fresh flat world");
        onClient(() -> FreshWorld.create(name));
        while (!(mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && currentScreen() == null)) {
            Thread.sleep(200);
        }
    }

    // ---- The tour ----

    private static void tour() throws Exception {
        MinecraftServer server = mc.getSingleplayerServer();
        int[] pos = new int[3];
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            BlockPos b = p.blockPosition();
            pos[0] = b.getX() + 2;
            pos[1] = b.getY();
            pos[2] = b.getZ();
        });
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        if ("extras".equals(System.getenv("BS_TOUR_PART"))) {
            extras(server, pos);
            return;
        }
        if ("void".equals(System.getenv("BS_TOUR_PART"))) {
            voidTour(server, pos);
            return;
        }
        if ("settings".equals(System.getenv("BS_TOUR_PART"))) {
            settingsTour(server, pos);
            return;
        }
        if ("release".equals(System.getenv("BS_TOUR_PART"))) {
            releaseTour(server, pos);
            return;
        }
        if ("chestmod".equals(System.getenv("BS_TOUR_PART"))) {
            chestModTour(server, pos);
            return;
        }
        if ("tweaks".equals(System.getenv("BS_TOUR_PART"))) {
            tweaksTour(server, pos);
            return;
        }
        if ("rules".equals(System.getenv("BS_TOUR_PART"))) {
            rules(server, pos);
            return;
        }
        command("setblock " + at + " minecraft:chest");
        String[][] chest = {{"0", "cobblestone 10"}, {"1", "diamond 3"}, {"2", "cobblestone 20"}, {"3", "apple 5"},
                {"4", "iron_ingot 7"}, {"5", "oak_log 5"}, {"6", "iron_ingot 30"}, {"7", "stone 64"}, {"8", "coal 12"}};
        for (String[] s : chest) {
            command("item replace block " + at + " container." + s[0] + " with minecraft:" + s[1]);
        }
        String[][] pack = {{"9", "cobblestone 32"}, {"10", "bread 4"}, {"12", "iron_ingot 9"}, {"14", "diamond 2"},
                {"16", "oak_log 20"}, {"18", "apple 3"}, {"20", "coal 40"}, {"25", "stone 17"}, {"30", "diamond 1"}};
        for (String[] s : pack) {
            command("item replace entity @p container." + s[0] + " with minecraft:" + s[1]);
        }
        command("item replace entity @p container.0 with minecraft:cobblestone 1");
        settle(1500);

        // Player inventory: before, sort with the sort button, settings popup, lock selection.
        log("opening the inventory");
        onClient(() -> setScreen(new InventoryScreen(mc.player)));
        settle(2500);
        shot("inventory_before");
        dump(server, "inventory before");
        click(group("player"), true);
        settle(1500);
        shot("inventory_sorted");
        dump(server, "inventory after sort button");

        clickGui(group("player").menuButtonX() + 4, group("player").menuButtonY() + 4, LEFT);
        settle(800);
        shot("inventory_popup");
        Group player = group("player");
        int rowLeft = call("popupLeft", player) + 6;
        int rowTop = call("popupTop", player);
        int rowHeight = field("ROW_HEIGHT");
        clickGui(rowLeft, rowTop + 2 * rowHeight + rowHeight / 2, LEFT);
        settle(800);
        AbstractContainerScreen<?> screen = screen();
        var slots = group("player").slots();
        clickGui(group("player").left() + slots.get(0).x - slots.get(0).x + 8, group("player").top() + 8, LEFT);
        clickGui(group("player").left() + 8 + 18, group("player").top() + 8, LEFT);
        settle(800);
        shot("inventory_locking");
        clickGui(group("player").menuButtonX() + 4, group("player").menuButtonY() + 4, LEFT);
        settle(800);
        shot("inventory_locked");
        clickGui(group("player").menuButtonX() + 4, group("player").menuButtonY() + 4, LEFT);
        settle(500);
        // Slots 9 and 10 are locked: put odd items in them and sort; they must stay put while the rest sorts.
        command("item replace entity @p container.9 with minecraft:dirt 1");
        command("item replace entity @p container.10 with minecraft:dirt 2");
        command("item replace entity @p container.20 with minecraft:sand 5");
        settle(500);
        click(group("player"), true);
        settle(1500);
        dump(server, "inventory after sort with slots 9 and 10 locked (9=dirtx1 and 10=dirtx2 must be unchanged)");
        // Middle-click sort.
        clickGui(group("player").left() + 40, group("player").top() + 20, InputConstants.MOUSE_BUTTON_MIDDLE);
        settle(1200);
        shot("inventory_middle_click");
        onClient(() -> setScreen(null));
        settle(500);

        // Chest.
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            var be = ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2]));
            p.openMenu((MenuProvider) be);
        });
        settle(2500);
        shot("chest_before");
        click(group("container"), true);
        settle(1500);
        shot("chest_sorted");
        dumpChest(server, pos);

        clickGui(group("container").menuButtonX() + 4, group("container").menuButtonY() + 4, LEFT);
        settle(800);
        shot("chest_popup");
        clickGui(group("container").menuButtonX() + 4, group("container").menuButtonY() + 4, LEFT);
        settle(500);

        // Mass delete: hold X, click two chest slots, release X, read the dialog, confirm.
        forceMark = true;
        settle(700);
        var cslots = group("container").slots();
        clickGui(group("container").left() + 8, group("container").top() + 8, LEFT);
        clickGui(group("container").left() + 8 + 18, group("container").top() + 8, LEFT);
        settle(700);
        shot("chest_marked");
        forceMark = false;
        settle(900);
        shot("chest_delete_dialog");
        screen = screen();
        int left = call("confirmLeft", screen);
        int buttonY = call("confirmButtonY", screen);
        clickGui(left + 12 + 28, buttonY + 7, LEFT);
        settle(1500);
        shot("chest_after_delete");
        dumpChest(server, pos);
        onClient(() -> setScreen(null));
        settle(500);

        // Autofill. First with the only cobblestone in locked slots 9 and 10: slot 0 must stay empty.
        command("item replace entity @p container.9 with minecraft:cobblestone 32");
        command("item replace entity @p container.10 with minecraft:cobblestone 32");
        command("item replace entity @p container.0 with minecraft:cobblestone 1");
        settle(800);
        onServer(server, () -> server.getPlayerList().getPlayers().get(0).getInventory().setItem(0, ItemStack.EMPTY));
        settle(1200);
        dump(server, "autofill with cobblestone only in locked slots (slot 0 must stay empty)");
        // Then with cobblestone in an unlocked slot: slot 0 must refill.
        command("item replace entity @p container.0 with minecraft:cobblestone 1");
        command("item replace entity @p container.22 with minecraft:cobblestone 16");
        settle(800);
        onServer(server, () -> server.getPlayerList().getPlayers().get(0).getInventory().setItem(0, ItemStack.EMPTY));
        settle(1200);
        shot("autofill_hotbar");
        dump(server, "autofill with cobblestone in unlocked slot 22 (slot 0 must hold cobblestone)");
    }

    /**
     * Menu rules (the plugin mechanism). Run alone with BS_TOUR_PART=rules. A chest shows both groups by default; a rule
     * registered through the public API (by reflection, as a mod without a dependency would) hides or limits them, on
     * the client (buttons) and the server (whether a sort is allowed). Then every Barely Tinkered station is opened
     * (when that mod is installed): its own barelysorts.menus.json, if the jar has one, decides.
     */
    private static void rules(MinecraftServer server, int[] pos) throws Exception {
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        command("setblock " + at + " minecraft:chest");
        command("item replace block " + at + " container.0 with minecraft:diamond 3");
        settle(800);
        Class<?> api = Class.forName("com.itmecasey.barelysorts.api.BarelySortsApi");
        java.lang.reflect.Method menu = api.getMethod("menu", String.class, String.class);
        Class<?> rules = Class.forName("com.itmecasey.barelysorts.menus.MenuRules");
        java.lang.reflect.Method reset = rules.getMethod("reset");
        // Reset drops every rule that is not built in, including the ones read from jars; forgetting the files makes
        // the next menu read them again.
        java.lang.reflect.Method forget = Class.forName("com.itmecasey.barelysorts.menus.MenuRuleFiles").getMethod("forget");

        chestGroups(server, pos, "default, no rule");
        shot("rules_chest_default");
        menu.invoke(null, "minecraft:generic_9x3", "");
        chestGroups(server, pos, "rule hide-all on minecraft:generic_9x3");
        shot("rules_chest_hidden");
        menu.invoke(null, "minecraft:generic_9x3", "player");
        chestGroups(server, pos, "rule show only player");
        shot("rules_chest_player_only");
        menu.invoke(null, "ChestMenu", "container");
        chestGroups(server, pos, "class rule ChestMenu container only, same source and later wins over the type rule");
        reset.invoke(null);
        forget.invoke(null);
        chestGroups(server, pos, "after reset");

        int x = 3;
        for (String station : new String[] {"forging_anvil", "sewing_machine", "part_bench", "assembly_table"}) {
            BlockPos at2 = new BlockPos(pos[0] + x++, pos[1], pos[2]);
            command("setblock " + at2.getX() + " " + at2.getY() + " " + at2.getZ() + " barelytinkered:" + station);
            settle(500);
            boolean[] opened = new boolean[1];
            onServer(server, () -> {
                ServerPlayer p = server.getPlayerList().getPlayers().get(0);
                var level = (ServerLevel) p.level();
                var provider = level.getBlockState(at2).getMenuProvider(level, at2);
                if (provider != null) {
                    p.openMenu(provider);
                    opened[0] = true;
                }
            });
            if (!opened[0]) {
                log("RULES station " + station + ": no menu (mod not installed?)");
                continue;
            }
            settle(2000);
            boolean[] serverGroups = new boolean[2];
            onServer(server, () -> {
                var m = server.getPlayerList().getPlayers().get(0).containerMenu;
                serverGroups[0] = com.itmecasey.barelysorts.Sorter.isGroupSupported(m, "player");
                serverGroups[1] = com.itmecasey.barelysorts.Sorter.isGroupSupported(m, "container");
            });
            List<String> names = new ArrayList<>();
            Group.of(screen()).forEach(g -> names.add(g.name()));
            log("RULES station " + station + ": client groups " + names + ", server allows player/container "
                    + serverGroups[0] + "/" + serverGroups[1] + ", menu " + screen().getMenu().getClass().getName());
            shot("rules_station_" + station);
            onClient(() -> setScreen(null));
            settle(500);
        }
    }

    private static void chestGroups(MinecraftServer server, int[] pos, String label) throws Exception {
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            p.openMenu((MenuProvider) ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2])));
        });
        settle(1500);
        List<String> names = new ArrayList<>();
        Group.of(screen()).forEach(g -> names.add(g.name()));
        boolean[] serverGroups = new boolean[2];
        onServer(server, () -> {
            var m = server.getPlayerList().getPlayers().get(0).containerMenu;
            serverGroups[0] = com.itmecasey.barelysorts.Sorter.isGroupSupported(m, "player");
            serverGroups[1] = com.itmecasey.barelysorts.Sorter.isGroupSupported(m, "container");
        });
        log("RULES chest (" + label + "): client groups " + names + ", server allows player/container "
                + serverGroups[0] + "/" + serverGroups[1]);
        if (label.startsWith("default") || label.startsWith("rule hide")) {
            settle(300);
        }
    }

    /** Tooltip draw order and Shift-click on crafting results. Run alone with BS_TOUR_PART=extras. */
    private static void extras(MinecraftServer server, int[] pos) throws Exception {
        String[][] pack = {{"9", "cobblestone 32"}, {"10", "bread 4"}, {"12", "iron_ingot 9"}, {"14", "diamond 2"},
                {"16", "oak_log 20"}, {"18", "apple 3"}, {"20", "coal 40"}, {"25", "stone 17"}, {"30", "diamond 1"}};
        for (String[] s : pack) {
            command("item replace entity @p container." + s[0] + " with minecraft:" + s[1]);
        }
        for (int i = 9; i < 36; i++) {
            if (i != 9 && i != 10) {
                command("item replace entity @p container." + i + " with minecraft:dirt 5");
            }
        }
        settle(800);

        // 1. An item tooltip that overlaps the open settings popup must be drawn on top of it.
        onClient(() -> setScreen(new InventoryScreen(mc.player)));
        settle(2000);
        Group player = group("player");
        clickGui(player.menuButtonX() + 4, player.menuButtonY() + 4, LEFT);
        settle(800);
        player = group("player");
        int[] box = new int[4];
        Group popupGroup = player;
        // Text measuring touches the font textures, so it has to run on the render thread.
        onClient(() -> {
            box[0] = call("popupLeft", popupGroup);
            box[1] = call("popupTop", popupGroup);
            box[2] = call("popupWidth", popupGroup);
            box[3] = call("popupHeight", popupGroup);
        });
        int pl = box[0];
        int pt = box[1];
        int pw = box[2];
        int ph = box[3];
        net.minecraft.world.inventory.Slot target = null;
        double best = Double.MAX_VALUE;
        for (net.minecraft.world.inventory.Slot slot : screen().getMenu().slots) {
            if (!slot.hasItem()) {
                continue;
            }
            int sx = Platform.guiOrigin().left(screen()) + slot.x + 8;
            int sy = Platform.guiOrigin().top(screen()) + slot.y + 8;
            double d = Math.hypot(sx - (pl + pw / 2.0), sy - (pt + ph / 2.0));
            if (d < best) {
                best = d;
                target = slot;
            }
        }
        log("popup " + pl + "," + pt + " " + pw + "x" + ph + " tooltip slot " + (target == null ? "NONE" : target.index));
        if (target != null) {
            int mx = Platform.guiOrigin().left(screen()) + target.x + 8;
            int my = Platform.guiOrigin().top(screen()) + target.y + 8;
            onClient(() -> invokeMouse("onMove", Compat.windowHandle(),
                    mx * (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
                    my * (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()));
            settle(1200);
            try {
                var hf = AbstractContainerScreen.class.getDeclaredField("hoveredSlot");
                hf.setAccessible(true);
                var hs = (net.minecraft.world.inventory.Slot) hf.get(screen());
                log("hovered slot " + (hs == null ? "null" : hs.index) + " mouse " + mx + "," + my);
            } catch (ReflectiveOperationException e) {
                log("hovered slot unknown " + e);
            }
            shot("tooltip_over_popup");
        }
        onClient(() -> setScreen(null));
        settle(500);

        // 1b. A chest screen (no recipe book): the sort buttons must still be drawn.
        command("setblock " + pos[0] + " " + pos[1] + " " + pos[2] + " minecraft:chest");
        command("item replace block " + pos[0] + " " + pos[1] + " " + pos[2] + " container.13 with minecraft:apple 3");
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            p.openMenu((MenuProvider) ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2])));
        });
        settle(2000);
        shot("chest_buttons");
        // 1c. Hover a top-row slot left of the buttons in every group: its tooltip spans the sort and settings buttons,
        // and must be drawn on top of them.
        command("item replace block " + pos[0] + " " + pos[1] + " " + pos[2] + " container.5 with minecraft:diamond_pickaxe");
        command("item replace entity @p container.14 with minecraft:diamond_sword");
        settle(800);
        hoverGroupCorner("container", "chest_tooltip_over_buttons");
        hoverGroupCorner("player", "chest_tooltip_over_player_buttons");
        onClient(() -> setScreen(null));
        settle(500);

        // 2. Shift-click on the 2x2 result slot of the inventory.
        forceShift = true;
        craft(server, "inventory 2x2", () -> setScreen(new InventoryScreen(mc.player)), null);

        // 3. The same on a vanilla crafting table.
        String table = pos[0] + " " + pos[1] + " " + (pos[2] + 3);
        command("setblock " + table + " minecraft:crafting_table");
        craft(server, "crafting table 3x3", null, new BlockPos(pos[0], pos[1], pos[2] + 3));
        forceShift = false;
    }

    /** Moves the game's own mouse handler onto the top-right slot of a group and saves a frame of the tooltip. */
    private static void hoverGroupCorner(String name, String frame) throws Exception {
        Group g = group(name);
        net.minecraft.world.inventory.Slot best = null;
        for (net.minecraft.world.inventory.Slot slot : screen().getMenu().slots) {
            int sx = Platform.guiOrigin().left(screen()) + slot.x + 8;
            int sy = Platform.guiOrigin().top(screen()) + slot.y + 8;
            if (slot.hasItem() && sx > g.left() && sx < g.sortButtonX() - 8 && sy > g.top() && sy < g.top() + 22
                    && (best == null || slot.x > best.x)) {
                best = slot;
            }
        }
        log("corner slot for " + name + ": " + (best == null ? "NONE" : best.index));
        if (best == null) {
            return;
        }
        int mx = Platform.guiOrigin().left(screen()) + best.x + 8;
        int my = Platform.guiOrigin().top(screen()) + best.y + 8;
        onClient(() -> invokeMouse("onMove", Compat.windowHandle(),
                mx * (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth(),
                my * (double) mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight()));
        settle(1200);
        shot(frame);
    }

    private static void craft(MinecraftServer server, String label, Runnable openClient, BlockPos tablePos)
            throws Exception {
        command("clear @p");
        settle(300);
        int inputs = tablePos == null ? 4 : 9;
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            if (tablePos != null) {
                var level = (ServerLevel) p.level();
                p.openMenu(level.getBlockState(tablePos).getMenuProvider(level, tablePos));
            }
        });
        if (openClient != null) {
            onClient(openClient);
        }
        settle(2000);
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            var menu = p.containerMenu;
            for (int i = 1; i <= inputs; i++) {
                if (tablePos != null && i == 5) {
                    continue;
                }
                menu.getSlot(i).set(new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 16));
            }
            menu.slotsChanged(menu.getSlot(1).container);
            menu.broadcastChanges();
        });
        settle(1000);
        shot("craft_before_" + (tablePos == null ? "2x2" : "3x3"));
        net.minecraft.world.inventory.Slot result = screen().getMenu().getSlot(0);
        int cx = Platform.guiOrigin().left(screen()) + result.x + 8;
        int cy = Platform.guiOrigin().top(screen()) + result.y + 8;
        log("craft " + label + ": result slot shows " + result.getItem());
        // Press Shift and left-click the result through the mod's own handler. true means the mod ate the click.
        var window = mc.getWindow();
        double mx = cx * (double) window.getScreenWidth() / window.getGuiScaledWidth();
        double my = cy * (double) window.getScreenHeight() / window.getGuiScaledHeight();
        boolean[] ate = new boolean[1];
        onClient(() -> {
            invokeMouse("onMove", Compat.windowHandle(), mx, my);
            ate[0] = ScreenActions.mouseButton(screen(), cx, cy, LEFT);
        });
        log("craft " + label + ": mod handler consumed the shift-click = " + ate[0]);
        settle(500);
        if (!ate[0]) {
            // The mod passed the click on, so the game handles it: this is the quick move the game then sends.
            onClient(Tour::quickMoveResult);
        }
        settle(1200);
        dump(server, label + " after shift-click on the result");
        shot("craft_after_" + (tablePos == null ? "2x2" : "3x3"));
        onClient(() -> setScreen(null));
        settle(500);
    }

    /** The game's own container click (QUICK_MOVE on slot 0); the method and its enum are renamed in 26.x. */
    private static void quickMoveResult() {
        try {
            for (Method m : mc.gameMode.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 5 && p[0] == int.class && p[1] == int.class && p[2] == int.class && p[3].isEnum()
                        && (m.getName().equals("handleInventoryMouseClick") || m.getName().equals("handleContainerInput"))) {
                    for (Object c : p[3].getEnumConstants()) {
                        if (c.toString().equals("QUICK_MOVE")) {
                            m.invoke(mc.gameMode, screen().getMenu().containerId, 0, 0, c, mc.player);
                            return;
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("no container click method");
    }

    // ---- Buttons and the settings screen. Run alone with BS_TOUR_PART=settings ----

    private static void settingsTour(MinecraftServer server, int[] pos) throws Exception {
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        command("setblock " + at + " minecraft:chest");
        command("item replace block " + at + " container.0 with minecraft:cobblestone 10");
        command("item replace entity @p container.9 with minecraft:cobblestone 20");
        settle(800);
        openChest(server, pos);
        shot("settings_buttons");
        Group chest = group("container");
        check("the container group has the sort and menu buttons side by side",
                chest.sortButtonX() < chest.menuButtonX());

        // The sort button is a Barely Core glyph button: one click sorts the chest.
        click(chest, true);
        settle(500);
        check("sort button still sorts", chestCount(server, pos, "cobblestone") == 10);

        // The menu button opens the group popup, a second click closes it.
        click(chest, false);
        settle(300);
        shot("settings_popup");
        click(chest, false);
        settle(300);

        // The Settings row in the menu popup opens Barely Core's settings screen.
        openPopupRow("container", -1);
        settle(1200);
        Object current = currentScreen();
        String name = current == null ? "null" : current.getClass().getName();
        log("screen after settings click: " + name);
        check("settings menu option opens a Barely Core screen", name.startsWith("com.itmecasey.barelycore."));
        shot("settings_screen");
        var entries = com.itmecasey.barelycore.api.config.BarelyCoreConfigs.entries("barelysorts");
        java.util.Set<String> sections = new java.util.TreeSet<>();
        entries.forEach(e -> sections.add(String.join(".", e.path())));
        log("settings sections: " + sections + " values=" + entries.size());
        check("every setting is listed (sorting, autofill, tweaks, display)", entries.size() >= 19
                && sections.containsAll(java.util.List.of("sorting", "autofill", "tweaks", "display")));

        // Changing a value through the screen's own entries is live: the tweak reads it at once.
        for (var e : entries) {
            if (e.name().equals("wheelTweak")) {
                e.set(false);
            }
        }
        settle(300);
        check("a changed setting is live", !com.itmecasey.barelysorts.tweaks.TweakSettings.get().wheelTweak());
        for (var e : entries) {
            if (e.name().equals("wheelTweak")) {
                e.set(true);
            }
        }
        settle(1500);
        check("and back", com.itmecasey.barelysorts.tweaks.TweakSettings.get().wheelTweak());
        onClient(() -> setScreen(null));
        log("SETTINGS DONE failures=" + failures);
    }

    // ---- Mouse tweaks. Run alone with BS_TOUR_PART=tweaks. Calls the handlers directly; never the real mouse or keys ----

    private static int[] slotGui(int menuIndex) {
        net.minecraft.world.inventory.Slot s = screen().getMenu().slots.get(menuIndex);
        return new int[] {Platform.guiOrigin().left(screen()) + s.x + 8, Platform.guiOrigin().top(screen()) + s.y + 8};
    }

    private static int menuCount(int menuIndex) {
        return screen().getMenu().slots.get(menuIndex).getItem().getCount();
    }

    private static boolean press(int menuIndex, int button, boolean ctrl, boolean shift) throws Exception {
        int[] g = slotGui(menuIndex);
        boolean[] used = new boolean[1];
        onClient(() -> used[0] = com.itmecasey.barelysorts.client.MouseTweaks.onPress(screen(), g[0], g[1], button, ctrl, shift));
        return used[0];
    }

    private static void release(int button) throws Exception {
        onClient(() -> {
            com.itmecasey.barelysorts.client.MouseTweaks.trackRelease(button);
            com.itmecasey.barelysorts.client.MouseTweaks.onRelease(button);
        });
    }

    private static void frameAt(int menuIndex) throws Exception {
        int[] g = slotGui(menuIndex);
        onClient(() -> com.itmecasey.barelysorts.client.MouseTweaks.frameForTest(screen(), g[0], g[1]));
    }

    private static void tweaksTour(MinecraftServer server, int[] pos) throws Exception {
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        int right = InputConstants.MOUSE_BUTTON_RIGHT;
        command("setblock " + at + " minecraft:chest");
        command("item replace block " + at + " container.0 with minecraft:cobblestone 60");
        command("item replace block " + at + " container.1 with minecraft:cobblestone 62");
        command("item replace block " + at + " container.2 with minecraft:diamond 1");
        command("item replace entity @p container.9 with minecraft:cobblestone 10");
        command("item replace entity @p container.10 with minecraft:iron_ingot 4");
        command("item replace entity @p container.11 with minecraft:diamond 3");
        command("item replace entity @p container.12 with minecraft:diamond 5");
        command("item replace entity @p container.13 with minecraft:dirt 20");
        command("item replace entity @p container.14 with minecraft:dirt 20");
        command("item replace entity @p container.15 with minecraft:dirt 20");
        command("item replace entity @p container.16 with minecraft:dirt 20");
        settle(800);
        openChest(server, pos);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(null, null);
        // Menu indexes: chest 0..26, player main 27..53 (inventory index 9 is menu 27).
        check("tweaks are available", com.itmecasey.barelysorts.client.MouseTweaks.available());

        // Ctrl+click: moves one item at a time into the other inventory (existing stack first, then an empty slot).
        check("ctrl+click used", press(27, InputConstants.MOUSE_BUTTON_LEFT, true, false));
        release(InputConstants.MOUSE_BUTTON_LEFT);
        settle(600);
        check("ctrl+click moves one item", menuCount(0) == 61 && menuCount(1) == 62 && menuCount(27) == 9);
        check("ctrl+click leaves the cursor empty", screen().getMenu().getCarried().isEmpty());
        check("ctrl+click server agrees", chestCount(server, pos, "cobblestone") == 123 && total(server, "cobblestone") == 9);
        press(28, InputConstants.MOUSE_BUTTON_LEFT, true, false);
        release(InputConstants.MOUSE_BUTTON_LEFT);
        settle(400);
        check("ctrl+click moves one without a match", menuCount(28) == 3 && chestCount(server, pos, "iron_ingot") == 1);

        // Ctrl+Shift+click: every diamond stack goes to the chest.
        press(29, InputConstants.MOUSE_BUTTON_LEFT, true, true);
        release(InputConstants.MOUSE_BUTTON_LEFT);
        for (int i = 0; i < 6; i++) {
            frameAt(29);
            settle(100);
        }
        settle(600);
        check("ctrl+shift+click moves every diamond", total(server, "diamond") == 0 && chestCount(server, pos, "diamond") == 9);
        check("ctrl+shift+click leaves other items", total(server, "iron_ingot") == 3);

        // Wheel: scroll down over the player's dirt moves one into the chest; scroll up over it brings one back.
        boolean[] used = new boolean[1];
        int[] g = slotGui(31);
        onClient(() -> used[0] = com.itmecasey.barelysorts.client.MouseTweaks.onScroll(screen(), g[0], g[1], -1));
        settle(500);
        check("wheel down moves one item out", used[0] && menuCount(31) == 19 && chestCount(server, pos, "dirt") == 1);
        onClient(() -> used[0] = com.itmecasey.barelysorts.client.MouseTweaks.onScroll(screen(), g[0], g[1], 1));
        settle(500);
        check("wheel up brings one back", used[0] && menuCount(31) == 20 && chestCount(server, pos, "dirt") == 0);
        check("wheel leaves the cursor empty", screen().getMenu().getCarried().isEmpty());

        // Right-drag: pick up the dirt stack of slot 32 (a real container click), then drag over empty chest slots.
        clickGuiSlot(32);
        settle(500);
        check("dirt on the cursor", !screen().getMenu().getCarried().isEmpty());
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(true, false);
        check("right press used", press(10, right, false, false));
        frameAt(11);
        frameAt(12);
        frameAt(13);
        release(right);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(null, null);
        settle(500);
        check("right-drag puts one item in each slot crossed",
                menuCount(10) == 1 && menuCount(11) == 1 && menuCount(12) == 1 && menuCount(13) == 1);
        log("DEBUG cursor after right-drag=" + screen().getMenu().getCarried().getCount() + " slots=" + menuCount(10) + "," + menuCount(11) + "," + menuCount(12) + "," + menuCount(13) + "," + menuCount(14));
        check("right-drag keeps the rest on the cursor", screen().getMenu().getCarried().getCount() == 16);

        // Left-drag gather: with dirt in hand, press on a dirt stack and drag over the other one.
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(true, false);
        check("left press on same item used", press(33, InputConstants.MOUSE_BUTTON_LEFT, false, false));
        frameAt(34);
        release(InputConstants.MOUSE_BUTTON_LEFT);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(null, null);
        settle(500);
        log("DEBUG cursor after gather=" + screen().getMenu().getCarried().getCount() + " s33=" + menuCount(33) + " s34=" + menuCount(34));
        check("left-drag gathers the same item", screen().getMenu().getCarried().getCount() == 16 + 20 + 20
                && menuCount(33) == 0 && menuCount(34) == 0);

        // Shift+left-drag quick-moves every slot crossed (put the cursor stack down first).
        clickGuiSlot(35);
        settle(400);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(true, true);
        check("shift press used", press(28, InputConstants.MOUSE_BUTTON_LEFT, false, true));
        frameAt(30);
        release(InputConstants.MOUSE_BUTTON_LEFT);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(null, null);
        settle(500);
        check("shift-drag quick-moved the iron", total(server, "iron_ingot") == 0 && chestCount(server, pos, "iron_ingot") == 4);

        // Turns itself off when the Mouse Tweaks mod is loaded.
        com.itmecasey.barelysorts.client.MouseTweaks.detectOtherMod(true);
        check("off when Mouse Tweaks is loaded", !com.itmecasey.barelysorts.client.MouseTweaks.available()
                && !press(27, InputConstants.MOUSE_BUTTON_LEFT, true, false));
        com.itmecasey.barelysorts.client.MouseTweaks.detectOtherMod(false);
        check("back on afterwards", com.itmecasey.barelysorts.client.MouseTweaks.available());
        // A menu with its own click handling (declares a clicked method of its own): only the player's inventory takes part.
        command("item replace entity @p container.9 with minecraft:cobblestone 10");
        settle(500);
        net.minecraft.world.inventory.ChestMenu custom = new CustomClickMenu(mc.player.getInventory());
        onClient(() -> setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(custom,
                mc.player.getInventory(), net.minecraft.network.chat.Component.literal("custom"))));
        settle(800);
        var cs = screen();
        check("menu with its own clicks is detected", com.itmecasey.barelysorts.client.MouseTweaks.customClicksForTest(cs));
        java.util.List<Integer> usable = com.itmecasey.barelysorts.client.MouseTweaks.usableSlotsForTest(cs);
        boolean onlyInventory = true;
        for (int i = 0; i < 27; i++) {
            onlyInventory &= !usable.contains(i);
        }
        check("custom slots are skipped, inventory slots are not", onlyInventory && usable.contains(27) && usable.contains(62));
        int[] cg = slotGui(27);
        boolean[] wheel = new boolean[1];
        onClient(() -> wheel[0] = com.itmecasey.barelysorts.client.MouseTweaks.onScroll(screen(), cg[0], cg[1], -1));
        check("wheel is off on a menu with its own clicks", !wheel[0]);
        check("ctrl+click on it moves nothing", !press(27, InputConstants.MOUSE_BUTTON_LEFT, true, false) || menuCount(27) == 10);
        release(InputConstants.MOUSE_BUTTON_LEFT);
        com.itmecasey.barelysorts.api.BarelySortsApi.tweakRole("net.minecraft.world.inventory.Slot", "NORMAL");
        check("a NORMAL role from a mod opts slots in", com.itmecasey.barelysorts.client.MouseTweaks.usableSlotsForTest(cs).contains(0));
        onClient(() -> wheel[0] = com.itmecasey.barelysorts.client.MouseTweaks.onScroll(screen(), cg[0], cg[1], -1));
        check("wheel works once the slots opt in", wheel[0]);
        com.itmecasey.barelysorts.tweaks.TweakRoles.clear();
        onClient(() -> setScreen(null));

        log("TWEAKS DONE failures=" + failures);
    }

    // ---- Tool protection, refills, output slots and per-world void lists. Run alone with BS_TOUR_PART=release ----

    private static ItemStack pickaxe(int damage) {
        ItemStack stack = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        stack.setDamageValue(damage);
        return stack;
    }

    private static ServerPlayer serverPlayer(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static net.minecraft.world.phys.BlockHitResult topOf(BlockPos bp) {
        return new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(bp),
                net.minecraft.core.Direction.UP, bp, false);
    }

    private static void releaseTour(MinecraftServer server, int[] pos) throws Exception {
        BlockPos bp = new BlockPos(pos[0], pos[1], pos[2]);
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        int worn = pickaxe(0).getMaxDamage() - 1;
        boolean[] ok = new boolean[4];

        // The shared list from an older version moved into this world.
        java.nio.file.Path save = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                .resolve("barelysorts-void.json");
        java.nio.file.Path shared = Platform.configDir().resolve("barelysorts-void.json");
        check("old shared list moved into the first world", listed("player", "cobblestone")
                && java.nio.file.Files.exists(save) && !java.nio.file.Files.exists(shared));
        onClient(() -> com.itmecasey.barelysorts.client.VoidLists.clear("player"));
        onClient(com.itmecasey.barelysorts.client.AutofillSync::sendPlayerVoid);

        // Tool protection: once with the setting on, then off to show that the same action does work.
        command("summon minecraft:cow " + (pos[0] + 1) + " " + pos[1] + " " + pos[2] + " {NoAI:1b}");
        for (boolean on : new boolean[] {true, false}) {
            String label = on ? "protected: " : "setting off: ";
            command("setblock " + at + " minecraft:stone");
            onServer(server, () -> {
                ServerPlayer p = serverPlayer(server);
                com.itmecasey.barelysorts.Autofill.setSettings(p, on, java.util.Set.of());
                p.getInventory().clearContent();
                p.getInventory().setItem(0, pickaxe(worn));
            });
            settle(500);
            onServer(server, () -> {
                ServerPlayer p = serverPlayer(server);
                p.gameMode.destroyBlock(bp);
                ok[0] = ((ServerLevel) p.level()).getBlockState(bp).isAir();
                ok[1] = p.getInventory().getItem(0).isEmpty();
            });
            check(label + "worn pickaxe " + (on ? "breaks nothing and survives" : "breaks the block and itself"),
                    on ? !ok[0] && !ok[1] : ok[0] && ok[1]);

            onServer(server, () -> serverPlayer(server).getInventory().setItem(0, pickaxe(worn)));
            settle(800);
            float[] health = new float[2];
            var box = new net.minecraft.world.phys.AABB(bp).inflate(6);
            var target = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).get(0);
            onServer(server, () -> health[0] = serverPlayer(server).level()
                    .getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).get(0).getHealth());
            onClient(() -> mc.gameMode.attack(mc.player, target));
            settle(500);
            onServer(server, () -> health[1] = serverPlayer(server).level()
                    .getEntitiesOfClass(net.minecraft.world.entity.Mob.class, box).get(0).getHealth());
            check(label + "worn pickaxe " + (on ? "does not hit" : "hits"), on == (health[0] == health[1]));

            command("setblock " + at + " minecraft:air");
            BlockPos ground = bp.below();
            onServer(server, () -> {
                ServerPlayer p = serverPlayer(server);
                ItemStack hoe = new ItemStack(net.minecraft.world.item.Items.IRON_HOE);
                hoe.setDamageValue(hoe.getMaxDamage() - 1);
                p.getInventory().setItem(0, hoe);
                p.gameMode.useItemOn(p, (ServerLevel) p.level(), hoe, net.minecraft.world.InteractionHand.MAIN_HAND, topOf(ground));
                ok[0] = p.level().getBlockState(ground).is(net.minecraft.world.level.block.Blocks.FARMLAND);
            });
            check(label + "worn hoe " + (on ? "does not till" : "tills"), ok[0] != on);
            if (on) {
                command("setblock " + at + " minecraft:chest");
                onServer(server, () -> {
                    ServerPlayer p = serverPlayer(server);
                    p.gameMode.useItemOn(p, (ServerLevel) p.level(), p.getMainHandItem(),
                            net.minecraft.world.InteractionHand.MAIN_HAND, topOf(bp));
                    ok[1] = p.containerMenu != p.inventoryMenu;
                    p.closeContainer();
                });
                check("protected: worn hoe still opens a chest", ok[1]);
                settle(500);
            }
        }

        // Two worn tools stay where they are; a good one is swapped in.
        ItemStack held = pickaxe(worn);
        onServer(server, () -> {
            ServerPlayer p = serverPlayer(server);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, held);
            p.getInventory().setItem(20, pickaxe(worn));
            com.itmecasey.barelysorts.Autofill.setSettings(p, true, java.util.Set.of());
        });
        boolean stays = true;
        for (int i = 0; i < 7; i++) {
            settle(50);
            onServer(server, () -> ok[0] = serverPlayer(server).getInventory().getItem(0) == held);
            stays &= ok[0];
        }
        check("two worn tools do not trade places", stays);
        onServer(server, () -> serverPlayer(server).getInventory().setItem(21, pickaxe(0)));
        settle(500);
        onServer(server, () -> ok[0] = serverPlayer(server).getInventory().getItem(0).getDamageValue() == 0);
        check("a good spare is swapped in", ok[0]);

        // The tool breaks and something is picked up in the same tick.
        command("setblock " + at + " minecraft:stone");
        onServer(server, () -> {
            ServerPlayer p = serverPlayer(server);
            com.itmecasey.barelysorts.Autofill.setSettings(p, false, java.util.Set.of());
            p.getInventory().clearContent();
            p.getInventory().setItem(0, pickaxe(worn));
            p.getInventory().setItem(20, pickaxe(100));
        });
        settle(500);
        onServer(server, () -> {
            ServerPlayer p = serverPlayer(server);
            p.gameMode.destroyBlock(bp);
            ok[0] = p.getInventory().getItem(0).isEmpty();
            var dirt = new net.minecraft.world.entity.item.ItemEntity((ServerLevel) p.level(), p.getX(), p.getY(), p.getZ(),
                    new ItemStack(net.minecraft.world.item.Items.DIRT, 4));
            dirt.setNoPickUpDelay();
            dirt.playerTouch(p);
            ItemStack now = p.getInventory().getItem(0);
            ok[1] = now.is(net.minecraft.world.item.Items.IRON_PICKAXE) && now.getDamageValue() == 100;
        });
        check("the pickaxe broke", ok[0]);
        check("the spare takes the slot before the picked up item", ok[1] && total(server, "dirt") == 4);

        // Buttons and output slots.
        String[][] blocks = {{"furnace", "no"}, {"blast_furnace", "no"}, {"smoker", "no"}, {"crafting_table", "no"},
                {"smithing_table", "no"}, {"anvil", "no"}, {"stonecutter", "no"}, {"grindstone", "no"}, {"loom", "no"},
                {"cartography_table", "no"}, {"crafter", "any"}, {"hopper", "yes"}, {"dispenser", "yes"}, {"chest", "yes"}};
        for (String[] block : blocks) {
            command("setblock " + at + " minecraft:air");
            command("setblock " + at + " minecraft:" + block[0]);
            onServer(server, () -> {
                ServerPlayer p = serverPlayer(server);
                var provider = p.level().getBlockState(bp).getMenuProvider(p.level(), bp);
                ok[0] = provider != null;
                if (ok[0]) {
                    p.openMenu(provider);
                }
            });
            if (!ok[0]) {
                log("no menu for " + block[0]);
                continue;
            }
            settle(800);
            boolean container = false;
            boolean covers = false;
            for (Group g : Group.of(screen())) {
                container |= g.name().equals("container");
                for (var slot : screen().getMenu().slots) {
                    int x = Platform.guiOrigin().left(screen()) + slot.x;
                    int y = Platform.guiOrigin().top(screen()) + slot.y;
                    int size = com.itmecasey.barelysorts.client.ButtonWidget.SIZE;
                    covers |= com.itmecasey.barelysorts.Sorter.isResultSlot(slot) && x < g.sortButtonX() + size
                            && x + 16 > g.menuButtonX() && y < g.menuButtonY() + size && y + 16 > g.menuButtonY();
                }
            }
            check(block[0] + ": container buttons " + container + ", output slot free " + !covers,
                    !covers && (block[1].equals("any") || container == block[1].equals("yes")));
            if (block[0].equals("furnace") || block[0].equals("crafting_table") || block[0].equals("hopper")) {
                shot("release_" + block[0]);
            }
            onClient(() -> mc.player.closeContainer());
            settle(300);
        }

        // Per-world void lists and the on/off switch.
        onClient(() -> {
            com.itmecasey.barelysorts.client.VoidLists.add("player", "minecraft:dirt");
            com.itmecasey.barelysorts.client.VoidLists.setEnabled(false);
            com.itmecasey.barelysorts.client.AutofillSync.sendPlayerVoid();
        });
        settle(500);
        command("item replace entity @p container.15 with minecraft:dirt 8");
        settle(500);
        check("voiding off keeps a listed item", total(server, "dirt") >= 8);
        onClient(() -> {
            com.itmecasey.barelysorts.client.VoidLists.setEnabled(true);
            com.itmecasey.barelysorts.client.AutofillSync.sendPlayerVoid();
        });
        settle(500);
        check("voiding on deletes it", total(server, "dirt") == 0);
        check("the list is saved in the world", java.nio.file.Files.readString(save).contains("minecraft:dirt")
                && !java.nio.file.Files.exists(shared));

        Method leave = null;
        for (Method m : Minecraft.class.getMethods()) {
            if (m.getName().equals("disconnectFromWorld") && m.getParameterCount() == 1) {
                leave = m;
            }
        }
        if (leave == null) {
            log("second world skipped on this version");
        } else {
            Method go = leave;
            mc.execute(() -> {
                try {
                    go.invoke(mc, net.minecraft.network.chat.Component.literal("next world"));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            while (mc.level != null || mc.getSingleplayerServer() != null) {
                Thread.sleep(100);
            }
            java.util.UUID id = java.util.Objects.requireNonNull(mc.getUser().getProfileId());
            check("the server forgot the list on leaving", com.itmecasey.barelysorts.VoidList.ids(id, "player").length == 0);
            openWorld("barelysorts_tour_two");
            MinecraftServer second = mc.getSingleplayerServer();
            command("item replace entity @p container.15 with minecraft:dirt 8");
            settle(2000);
            check("a second world has its own empty list", !listed("player", "dirt") && total(second, "dirt") == 8);
        }
        log("RELEASE CHECKS failures=" + failures);
    }

    /** Shift+drag in another mod's chest (pack issue #86). Needs Thorough Chests in the run folder's mods. */
    private static void chestModTour(MinecraftServer server, int[] pos) throws Exception {
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        int left = InputConstants.MOUSE_BUTTON_LEFT;
        command("setblock " + at + " thoroughchests:iron_chest");
        command("item replace entity @p container.9 with minecraft:cobblestone 10");
        command("item replace entity @p container.10 with minecraft:iron_ingot 4");
        command("item replace entity @p container.11 with minecraft:diamond 3");
        settle(800);
        BlockPos bp = new BlockPos(pos[0], pos[1], pos[2]);
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            p.gameMode.useItemOn(p, (ServerLevel) p.level(), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(bp),
                            net.minecraft.core.Direction.UP, bp, false));
        });
        settle(2000);
        var menu = screen().getMenu();
        int inv = menu.slots.size() - 36;
        log("screen " + screen().getClass().getName() + ", menu slots " + menu.slots.size()
                + ", custom clicks " + com.itmecasey.barelysorts.client.MouseTweaks.customClicksForTest(screen())
                + ", usable " + com.itmecasey.barelysorts.client.MouseTweaks.usableSlotsForTest(screen()).size());
        shot("chestmod_open");
        check("chest mod screen is open", screen().getClass().getName().contains("thoroughchests"));

        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(true, true);
        check("shift press on the inventory used", press(inv, left, false, true));
        frameAt(inv + 1);
        frameAt(inv + 2);
        release(left);
        settle(800);
        check("shift-drag moved all three into the chest", total(server, "cobblestone") == 0
                && total(server, "iron_ingot") == 0 && total(server, "diamond") == 0);
        check("shift press on the chest used", press(0, left, false, true));
        frameAt(1);
        frameAt(2);
        release(left);
        settle(800);
        check("shift-drag moved all three back", total(server, "cobblestone") == 10
                && total(server, "iron_ingot") == 4 && total(server, "diamond") == 3);
        com.itmecasey.barelysorts.client.MouseTweaks.setTestInput(null, null);
        log("CHESTMOD CHECKS failures=" + failures);
        onClient(() -> setScreen(null));
    }

    /** A chest-shaped menu that declares a clicked method of its own, standing in for a terminal or station menu. */
    private static final class CustomClickMenu extends net.minecraft.world.inventory.ChestMenu {
        CustomClickMenu(net.minecraft.world.entity.player.Inventory inventory) {
            super(net.minecraft.world.inventory.MenuType.GENERIC_9x3, 99, inventory,
                    new net.minecraft.world.SimpleContainer(27), 3);
        }

        /** Different from the game's own signature on purpose: only its shape is looked at. */
        public void clicked(int slot, int button, Object input, net.minecraft.world.entity.player.Player player) {
        }
    }

    private static void clickGuiSlot(int menuIndex) throws Exception {
        int[] g = slotGui(menuIndex);
        clickGui(g[0], g[1], LEFT);
    }

    // ---- Void list. Run alone with BS_TOUR_PART=void ----

    private static int failures;

    private static void check(String what, boolean ok) {
        failures += ok ? 0 : 1;
        log("CHECK " + (ok ? "PASS " : "FAIL ") + what);
    }

    private static void voidTour(MinecraftServer server, int[] pos) throws Exception {
        String at = pos[0] + " " + pos[1] + " " + pos[2];
        command("item replace entity @p container.9 with minecraft:cobblestone 7");
        command("item replace entity @p container.11 with minecraft:cobblestone 12");
        command("item replace entity @p container.12 with minecraft:diamond 3");
        command("item replace entity @p container.13 with minecraft:apple 5");
        settle(800);
        onClient(() -> setScreen(new InventoryScreen(mc.player)));
        settle(2500);

        // Lock slot 9, which holds cobblestone: voiding must leave it alone.
        openPopupRow("player", 2);
        clickSlot(9);
        clickMenuButton("player");
        settle(500);

        openVoidPanel("player");
        shot("void_panel_empty");
        clickSlot(11);
        settle(800);
        check("clicking a slot lists its item", listed("player", "cobblestone"));
        check("listed stack removed from the inventory", count(server, 11) == 0);
        check("locked slot keeps its stack", count(server, 9) == 7);
        shot("void_panel_one");

        // Carrying a stack onto the panel adds it and must not throw it away.
        closePanel();
        clickSlot(13);
        settle(500);
        check("apple stack on the cursor", !screen().getMenu().getCarried().isEmpty());
        openVoidPanel("player");
        int[] area = panel();
        clickGui(area[0] + area[2] - 20, area[1] + area[3] - 34, LEFT);
        settle(800);
        check("clicking the panel with a carried item lists it", listed("player", "apple"));
        check("carried item stays on the cursor", !screen().getMenu().getCarried().isEmpty());
        check("nothing was thrown out of the inventory", itemsOnGround(server) == 0);
        closePanel();
        clickSlot(13);
        settle(500);

        // Search: type a name, click the first result.
        openVoidPanel("player");
        area = panel();
        clickGui(area[0] + 40, area[1] + 23, LEFT);
        for (int key : new int[] {InputConstants.KEY_E, InputConstants.KEY_M, InputConstants.KEY_E,
                InputConstants.KEY_R}) {
            pressKey(key);
        }
        settle(600);
        check("typing e does not close the inventory", currentScreen() instanceof AbstractContainerScreen<?>);
        shot("void_search");
        area = panel();
        clickGui(area[0] + 16, area[1] + field("VOID_GRID_TOP") + 8, LEFT);
        settle(600);
        check("clicking a search result lists it",
                com.itmecasey.barelysorts.client.VoidLists.get("player").stream().anyMatch(i -> i.contains("emer")));
        for (int i = 0; i < 4; i++) {
            pressKey(InputConstants.KEY_BACKSPACE);
        }
        pressKey(InputConstants.KEY_1);
        pressKey(InputConstants.KEY_3);
        check("digits can be typed", "13".equals(flag("voidSearch")));
        pressKey(InputConstants.KEY_BACKSPACE);
        pressKey(InputConstants.KEY_BACKSPACE);
        pressKey(InputConstants.KEY_ESCAPE);
        settle(500);
        shot("void_panel_three");

        if (System.getenv("BS_TOUR_VIEWER") != null) {
            viewerDrag(System.getenv("BS_TOUR_VIEWER"));
        }
        closePanel();
        onClient(() -> setScreen(null));
        settle(500);

        // On the ground: listed items never arrive, others do.
        command("clear @p minecraft:dirt");
        drop(server, "cobblestone", 5);
        drop(server, "dirt", 4);
        settle(2500);
        dump(server, "after dropping cobblestone (listed) and dirt");
        check("listed ground item is not picked up", total(server, "cobblestone") == 7);
        check("unlisted ground item is picked up", total(server, "dirt") == 4);
        check("listed ground item is deleted", itemsOnGround(server) == 0);

        // A chest's list works while it is open, and not while it is closed.
        command("setblock " + at + " minecraft:chest");
        command("item replace block " + at + " container.0 with minecraft:diamond 3");
        command("item replace block " + at + " container.1 with minecraft:coal 2");
        openChest(server, pos);
        openVoidPanel("container");
        clickChestSlot(0);
        settle(800);
        check("chest list takes the clicked item", chestCount(server, pos, "diamond") == 0);
        check("chest keeps unlisted items", chestCount(server, pos, "coal") == 2);
        command("item replace block " + at + " container.4 with minecraft:diamond 9");
        settle(800);
        check("item put into the open chest is deleted", chestCount(server, pos, "diamond") == 0);
        check("chest list does not touch the player inventory", total(server, "diamond") == 3);
        shot("void_chest");
        closePanel();
        onClient(() -> setScreen(null));
        onServer(server, () -> server.getPlayerList().getPlayers().get(0).closeContainer());
        settle(800);
        command("item replace block " + at + " container.5 with minecraft:diamond 6");
        settle(800);
        check("closed chest keeps the item", chestCount(server, pos, "diamond") == 6);
        log("VOID CHECKS failures=" + failures);
    }

    /** Drags items from the viewer's list (right of the inventory) onto the panel until one lands on the list. */
    private static void viewerDrag(String viewer) throws Exception {
        openVoidPanel("player");
        settle(1500);
        shot("void_viewer_" + viewer);
        int before = com.itmecasey.barelysorts.client.VoidLists.get("player").size();
        int[] area = panel();
        if ("bei".equals(viewer)) {
            // BEI follows the real mouse button while dragging, so ask it for this screen's drop targets directly.
            Class<?> hooks = Class.forName("com.itmecasey.bei.compat.JeiHooks");
            onClient(() -> {
                try {
                    var stack = new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT);
                    List<?> targets = (List<?>) hooks.getMethod("ghostTargets", Object.class, ItemStack.class)
                            .invoke(null, screen(), stack);
                    log("BEI drop targets: " + targets.size());
                    for (Object target : targets) {
                        Method accept = target.getClass().getMethod("accept");
                        accept.setAccessible(true);
                        @SuppressWarnings("unchecked")
                        Consumer<ItemStack> consumer = (Consumer<ItemStack>) accept.invoke(target);
                        consumer.accept(stack);
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } else {
            int width = mc.getWindow().getGuiScaledWidth();
            int toX = area[0] + area[2] / 2;
            int toY = area[1] + 40;
            search:
            for (int y = 30; y < 140; y += 18) {
                for (int x = width - 14; x > width - 90; x -= 18) {
                    drag(x, y, toX, toY);
                    if (com.itmecasey.barelysorts.client.VoidLists.get("player").size() > before) {
                        break search;
                    }
                    if (!(currentScreen() instanceof AbstractContainerScreen<?>)) {
                        pressKey(InputConstants.KEY_ESCAPE);
                        settle(500);
                    }
                }
            }
        }
        settle(600);
        List<String> after = com.itmecasey.barelysorts.client.VoidLists.get("player");
        check("an item from " + viewer + " lands on the void list " + after, after.size() > before);
        shot("void_viewer_" + viewer + "_dropped");
    }

    private static Object flag(String name) {
        try {
            var f = ScreenActions.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void drag(int fromX, int fromY, int toX, int toY) throws Exception {
        var window = mc.getWindow();
        double sx = window.getScreenWidth() / (double) window.getGuiScaledWidth();
        double sy = window.getScreenHeight() / (double) window.getGuiScaledHeight();
        long handle = Compat.windowHandle();
        onClient(() -> invokeMouse("onMove", handle, fromX * sx, fromY * sy));
        settle(80);
        onClient(() -> invokeMouse("onPress", handle, LEFT, 1));
        for (int i = 1; i <= 6; i++) {
            int step = i;
            settle(60);
            onClient(() -> invokeMouse("onMove", handle, (fromX + (toX - fromX) * step / 6.0) * sx,
                    (fromY + (toY - fromY) * step / 6.0) * sy));
        }
        settle(150);
        onClient(() -> invokeMouse("onPress", handle, LEFT, 0));
        settle(200);
    }

    private static void pressKey(int key) throws Exception {
        long handle = Compat.windowHandle();
        onClient(() -> invokeKey(handle, key, 1));
        settle(60);
        onClient(() -> invokeKey(handle, key, 0));
        settle(60);
    }

    private static void invokeKey(long handle, int key, int action) {
        try {
            Object handler = mc.keyboardHandler;
            for (Method m : handler.getClass().getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!m.getName().equals("keyPress") || p.length < 3 || p[0] != long.class) {
                    continue;
                }
                m.setAccessible(true);
                if (p.length == 5) {
                    m.invoke(handler, handle, key, 0, action, 0);
                } else {
                    Constructor<?> c = p[2].getDeclaredConstructors()[0];
                    Object[] args = new Object[c.getParameterCount()];
                    args[0] = key;
                    for (int i = 1; i < args.length; i++) {
                        args[i] = 0;
                    }
                    m.invoke(handler, handle, action, c.newInstance(args));
                }
                return;
            }
            throw new IllegalStateException("no key method");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void clickMenuButton(String name) throws Exception {
        clickGui(group(name).menuButtonX() + 4, group(name).menuButtonY() + 4, LEFT);
        settle(500);
    }

    /** Opens a group's settings popup and clicks a row; a negative row counts from the end. */
    private static void openPopupRow(String name, int row) throws Exception {
        clickMenuButton(name);
        Group group = group(name);
        int[] box = new int[3];
        onClient(() -> {
            box[0] = call("popupLeft", group);
            box[1] = call("popupTop", group);
            box[2] = call("rowCount", group);
        });
        int height = field("ROW_HEIGHT");
        int index = row < 0 ? box[2] + row : row;
        clickGui(box[0] + 6, box[1] + 2 + index * height + height / 2, LEFT);
        settle(600);
    }

    private static void openVoidPanel(String name) throws Exception {
        if (ScreenActions.voidTargetScreen() == null) {
            openPopupRow(name, -2);
        }
        check("void panel open for " + name, ScreenActions.voidTargetArea() != null);
    }

    private static int[] panel() throws Exception {
        int[][] box = new int[1][];
        onClient(() -> box[0] = ScreenActions.voidTargetArea());
        return box[0];
    }

    private static void closePanel() throws Exception {
        if (ScreenActions.voidTargetScreen() != null) {
            pressKey(InputConstants.KEY_ESCAPE);
            settle(400);
        }
    }

    private static void clickSlot(int inventoryIndex) throws Exception {
        for (net.minecraft.world.inventory.Slot slot : screen().getMenu().slots) {
            if (slot.container == mc.player.getInventory() && slot.getContainerSlot() == inventoryIndex) {
                clickGui(Platform.guiOrigin().left(screen()) + slot.x + 8,
                        Platform.guiOrigin().top(screen()) + slot.y + 8, LEFT);
                return;
            }
        }
        throw new IllegalStateException("no slot for inventory index " + inventoryIndex);
    }

    private static void clickChestSlot(int index) throws Exception {
        net.minecraft.world.inventory.Slot slot = screen().getMenu().slots.get(index);
        clickGui(Platform.guiOrigin().left(screen()) + slot.x + 8, Platform.guiOrigin().top(screen()) + slot.y + 8, LEFT);
    }

    private static void openChest(MinecraftServer server, int[] pos) throws Exception {
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            p.openMenu((MenuProvider) ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2])));
        });
        settle(2000);
    }

    private static boolean listed(String key, String item) {
        return com.itmecasey.barelysorts.client.VoidLists.contains(key, "minecraft:" + item);
    }

    private static int count(MinecraftServer server, int slot) throws Exception {
        int[] out = new int[1];
        onServer(server, () -> out[0] = server.getPlayerList().getPlayers().get(0).getInventory().getItem(slot).getCount());
        return out[0];
    }

    private static int total(MinecraftServer server, String item) throws Exception {
        int[] out = new int[1];
        onServer(server, () -> {
            var inventory = server.getPlayerList().getPlayers().get(0).getInventory();
            for (int i = 0; i < 36; i++) {
                ItemStack s = inventory.getItem(i);
                if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals(item)) {
                    out[0] += s.getCount();
                }
            }
        });
        return out[0];
    }

    private static int chestCount(MinecraftServer server, int[] pos, String item) throws Exception {
        int[] out = new int[1];
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            var c = (net.minecraft.world.Container) ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2]));
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack s = c.getItem(i);
                if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals(item)) {
                    out[0] += s.getCount();
                }
            }
        });
        return out[0];
    }

    private static void drop(MinecraftServer server, String item, int count) throws Exception {
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            for (var entry : new net.minecraft.world.item.Item[] {net.minecraft.world.item.Items.COBBLESTONE,
                    net.minecraft.world.item.Items.DIRT}) {
                if (BuiltInRegistries.ITEM.getKey(entry).getPath().equals(item)) {
                    var entity = new net.minecraft.world.entity.item.ItemEntity((ServerLevel) p.level(), p.getX(),
                            p.getY(), p.getZ(), new ItemStack(entry, count));
                    entity.setNoPickUpDelay();
                    p.level().addFreshEntity(entity);
                }
            }
        });
    }

    private static int itemsOnGround(MinecraftServer server) throws Exception {
        int[] out = new int[1];
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            out[0] = p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    p.getBoundingBox().inflate(16)).size();
        });
        return out[0];
    }

    // ---- Helpers ----

    /** The open screen: a field on the client in older versions, behind the gui object in newer ones. */
    private static Object currentScreen() {
        try {
            try {
                return Minecraft.class.getField("screen").get(mc);
            } catch (NoSuchFieldException e) {
                Object gui = Minecraft.class.getField("gui").get(mc);
                return gui == null ? null : gui.getClass().getMethod("screen").invoke(gui);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setScreen(net.minecraft.client.gui.screens.Screen screen) {
        try {
            try {
                Minecraft.class.getMethod("setScreen", net.minecraft.client.gui.screens.Screen.class).invoke(mc, screen);
            } catch (NoSuchMethodException e) {
                Object gui = Minecraft.class.getField("gui").get(mc);
                gui.getClass().getMethod("setScreen", net.minecraft.client.gui.screens.Screen.class).invoke(gui, screen);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static AbstractContainerScreen<?> screen() {
        if (currentScreen() instanceof AbstractContainerScreen<?> s) {
            return s;
        }
        throw new IllegalStateException("no container screen: " + currentScreen());
    }

    private static Group group(String name) {
        for (Group g : Group.of(screen())) {
            if (g.name().equals(name) || g.settingsKey().equals(name)) {
                return g;
            }
        }
        List<String> names = new ArrayList<>();
        Group.of(screen()).forEach(g -> names.add(g.name() + "/" + g.settingsKey()));
        throw new IllegalStateException("no group " + name + " among " + names);
    }

    private static void click(Group g, boolean sortButton) throws Exception {
        int x = sortButton ? g.sortButtonX() + 4 : g.menuButtonX() + 4;
        int y = sortButton ? g.sortButtonY() + 4 : g.menuButtonY() + 4;
        clickGui(x, y, LEFT);
    }

    /** A press and release at a position in GUI coordinates, through the game's own mouse handler. */
    /**
     * Waits for the game to catch up: a few server ticks and the client's own queue, enough for a click to reach the
     * server and come back. Never longer than the time asked for (a paused game has no ticks).
     */
    private static void settle(long ms) throws InterruptedException {
        MinecraftServer server = mc.level == null ? null : mc.getSingleplayerServer();
        if (server == null) {
            Thread.sleep(ms);
            return;
        }
        // The long waits are for things the game does on its own timer (pickups), so they keep 40 ticks and run the
        // server fast meanwhile. Short waits stay at normal speed: the client never ticks faster than 20 a second.
        boolean fast = ms >= 2000;
        if (fast) {
            tickRate(server, 100);
        }
        int end = server.getTickCount() + (int) Math.min(fast ? 40 : 10, Math.max(1, ms / 50));
        long deadline = System.currentTimeMillis() + ms;
        while (server.getTickCount() < end && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        if (fast) {
            tickRate(server, 20);
        }
        onClient(() -> {
        });
    }

    /** Quietly, so nothing shows in the screenshots. Versions without /tick (before 1.20.3) stay at normal speed. */
    private static void tickRate(MinecraftServer server, int rate) throws InterruptedException {
        onServer(server, () -> server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), "tick rate " + rate));
    }

    private static void clickGui(int guiX, int guiY, int button) throws Exception {
        var window = mc.getWindow();
        double rawX = guiX * (double) window.getScreenWidth() / window.getGuiScaledWidth();
        double rawY = guiY * (double) window.getScreenHeight() / window.getGuiScaledHeight();
        long handle = Compat.windowHandle();
        onClient(() -> {
            invokeMouse("onMove", handle, rawX, rawY);
            invokeMouse("onPress", handle, button, 1);
        });
        settle(120);
        onClient(() -> invokeMouse("onPress", handle, button, 0));
        settle(250);
    }

    private static void invokeMouse(String kind, long handle, Object a, Object b) {
        try {
            Object handler = mc.mouseHandler;
            for (Method m : handler.getClass().getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (kind.equals("onMove") && (m.getName().equals("onMove") || m.getName().equals("onCursorPos"))
                        && p.length >= 3 && p[0] == long.class && p[1] == double.class) {
                    m.setAccessible(true);
                    Object[] args = new Object[p.length];
                    args[0] = handle;
                    args[1] = a;
                    args[2] = b;
                    for (int i = 3; i < p.length; i++) {
                        args[i] = 0.0;
                    }
                    m.invoke(handler, args);
                    return;
                }
                if (kind.equals("onPress") && (m.getName().equals("onPress") || m.getName().equals("onButton"))
                        && p.length >= 3 && p[0] == long.class) {
                    m.setAccessible(true);
                    int button = (Integer) a;
                    int action = (Integer) b;
                    Object[] args = new Object[p.length];
                    args[0] = handle;
                    for (int i = 1; i < p.length; i++) {
                        if (p[i] == int.class) {
                            args[i] = i == 1 && p.length == 4 ? button : i == 2 && p.length == 4 ? action : action;
                        } else {
                            Constructor<?> c = p[i].getDeclaredConstructors()[0];
                            Object[] cargs = new Object[c.getParameterCount()];
                            cargs[0] = button;
                            for (int k = 1; k < cargs.length; k++) {
                                cargs[k] = 0;
                            }
                            args[i] = c.newInstance(cargs);
                        }
                    }
                    if (p.length == 3) {
                        // (window, buttonInfo, action)
                        args[2] = action;
                    }
                    m.invoke(handler, args);
                    return;
                }
            }
            throw new IllegalStateException("no mouse method for " + kind);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void shot(String name) throws Exception {
        log("shot " + name);
        CompletableFuture<Void> done = new CompletableFuture<>();
        String file = "barelysorts_" + LAYER + "_" + name + ".png";
        onClient(() -> {
            try {
                Object target = renderTarget();
                for (Method m : Class.forName("net.minecraft.client.Screenshot").getMethods()) {
                    if (!m.getName().equals("grab") || !Modifier.isStatic(m.getModifiers())) {
                        continue;
                    }
                    Class<?>[] p = m.getParameterTypes();
                    Consumer<Object> after = msg -> done.complete(null);
                    if (p.length == 4) {
                        m.invoke(null, mc.gameDirectory, file, target, after);
                    } else if (p.length == 5) {
                        m.invoke(null, mc.gameDirectory, file, target, 1, after);
                    } else {
                        continue;
                    }
                    return;
                }
                throw new IllegalStateException("no Screenshot.grab");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        done.get(15, TimeUnit.SECONDS);
        log("saved " + file);
    }

    private static Object renderTarget() throws ReflectiveOperationException {
        try {
            return Minecraft.class.getMethod("getMainRenderTarget").invoke(mc);
        } catch (NoSuchMethodException e) {
            Object renderer = Minecraft.class.getField("gameRenderer").get(mc);
            return renderer.getClass().getMethod("mainRenderTarget").invoke(renderer);
        }
    }

    private static void command(String text) throws Exception {
        MinecraftServer server = mc.getSingleplayerServer();
        onServer(server, () -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), text));
        settle(60);
    }

    private static void dump(MinecraftServer server, String label) throws Exception {
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            StringBuilder sb = new StringBuilder("inventory ").append(label).append(':');
            for (int i = 0; i < 36; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!s.isEmpty()) {
                    sb.append(' ').append(i).append('=').append(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())
                            .append('x').append(s.getCount());
                }
            }
            log(sb.toString());
        });
    }

    private static void dumpChest(MinecraftServer server, int[] pos) throws Exception {
        onServer(server, () -> {
            ServerPlayer p = server.getPlayerList().getPlayers().get(0);
            var c = (net.minecraft.world.Container) ((ServerLevel) p.level()).getBlockEntity(new BlockPos(pos[0], pos[1], pos[2]));
            StringBuilder sb = new StringBuilder("chest:");
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack s = c.getItem(i);
                if (!s.isEmpty()) {
                    sb.append(' ').append(i).append('=').append(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath())
                            .append('x').append(s.getCount());
                }
            }
            log(sb.toString());
        });
    }

    private static void onClient(Runnable r) throws InterruptedException {
        CompletableFuture<Void> done = new CompletableFuture<>();
        mc.execute(() -> {
            try {
                r.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        try {
            done.get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static void onServer(MinecraftServer server, Runnable r) throws InterruptedException {
        CompletableFuture<Void> done = new CompletableFuture<>();
        server.execute(() -> {
            try {
                r.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        try {
            done.get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T callRaw(String name, Object... args) {
        try {
            for (Method m : ScreenActions.class.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return (T) m.invoke(null, args);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("no ScreenActions." + name);
    }

    private static int call(String name, Object... args) {
        return callRaw(name, args);
    }

    private static int field(String name) {
        try {
            var f = ScreenActions.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Wraps the version layer so the mark key reads as held while {@code forceMark} is set. */
    private static void installKeyOverride() throws Exception {
        var f = Compat.class.getDeclaredField("api");
        f.setAccessible(true);
        while (f.get(null) == null) {
            settle(200);
        }
        Compat.Api real = (Compat.Api) f.get(null);
        Compat.Api wrapper = (Compat.Api) Proxy.newProxyInstance(Compat.Api.class.getClassLoader(),
                new Class<?>[]{Compat.Api.class}, (proxy, method, args) -> {
                    if (method.getName().equals("keyDown") && forceShift
                            && ((Integer) args[0] == InputConstants.KEY_LSHIFT)) {
                        return true;
                    }
                    if (method.getName().equals("keyDown") && forceMark
                            && (Integer) args[0] == Platform.keyCode(KeyBindings.MARK)) {
                        return true;
                    }
                    return method.invoke(real, args);
                });
        Compat.init(wrapper);
    }
}
