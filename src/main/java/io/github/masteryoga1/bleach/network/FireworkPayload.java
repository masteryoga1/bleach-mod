package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.festival.Firework;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.joml.Vector3f;

/** Server to client: a rocket goes up from here and bursts there after so many ticks, into this, so big; the number makes it the same for all who see it. */
public record FireworkPayload(Vector3f from, Vector3f to, Firework kind, int ticks, float size, int chance) implements CustomPacketPayload {
    public static final Type<FireworkPayload> TYPE = new Type<>(BleachMod.id("firework"));
    public static final StreamCodec<ByteBuf, FireworkPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, FireworkPayload::from, ByteBufCodecs.VECTOR3F, FireworkPayload::to,
            Firework.STREAM_CODEC, FireworkPayload::kind, ByteBufCodecs.VAR_INT, FireworkPayload::ticks,
            ByteBufCodecs.FLOAT, FireworkPayload::size, ByteBufCodecs.INT, FireworkPayload::chance, FireworkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FireworkPayload payload, IPayloadContext context) {
        ClientPayloads.firework(payload);
    }
}
