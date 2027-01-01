package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.client.ClientPayloads;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.github.masteryoga1.bleach.guide.FunThing;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the page of fun things as it stands for this player, in answer to {@link FunRequestPayload}. */
public record FunPagePayload(List<FunBook.Row> rows) implements CustomPacketPayload {
    public static final Type<FunPagePayload> TYPE = new Type<>(BleachMod.id("fun_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FunPagePayload> STREAM_CODEC = StreamCodec.composite(
            FunBook.Row.STREAM_CODEC.apply(ByteBufCodecs.list(FunThing.values().length)), FunPagePayload::rows, FunPagePayload::new);

    public FunPagePayload {
        rows = List.copyOf(rows);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FunPagePayload payload, IPayloadContext context) {
        ClientPayloads.fun(payload);
    }
}
