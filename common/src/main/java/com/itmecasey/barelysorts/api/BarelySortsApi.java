package com.itmecasey.barelysorts.api;

import com.itmecasey.barelysorts.menus.MenuRules;

import java.util.ArrayList;
import java.util.List;

/**
 * Public API for other mods: say where Barely Sorts shows its sort and settings buttons. Everything is optional and
 * takes plain strings, so a mod can call it through reflection with no dependency on Barely Sorts at compile time.
 * A mod that needs no code at all can ship {@code barelysorts.menus.json} in its jar instead (see
 * {@code MenuRuleFiles}).
 *
 * <p>Call it during mod setup on both the client and the server (the client draws the buttons, the server decides
 * whether a sort is allowed). Rules are looked up when a menu opens, so the order mods load in does not matter.
 *
 * <p>{@code match} is a menu type id ({@code mymod:station}), a full class name, a simple class name, or a pattern
 * with a leading or trailing {@code *}. A class match covers every subclass. Groups are {@code "player"} (the player's
 * main inventory) and {@code "container"} (the menu's own storage slots).
 */
public final class BarelySortsApi {
    private static final String OWNER = "api";

    private BarelySortsApi() {
    }

    /** No sort or settings buttons on this menu at all. */
    public static void hide(String match) {
        MenuRules.add(MenuRules.Source.MOD, OWNER, match, List.of());
    }

    /** Buttons on every group, even where Barely Sorts would normally leave the menu alone. */
    public static void showAll(String match) {
        MenuRules.add(MenuRules.Source.MOD, OWNER, match, List.of(MenuRules.PLAYER, MenuRules.CONTAINER));
    }

    /** Buttons only on the named groups; a group left out gets none. */
    public static void showOnly(String match, String... groups) {
        MenuRules.add(MenuRules.Source.MOD, OWNER, match, groups == null ? List.of() : List.of(groups));
    }

    /**
     * The same as {@link #showOnly} with the groups in one comma separated string ({@code "player,container"};
     * an empty string hides everything). Easiest to call by reflection.
     */
    public static void menu(String match, String groups) {
        List<String> list = new ArrayList<>();
        for (String group : (groups == null ? "" : groups).split(",")) {
            if (!group.isBlank()) {
                list.add(group.strip());
            }
        }
        MenuRules.add(MenuRules.Source.MOD, OWNER, match, list);
    }
    /**
     * No mouse tweaks (drag to spread or gather, wheel moves, Ctrl clicks) on this screen. The match is a menu type id,
     * a class name of the screen or its menu, or a pattern with a leading or trailing {@code *}. Call it on the client.
     */
    public static void noMouseTweaks(String match) {
        com.itmecasey.barelysorts.tweaks.TweakOptOut.add(match);
    }

    /**
     * Tells the mouse tweaks what the slots of a class are. {@code slotClass} is a full or simple slot class name, or a
     * pattern with a leading or trailing {@code *}; {@code role} is NORMAL, OUTPUT, VIEW, GHOST or SKIP. On a menu with
     * its own click handling, only NORMAL slots and the player's inventory take part. Call it on the client. A slot
     * class can also implement {@link TweakSlot}.
     */
    public static void tweakRole(String slotClass, String role) {
        TweakRole parsed = TweakRole.parse(role);
        if (parsed != null) {
            com.itmecasey.barelysorts.tweaks.TweakRoles.add(slotClass, parsed);
        }
    }
}
