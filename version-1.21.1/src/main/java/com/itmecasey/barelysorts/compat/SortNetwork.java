package com.itmecasey.barelysorts.compat;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelysorts.BarelySorts;
import com.itmecasey.barelysorts.Platform;
import com.itmecasey.barelysorts.Sorter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The one packet Barely Sorts sends, through Barely Core: the client asks the server to sort, delete, quick-move or save a setting. */
public final class SortNetwork {
    private SortNetwork() {
    }

    public record SortPayload(int containerId, String group, String method, String key, String lockedIds)
            implements CustomPacketPayload {
        public static final Type<SortPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BarelySorts.MODID, "sort"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SortPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SortPayload::containerId,
                ByteBufCodecs.STRING_UTF8, SortPayload::group,
                ByteBufCodecs.STRING_UTF8, SortPayload::method,
                ByteBufCodecs.STRING_UTF8, SortPayload::key,
                ByteBufCodecs.STRING_UTF8, SortPayload::lockedIds,
                SortPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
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
