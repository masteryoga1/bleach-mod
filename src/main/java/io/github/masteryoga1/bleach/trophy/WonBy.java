package io.github.masteryoga1.bleach.trophy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Who won a trophy, and when, in seconds since 1970: what the advancement's own file keeps. */
public record WonBy(String name, long at) {
    public static final Codec<WonBy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(WonBy::name), Codec.LONG.fieldOf("at").forGetter(WonBy::at)).apply(instance, WonBy::new));
    public static final StreamCodec<ByteBuf, WonBy> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, WonBy::name, ByteBufCodecs.VAR_LONG, WonBy::at, WonBy::new);

    /** "Won by Nova, 31 Dec 2026", the day as it is written where this is asked. */
    public Component line() {
        return Component.translatable("tooltip.bleach.trophy.won_by", name,
                DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()).format(Instant.ofEpochSecond(at)));
    }
}
