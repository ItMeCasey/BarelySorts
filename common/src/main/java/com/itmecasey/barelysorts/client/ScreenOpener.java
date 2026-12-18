package com.itmecasey.barelysorts.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Method;

/** Opens a screen on every version: {@code Minecraft.setScreen} before 26.3, {@code gui.setScreen} from it. */
final class ScreenOpener {
    private ScreenOpener() {
    }

    static void open(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        try {
            Method direct = findSetScreen(Minecraft.class);
            if (direct != null) {
                direct.invoke(minecraft, screen);
                return;
            }
            Object gui = Minecraft.class.getField("gui").get(minecraft);
            findSetScreen(gui.getClass()).invoke(gui, screen);
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("cannot open a screen", e);
        }
    }

    private static Method findSetScreen(Class<?> type) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals("setScreen") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Screen.class) {
                return m;
            }
        }
        return null;
    }
}
