package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;

/**
 * How it stands with what something of a soul's own making does, such as its bow ({@link OwnBows}).
 *
 * @param arts      what it was last made to do, which may be another only some minutes later
 * @param changedAt since when it does that, or {@link SoulData#NEVER}
 * @param readyAt   no call on its move before this game time
 * @param rest      how long that wait was, in ticks
 */
public record Craft<A>(Optional<A> arts, long changedAt, long readyAt, int rest) {
    public Craft {
        rest = Math.max(0, rest);
    }

    public static <A> Craft<A> none() {
        return new Craft<>(Optional.empty(), SoulData.NEVER, SoulData.NEVER, 0);
    }

    public static <A> Codec<Craft<A>> codec(Codec<A> arts) {
        return RecordCodecBuilder.create(instance -> instance.group(
                arts.lenientOptionalFieldOf("arts").forGetter(Craft<A>::arts),
                Codec.LONG.lenientOptionalFieldOf("changed_at", SoulData.NEVER).forGetter(Craft<A>::changedAt),
                Codec.LONG.lenientOptionalFieldOf("ready_at", SoulData.NEVER).forGetter(Craft<A>::readyAt),
                Codec.INT.lenientOptionalFieldOf("rest", 0).forGetter(Craft<A>::rest)
        ).apply(instance, Craft<A>::new));
    }

    /**
     * Whether making it do this would change what it does.
     *
     * @param now what it does now, if there is one: all that is known of one made before any of this was kept
     */
    boolean differs(A next, Optional<A> now) {
        return !arts.or(() -> now).equals(Optional.of(next));
    }

    /** Made to do this from now on. */
    Craft<A> made(A next, long now) {
        return new Craft<>(Optional.of(next), now, readyAt, rest);
    }

    Craft<A> called(long now, int wait) {
        return new Craft<>(arts, changedAt, now + wait, wait);
    }

    /** With no wait for anything. */
    Craft<A> rested() {
        return new Craft<>(arts, SoulData.NEVER, SoulData.NEVER, 0);
    }

    /** Ticks until it may be made to do something else, so many minutes after the last time: 0 when it may. */
    long rests(long now, int minutes) {
        return now < changedAt ? 0L : Math.max(0L, changedAt + 1200L * minutes - now);
    }
}
