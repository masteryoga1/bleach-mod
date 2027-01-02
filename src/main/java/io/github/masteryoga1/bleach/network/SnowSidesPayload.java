package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.snow.SnowSide;
import io.github.masteryoga1.bleach.snow.SnowSides;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: who is on which side of the snowball fight, nobody if none is on, and whether it has begun. */
public record SnowSidesPayload(Map<UUID, SnowSide> sides, boolean begun) implements CustomPacketPayload {
    public static final Type<SnowSidesPayload> TYPE = new Type<>(BleachMod.id("snow_sides"));
    public static final StreamCodec<ByteBuf, SnowSidesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.BOOL.map(red -> red ? SnowSide.RED : SnowSide.BLUE, side -> side == SnowSide.RED)), SnowSidesPayload::sides,
            ByteBufCodecs.BOOL, SnowSidesPayload::begun, SnowSidesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SnowSidesPayload payload, IPayloadContext context) {
        SnowSides.tell(payload.sides, payload.begun);
    }
}
