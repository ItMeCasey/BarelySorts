package com.itmecasey.barelysorts.client;

import com.itmecasey.barelycore.api.client.widget.GlyphButton;
import com.itmecasey.barelycore.api.gui.Glyph;
import net.minecraft.network.chat.Component;

/**
 * The three small buttons on every inventory group, made of Barely Core's glyph button and Core's glyphs: sort, the
 * group menu and the settings. Core draws them and shows the name when the pointer rests on one; clicks are decided
 * by {@link ScreenActions}, which knows where the group is.
 */
public final class ButtonWidget {
    /** Core's glyph button size less 2 px (Casey's choice); every position and hit test reads this one number. */
    public static final int SIZE = GlyphButton.SIZE - 2;

    private static GlyphButton sort;
    private static GlyphButton menu;
    private static GlyphButton settings;

    private ButtonWidget() {
    }

    private static GlyphButton sort() {
        if (sort == null) {
            sort = GlyphButton.plain(0, 0, SIZE, Glyph.SORT, () -> false, () -> {
            }, Component.literal("Sort"));
        }
        return sort;
    }

    private static GlyphButton menu() {
        if (menu == null) {
            menu = GlyphButton.plain(0, 0, SIZE, Glyph.MENU, () -> false, () -> {
            }, Component.literal("Menu"));
        }
        return menu;
    }

    private static GlyphButton settings() {
        if (settings == null) {
            settings = GlyphButton.plain(0, 0, SIZE, Glyph.SETTINGS, () -> false, () -> {
            }, Component.literal("Settings"));
        }
        return settings;
    }

    public static void drawSort(Draw g, int x, int y, double mouseX, double mouseY) {
        place(g, sort(), x, y, mouseX, mouseY);
    }

    public static void drawMenu(Draw g, int x, int y, double mouseX, double mouseY) {
        place(g, menu(), x, y, mouseX, mouseY);
    }

    public static void drawSettings(Draw g, int x, int y, double mouseX, double mouseY) {
        place(g, settings(), x, y, mouseX, mouseY);
    }

    private static void place(Draw g, GlyphButton button, int x, int y, double mouseX, double mouseY) {
        button.setX(x);
        button.setY(y);
        g.widget(button, (int) mouseX, (int) mouseY);
    }

    public static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE;
    }
}
