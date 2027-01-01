package io.github.masteryoga1.bleach.emote;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Something a player's body can do for show: a pose it holds, or a dance that goes on, until the player moves. A new one needs its words,
 * {@code emote.bleach.<name>}, and what the body does in the client's {@code EmoteMoves}. The order is that of the page, poses first.
 */
public enum Emote {
    READY(false), POWER_UP(false), COOL(false), POINT(false), VICTORY(false), ARCHER(false), MASK(false), KNEEL(false), THINK(false), FLOAT(false), NAP(false), HELLO(false),
    SHUFFLE(true), STOMP(true), CHICKEN(true), ROBOT(true), SPIN(true), LANTERNS(true), STARS(true), WIGGLE(true), OCEAN(true), DISCO(true), KICKS(true), GUITAR(true);

    /** How long a beat is, in ticks: every dance keeps the same time, so that all who dance are in step. */
    public static final int BEAT = 10;
    /** So many beats, and every dance is back where it began. */
    public static final int ROUND = 8;
    public static final StreamCodec<ByteBuf, Emote> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Emote::ordinal);

    private final boolean dance;

    Emote(boolean dance) {
        this.dance = dance;
    }

    /** All the dances, or all the poses. */
    public static List<Emote> all(boolean dances) {
        return Arrays.stream(values()).filter(each -> each.dance == dances).toList();
    }

    public static Optional<Emote> named(String key) {
        return Arrays.stream(values()).filter(each -> each.key().equals(key)).findFirst();
    }

    /** Whether it is a dance, or else a pose. */
    public boolean isDance() {
        return dance;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("emote.bleach." + key());
    }
}
