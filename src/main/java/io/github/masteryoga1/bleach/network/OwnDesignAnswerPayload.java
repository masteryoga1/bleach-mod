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

/**
 * Server to client: why this player may not have what it made up, or nothing when it has; and whether it was one, or what it had at first.
 *
 * @param page which page asked, by its name
 */
public record OwnDesignAnswerPayload(String page, Optional<Component> no, boolean made) implements CustomPacketPayload {
    /** The pages that ask. */
    public static final String HOLLOW = "own_hollow", BOW = "own_bow", FULLBRING = "own_fullbring";
    public static final Type<OwnDesignAnswerPayload> TYPE = new Type<>(BleachMod.id("own_design_answer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnDesignAnswerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32), OwnDesignAnswerPayload::page, ComponentSerialization.OPTIONAL_STREAM_CODEC, OwnDesignAnswerPayload::no,
            ByteBufCodecs.BOOL, OwnDesignAnswerPayload::made, OwnDesignAnswerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(OwnDesignAnswerPayload payload, IPayloadContext context) {
        ClientPayloads.ownDesign(payload);
    }
}
