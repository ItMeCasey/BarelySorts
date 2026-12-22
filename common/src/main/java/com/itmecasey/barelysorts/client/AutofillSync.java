package com.itmecasey.barelysorts.client;

import com.itmecasey.barelysorts.GroupSettings;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.Sorter;
import com.itmecasey.barelysorts.VoidIds;

/**
 * Tells the server the player's autofill settings: the swap-at-1-durability choice and the locked player slots. Sent
 * when either changes and again on every join, so the server always has the saved values. Rides on the sort request
 * with the autofill group name. The player's void list goes the same way, under the void group name.
 */
public final class AutofillSync {
    private AutofillSync() {
    }

    /** Sends the saved "player" group settings and void list to the server. Called on join. */
    public static void sendSaved() {
        send(ClientSettings.get(Sorter.GROUP_PLAYER));
        VoidLists.reload();
        sendPlayerVoid();
    }

    public static void send(GroupSettings playerSettings) {
        String locked = String.join(",", playerSettings.lockedSlots().stream().map(String::valueOf).toList());
        Platform.sendSort(0, Sorter.AUTOFILL, String.valueOf(playerSettings.replaceAtOne()), "", locked);
    }

    /** Sends the player's void list. The player list needs no open container, so the container id is 0. */
    public static void sendPlayerVoid() {
        Platform.sendSort(0, Sorter.VOID, Sorter.GROUP_PLAYER,
                VoidIds.join(VoidLists.active(Sorter.GROUP_PLAYER)), "");
    }
}
