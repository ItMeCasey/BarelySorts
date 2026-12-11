package com.itmecasey.barelysorts.script;

import java.util.UUID;

/** Fired on the server before an item on a void list is deleted. Cancellable: a cancelled item is kept. */
public final class VoidEvent {
    public final String player;
    public final String uuid;
    /** {@code player} or {@code container}: whose list matched. */
    public final String group;
    /** The stack about to be deleted. */
    public final ItemView item;
    private boolean cancelled;

    VoidEvent(String player, UUID uuid, String group, ItemView item) {
        this.player = player;
        this.uuid = uuid.toString();
        this.group = group;
        this.item = item;
    }

    public void cancel() {
        cancelled = true;
    }

    public boolean isCancelled() {
        return cancelled;
    }
}
