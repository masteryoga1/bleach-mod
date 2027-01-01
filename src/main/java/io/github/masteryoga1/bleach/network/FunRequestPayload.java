package io.github.masteryoga1.bleach.network;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.guide.FunBook;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the player looks at the page of fun things and asks how it stands now; {@link FunPagePayload} answers. */
public record FunRequestPayload() implements CustomPacketPayload {
    public static final FunRequestPayload INSTANCE = new FunRequestPayload();
    public static final Type<FunRequestPayload> TYPE = new Type<>(BleachMod.id("fun_request"));
    public static final StreamCodec<ByteBuf, FunRequestPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(FunRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            BleachNetwork.sendFun(player, FunBook.page(player));
        }
    }
}
