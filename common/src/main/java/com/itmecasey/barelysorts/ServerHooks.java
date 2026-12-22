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
        ToolGuard.install();
        BarelyCoreEvents.itemPickup((player, item) -> {
            // A tool that just broke is replaced first, or the item picked up would take its slot.
            Autofill.tick(player);
            // A listed item is deleted here, so it never enters the inventory.
            return VoidList.capture(player, item);
        });
        // Void lists belong to a world: nothing from the last one may act before the client has sent this world's.
        BarelyCoreEvents.playerJoin(player -> Autofill.forget(player.getUUID()));
        BarelyCoreEvents.playerLeave(player -> Autofill.forget(player.getUUID()));
        BarelyCoreEvents.serverTick(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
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
