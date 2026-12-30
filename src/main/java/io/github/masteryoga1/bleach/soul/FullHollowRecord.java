package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How far a Visored has come with its Hollow's whole form ({@link FullHollow}). Saved in its
 * {@link ShinigamiProgress.Visored} record, read leniently key by key, so a save from before it reads as {@link #NONE}.
 *
 * @param stirred     whether the form has come once by itself, so that the Hollow can be faced for it
 * @param won         whether the Hollow has been beaten in it, so that it answers its host
 * @param losses      how often the Hollow has beaten its host in it
 * @param duelReadyAt no fight for it before this game time
 * @param wornTicks   ticks the form has been worn since it was won, which has it last longer
 * @param readyAt     the form is not called before this game time: the wait after the last one ended
 */
public record FullHollowRecord(boolean stirred, boolean won, int losses, long duelReadyAt, long wornTicks, long readyAt) {
    private static final long NEVER = ShinigamiProgress.NEVER;

    public static final FullHollowRecord NONE = new FullHollowRecord(false, false, 0, NEVER, 0L, NEVER);

    public static final Codec<FullHollowRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.lenientOptionalFieldOf("stirred", false).forGetter(FullHollowRecord::stirred),
            Codec.BOOL.lenientOptionalFieldOf("won", false).forGetter(FullHollowRecord::won),
            Codec.INT.lenientOptionalFieldOf("losses", 0).forGetter(FullHollowRecord::losses),
            Codec.LONG.lenientOptionalFieldOf("duel_ready_at", NEVER).forGetter(FullHollowRecord::duelReadyAt),
            Codec.LONG.lenientOptionalFieldOf("worn_ticks", 0L).forGetter(FullHollowRecord::wornTicks),
            Codec.LONG.lenientOptionalFieldOf("ready_at", NEVER).forGetter(FullHollowRecord::readyAt)
    ).apply(instance, FullHollowRecord::new));

    /** One that has been won has stirred; the counts stay within reason. */
    public FullHollowRecord {
        stirred |= won;
        losses = Math.max(0, losses);
        wornTicks = Math.clamp(wornTicks, 0L, ShinigamiProgress.Visored.MAX_TRAINED_TICKS);
    }

    public FullHollowRecord withStirred(boolean value) {
        return new FullHollowRecord(value, won, losses, duelReadyAt, wornTicks, readyAt);
    }

    public FullHollowRecord withWon(boolean value) {
        return new FullHollowRecord(stirred, value, losses, duelReadyAt, wornTicks, readyAt);
    }

    public FullHollowRecord withLosses(int value) {
        return new FullHollowRecord(stirred, won, value, duelReadyAt, wornTicks, readyAt);
    }

    public FullHollowRecord withDuelReadyAt(long value) {
        return new FullHollowRecord(stirred, won, losses, value, wornTicks, readyAt);
    }

    public FullHollowRecord withWornTicks(long value) {
        return new FullHollowRecord(stirred, won, losses, duelReadyAt, value, readyAt);
    }

    public FullHollowRecord withReadyAt(long value) {
        return new FullHollowRecord(stirred, won, losses, duelReadyAt, wornTicks, value);
    }
}
