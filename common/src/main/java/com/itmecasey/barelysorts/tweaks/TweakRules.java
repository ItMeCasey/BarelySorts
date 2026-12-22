package com.itmecasey.barelysorts.tweaks;

import com.itmecasey.barelysorts.api.TweakRole;

import java.lang.reflect.Method;

/** Which slots the tweaks may use on a menu, with no Minecraft types. */
public final class TweakRules {
    private TweakRules() {
    }

    /**
     * Whether a menu (or its screen) has its own click handling: some class between {@code cls} and {@code stopAt},
     * not part of the game itself, declares a method with the shape of {@code clicked(int, int, <type>, Player)}.
     * The names of game classes change between versions, so the method is recognized by its parameters.
     */
    public static boolean declaresClickOverride(Class<?> cls, Class<?> stopAt, Class<?> playerType) {
        for (Class<?> c = cls; c != null && c != stopAt && c != Object.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("net.minecraft.")) {
                continue;
            }
            for (Method m : c.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                // A lambda or bridge the compiler added can have the same shape and is no click handling.
                if (!m.isSynthetic() && p.length == 4 && p[0] == int.class && p[1] == int.class && p[3] == playerType
                        && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether a slot takes part. {@code explicit} is the role a mod gave it (null for none). OUTPUT, VIEW, GHOST and
     * SKIP never take part. On a menu with its own click handling a slot with no role takes part only when it is the
     * player's inventory; a mod's NORMAL role lets any slot in.
     */
    public static boolean usable(boolean customClicks, boolean playerInventory, TweakRole explicit) {
        if (explicit != null) {
            return explicit == TweakRole.NORMAL;
        }
        return !customClicks || playerInventory;
    }
}
