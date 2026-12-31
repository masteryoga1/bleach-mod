package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.closet.Outfits;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import io.netty.buffer.ByteBuf;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the page of the closet here, with the looks the player has kept, to open it or for the one open. What the player has on, its own game knows. */
public record ClosetPagePayload(BlockPos closet, Outfits outfits, boolean open) implements CustomPacketPayload {
    public static final Type<ClosetPagePayload> TYPE = new Type<>(BleachMod.id("closet_page"));
    public static final StreamCodec<ByteBuf, ClosetPagePayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, ClosetPagePayload::closet,
            Outfits.STREAM_CODEC, ClosetPagePayload::outfits, ByteBufCodecs.BOOL, ClosetPagePayload::open, ClosetPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ClosetPagePayload payload, IPayloadContext context) {
        ClientPayloads.closet(payload);
    }
}
