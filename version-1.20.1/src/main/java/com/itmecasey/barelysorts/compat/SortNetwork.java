package com.itmecasey.barelysorts.compat;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.Sorter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** The one packet Barely Sorts sends, through Barely Core: the client asks the server to sort, delete, quick-move or save a setting. */
public final class SortNetwork {
    private SortNetwork() {
    }

    public record SortPayload(int containerId, String group, String method, String key, String lockedIds)
            implements BarelyCorePayload {
        public static final PayloadType<SortPayload> TYPE = new PayloadType<>(ResourceLocation.tryBuild(BarelySorts.MODID, "sort"));

        public static final PayloadCodec<SortPayload> CODEC = new PayloadCodec<>() {
            @Override
            public void encode(FriendlyByteBuf buffer, SortPayload p) {
                buffer.writeVarInt(p.containerId());
                buffer.writeUtf(p.group());
                buffer.writeUtf(p.method());
                buffer.writeUtf(p.key());
                buffer.writeUtf(p.lockedIds());
            }

            @Override
            public SortPayload decode(FriendlyByteBuf buffer) {
                return new SortPayload(buffer.readVarInt(), buffer.readUtf(), buffer.readUtf(), buffer.readUtf(),
                        buffer.readUtf());
            }
        };

        @Override
        public PayloadType<? extends BarelyCorePayload> type() {
            return TYPE;
        }
    }

    /** Registers the packet (both sides) and gives the shared code its sender. Call once while the mod is built. */
    public static void install() {
        BarelyCorePayloads.playToServer(SortPayload.TYPE, SortPayload.CODEC, (payload, player) ->
                Sorter.sortGroup(player, payload.containerId(), payload.group(), payload.method(), payload.key(),
                        payload.lockedIds()));
        Platform.setSortSender((containerId, group, method, key, lockedIds) ->
                BarelyCorePayloads.sendToServer(new SortPayload(containerId, group, method, key, lockedIds)));
    }
}
