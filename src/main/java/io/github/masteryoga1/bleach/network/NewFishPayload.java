package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: this player has caught its first of this kind, which is shown large for a moment. */
public record NewFishPayload(SpiritFish fish) implements CustomPacketPayload {
    public static final Type<NewFishPayload> TYPE = new Type<>(BleachMod.id("new_fish"));
    public static final StreamCodec<ByteBuf, NewFishPayload> STREAM_CODEC = SpiritFish.STREAM_CODEC.map(NewFishPayload::new, NewFishPayload::fish);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(NewFishPayload payload, IPayloadContext context) {
        ClientPayloads.newFish(payload);
    }
}
