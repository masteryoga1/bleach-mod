package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * The late powers of a soul that stays a Hollow, an Adjuchas or a Vasto Lorde: when its flesh may grow back at once again
 * ({@link Regrowth}), and which of the powers it has eaten it bears ({@link HollowGifts}). Nested in {@link HollowProgress},
 * read leniently key by key, so a save from before them reads as {@link #NONE}. A purification ends them; an Arrancar keeps
 * them on its record, asleep, as its canon tells: it gave them up for its strength.
 *
 * @param regrowReadyAt no regrowth before this game time, or {@link HollowProgress#NEVER}
 * @param regrowRest    how long that wait was, in ticks, for the gauge that shows it
 * @param gift          the eaten power taken up, if one ever was
 * @param giftReadyAt   no call on one before this game time: one wait for them all, so changing them does not dodge it
 * @param giftRest      how long that wait was, in ticks
 */
public record HollowPowers(long regrowReadyAt, int regrowRest, Optional<HollowGift> gift, long giftReadyAt, int giftRest) {
    public static final HollowPowers NONE = new HollowPowers(HollowProgress.NEVER, 0, Optional.empty(), HollowProgress.NEVER, 0);

    public static final Codec<HollowPowers> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.lenientOptionalFieldOf("regrow_ready_at", HollowProgress.NEVER).forGetter(HollowPowers::regrowReadyAt),
            Codec.INT.lenientOptionalFieldOf("regrow_rest", 0).forGetter(HollowPowers::regrowRest),
            Codec.lazyInitialized(() -> HollowGift.CODEC).lenientOptionalFieldOf("gift").forGetter(HollowPowers::gift),
            Codec.LONG.lenientOptionalFieldOf("gift_ready_at", HollowProgress.NEVER).forGetter(HollowPowers::giftReadyAt),
            Codec.INT.lenientOptionalFieldOf("gift_rest", 0).forGetter(HollowPowers::giftRest)
    ).apply(instance, HollowPowers::new));

    public HollowPowers {
        regrowRest = Math.max(0, regrowRest);
        giftRest = Math.max(0, giftRest);
    }

    /** With a regrowth just used, and so long a wait until the next. */
    public HollowPowers regrown(long now, int rest) {
        return new HollowPowers(now + rest, rest, gift, giftReadyAt, giftRest);
    }

    public HollowPowers withGift(HollowGift value) {
        return new HollowPowers(regrowReadyAt, regrowRest, Optional.of(value), giftReadyAt, giftRest);
    }

    /** With a gift just called on, and so long a wait until the next call. */
    public HollowPowers called(long now, int rest) {
        return new HollowPowers(regrowReadyAt, regrowRest, gift, now + rest, rest);
    }

    /** With no gift at rest. */
    public HollowPowers rested() {
        return new HollowPowers(regrowReadyAt, regrowRest, gift, HollowProgress.NEVER, 0);
    }
}
