package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.soul.Pesquisa;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the souls this player just felt, by an Arrancar's Pesquisa or its own sense, by entity id and kind (at
 * most {@link Pesquisa#MAX_MARKS}, nearest first), and the ticks to outline them for. They take the place of the last.
 * {@link BleachNetwork#sendSensed} cuts a longer list short before sending.
 */
public record SensedPayload(List<Mark> marks, int ticks) implements CustomPacketPayload {
    public static final Type<SensedPayload> TYPE = new Type<>(BleachMod.id("sensed"));
    public static final StreamCodec<ByteBuf, SensedPayload> STREAM_CODEC = StreamCodec.composite(
            Mark.STREAM_CODEC.apply(ByteBufCodecs.list(Pesquisa.MAX_MARKS)), SensedPayload::marks,
            ByteBufCodecs.VAR_INT, SensedPayload::ticks,
            SensedPayload::new);

    /** One soul felt, and what it feels like, which the client may not know by itself. */
    public record Mark(int id, SoulKind kind) {
        static final StreamCodec<ByteBuf, Mark> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Mark::id, SoulKind.STREAM_CODEC, Mark::kind, Mark::new);
    }

    public SensedPayload {
        marks = List.copyOf(marks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SensedPayload payload, IPayloadContext context) {
        ClientPayloads.sensed(payload);
    }
}
