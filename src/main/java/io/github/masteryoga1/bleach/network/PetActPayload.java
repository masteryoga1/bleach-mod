package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetPage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: a press on the Little Friends page about one of them, or a mere look at it; {@link PetPagePayload} answers. */
public record PetActPayload(PetPage.Act act, PetKind kind, String name) implements CustomPacketPayload {
    public static final Type<PetActPayload> TYPE = new Type<>(BleachMod.id("pet_act"));
    public static final StreamCodec<ByteBuf, PetActPayload> STREAM_CODEC = StreamCodec.composite(PetPage.Act.STREAM_CODEC, PetActPayload::act,
            PetKind.STREAM_CODEC, PetActPayload::kind, ByteBufCodecs.stringUtf8(Pet.NAME_LENGTH), PetActPayload::name, PetActPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(PetActPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            PetPage.act(player, payload.act(), payload.kind(), payload.name());
        }
    }
}
