package io.github.masteryoga1.bleach.zanpakuto;

import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * What a soul that sits in Jinzen may do about a sword of its own making, and how things stand with it.
 *
 * @param design the one it has made, or else what a new one begins as
 * @param made   whether it has made one
 * @param awake  whether that is the sword it goes by now
 * @param other  the name of the sword that sleeps meanwhile, if that one is its own too or has a name
 * @param rests  ticks until it may change what its sword does, or go from one to the other
 * @param told   why what it just asked for was not done
 */
public record SwordOffer(SwordDesign design, boolean made, boolean awake, Optional<Component> other, int rests,
                         Optional<Component> told) {
    public static final StreamCodec<RegistryFriendlyByteBuf, SwordOffer> STREAM_CODEC = StreamCodec.composite(
            SwordDesign.STREAM_CODEC, SwordOffer::design,
            ByteBufCodecs.BOOL, SwordOffer::made,
            ByteBufCodecs.BOOL, SwordOffer::awake,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, SwordOffer::other,
            ByteBufCodecs.VAR_INT, SwordOffer::rests,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, SwordOffer::told,
            SwordOffer::new);

    /** What the soul asks for. */
    public enum Act {
        /** To have the world inside its blade stay open as long as it draws. */
        DRAW,
        /** That its own sword be as it has drawn it, and wake. */
        MAKE,
        /** That its own sword sleep, and the other wake. */
        SLEEP;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(
                index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }
}
