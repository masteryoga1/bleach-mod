package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.food.Kitchen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what a player can cook on a stove, to open the page or for the one open. */
public record KitchenPagePayload(Kitchen.Board board, boolean open) implements CustomPacketPayload {
    public static final Type<KitchenPagePayload> TYPE = new Type<>(BleachMod.id("kitchen_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KitchenPagePayload> STREAM_CODEC = StreamCodec.composite(Kitchen.Board.STREAM_CODEC, KitchenPagePayload::board,
            ByteBufCodecs.BOOL, KitchenPagePayload::open, KitchenPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(KitchenPagePayload payload, IPayloadContext context) {
        ClientPayloads.kitchen(payload);
    }
}
