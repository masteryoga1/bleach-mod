package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * How it stands with the move of a Hollow its soul made up itself ({@link OwnGift}), kept with its other late powers.
 *
 * @param arts      what the Hollow was last made to do, which may be another only some minutes later
 * @param changedAt since when it does that, or {@link HollowProgress#NEVER}
 * @param taken     whether the move is taken up, and not a power it ate or a seat's
 * @param readyAt   no call on it before this game time
 * @param rest      how long that wait was, in ticks
 */
public record OwnPower(Optional<HollowDesign.Arts> arts, long changedAt, boolean taken, long readyAt, int rest) {
    public static final OwnPower NONE = new OwnPower(Optional.empty(), HollowProgress.NEVER, false, HollowProgress.NEVER, 0);
    public static final Codec<OwnPower> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HollowDesign.Arts.CODEC.lenientOptionalFieldOf("arts").forGetter(OwnPower::arts),
            Codec.LONG.lenientOptionalFieldOf("changed_at", HollowProgress.NEVER).forGetter(OwnPower::changedAt),
            Codec.BOOL.lenientOptionalFieldOf("taken", false).forGetter(OwnPower::taken),
            Codec.LONG.lenientOptionalFieldOf("ready_at", HollowProgress.NEVER).forGetter(OwnPower::readyAt),
            Codec.INT.lenientOptionalFieldOf("rest", 0).forGetter(OwnPower::rest)
    ).apply(instance, OwnPower::new));

    public OwnPower {
        rest = Math.max(0, rest);
    }

    /** Made to do this from now on, and taken up. */
    OwnPower made(HollowDesign.Arts next, long now) {
        return new OwnPower(Optional.of(next), now, true, readyAt, rest);
    }

    OwnPower withTaken(boolean value) {
        return new OwnPower(arts, changedAt, value, readyAt, rest);
    }

    OwnPower called(long now, int wait) {
        return new OwnPower(arts, changedAt, taken, now + wait, wait);
    }

    /** With no wait for anything. */
    OwnPower rested() {
        return new OwnPower(arts, HollowProgress.NEVER, taken, HollowProgress.NEVER, 0);
    }
}
