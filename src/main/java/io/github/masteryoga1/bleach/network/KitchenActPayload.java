package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: which dish to cook on the stove here, and how many times; or none, to hear how things are. {@link KitchenPagePayload} answers. */
public record KitchenActPayload(BlockPos stove, Optional<ResourceLocation> recipe, int times) implements CustomPacketPayload {
    public static final Type<KitchenActPayload> TYPE = new Type<>(BleachMod.id("kitchen_act"));
    public static final StreamCodec<ByteBuf, KitchenActPayload> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, KitchenActPayload::stove,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), KitchenActPayload::recipe, ByteBufCodecs.VAR_INT, KitchenActPayload::times, KitchenActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(KitchenActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Kitchen.act(player, payload.stove(), payload.recipe(), payload.times());
        }
    }
}
