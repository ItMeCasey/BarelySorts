package com.itmecasey.barelysorts.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelysorts.config.CoreSettings;
import net.minecraft.client.Minecraft;

/** The client side that Barely Core provides on every loader: key mappings, the settings screen and the join sync. */
public final class ClientHooks {
    private static Object lastPlayer;

    private ClientHooks() {
    }

    /** Call once while the mod is built, on the client. */
    public static void install() {
        KeyBindings.register();
        BarelyCoreClient.configScreen(CoreSettings.MOD_ID);
        // There is no login event in Core: the saved autofill settings and void list go out when a new player appears.
        BarelyCoreClient.tick(ClientHooks::tick);
    }

    private static void tick(Minecraft minecraft) {
        Object player = minecraft.player;
        if (player != lastPlayer) {
            lastPlayer = player;
            if (player != null) {
                AutofillSync.sendSaved();
            }
        }
    }
}
