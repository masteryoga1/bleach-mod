package io.github.masteryoga1.bleach.hide;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

import java.util.Locale;
import java.util.function.IntFunction;

/** What one who begins a game of hide-and-seek would like to be in it: one who hides, the one who seeks, or what the lot says. */
public enum HideWish {
    HIDE, SEEK, LOTS;

    private static final IntFunction<HideWish> BY_ID = ByIdMap.continuous(HideWish::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, HideWish> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, HideWish::ordinal);

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
