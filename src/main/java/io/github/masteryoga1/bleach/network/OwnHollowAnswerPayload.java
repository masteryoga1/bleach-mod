package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: why this player may not have the Hollow it made up, or nothing when it has; and whether it was one, or the look it had at first. */
public record OwnHollowAnswerPayload(Optional<Component> no, boolean made) implements CustomPacketPayload {
    public static final Type<OwnHollowAnswerPayload> TYPE = new Type<>(BleachMod.id("own_hollow_answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnHollowAnswerPayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.OPTIONAL_STREAM_CODEC, OwnHollowAnswerPayload::no, ByteBufCodecs.BOOL, OwnHollowAnswerPayload::made, OwnHollowAnswerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OwnHollowAnswerPayload payload, IPayloadContext context) {
        ClientPayloads.ownHollow(payload);
    }
}
