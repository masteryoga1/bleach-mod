package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The late powers of a soul that stays a Hollow, an Adjuchas or a Vasto Lorde: for now, only when its flesh may grow back at
 * once again ({@link Regrowth}). Nested in {@link HollowProgress}, read leniently key by key, so a save from before them
 * reads as {@link #NONE}. A purification ends them; an Arrancar keeps them on its record, asleep, as its canon tells: it gave
 * them up for its strength.
 *
 * @param regrowReadyAt no regrowth before this game time, or {@link HollowProgress#NEVER}
 * @param regrowRest    how long that wait was, in ticks, for the gauge that shows it
 */
public record HollowPowers(long regrowReadyAt, int regrowRest) {
    public static final HollowPowers NONE = new HollowPowers(HollowProgress.NEVER, 0);

    public static final Codec<HollowPowers> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.lenientOptionalFieldOf("regrow_ready_at", HollowProgress.NEVER).forGetter(HollowPowers::regrowReadyAt),
            Codec.INT.lenientOptionalFieldOf("regrow_rest", 0).forGetter(HollowPowers::regrowRest)
    ).apply(instance, HollowPowers::new));

    public HollowPowers {
        regrowRest = Math.max(0, regrowRest);
    }

    /** With a regrowth just used, and so long a wait until the next. */
    public HollowPowers regrown(long now, int rest) {
        return new HollowPowers(now + rest, rest);
    }
}
