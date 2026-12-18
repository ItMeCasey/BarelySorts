package com.itmecasey.barelysorts;

import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** The server side, wired through Barely Core's events on every loader: voided items, autofill, and forgetting players who left. */
public final class ServerHooks {
    private static final int FORGET_EVERY_TICKS = 200;
    private static int ticks;

    private ServerHooks() {
    }

    public static void install() {
        BarelyCoreEvents.serverTick(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                // Listed items on the ground are deleted before the player picks them up.
                VoidList.captureNearby(player);
                Autofill.tick(player);
            }
            if (++ticks % FORGET_EVERY_TICKS == 0) {
                Set<UUID> online = new HashSet<>();
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    online.add(player.getUUID());
                }
                Autofill.retainOnly(online);
            }
        });
    }
}
