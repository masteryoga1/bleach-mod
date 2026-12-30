package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.guide.GuideRow;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the rows of the guide's page as they stand for this player, in answer to {@link GuideRequestPayload}. */
public record GuidePayload(List<GuideRow> rows) implements CustomPacketPayload {
    public static final int MAX_ROWS = 128;
    public static final Type<GuidePayload> TYPE = new Type<>(BleachMod.id("guide"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuidePayload> STREAM_CODEC = StreamCodec.composite(
            GuideRow.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ROWS)), GuidePayload::rows,
            GuidePayload::new);

    public GuidePayload {
        rows = List.copyOf(rows);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(GuidePayload payload, IPayloadContext context) {
        ClientPayloads.guide(payload);
    }
}
