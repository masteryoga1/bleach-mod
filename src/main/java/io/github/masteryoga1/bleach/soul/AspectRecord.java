package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * What an Arrancar keeps of the aspects of death its Espada seats gave it: the seat whose aspect it has taken up, 0 for none;
 * how far it has mastered each, by seat from the first to the last, out of {@link #FULL}; when it may call on one again, and how long it was to rest after the last
 * call, in ticks.
 */
public record AspectRecord(int seat, List<Integer> mastery, long readyAt, int rests) {
    public static final int FULL = 100;
    public static final AspectRecord NONE = new AspectRecord(0, List.of(), HollowProgress.NEVER, 0);

    public static final Codec<AspectRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("seat", 0).forGetter(AspectRecord::seat),
            Codec.INT.listOf().lenientOptionalFieldOf("mastery", List.of()).forGetter(AspectRecord::mastery),
            Codec.LONG.lenientOptionalFieldOf("ready_at", HollowProgress.NEVER).forGetter(AspectRecord::readyAt),
            Codec.INT.lenientOptionalFieldOf("rests", 0).forGetter(AspectRecord::rests)
    ).apply(instance, AspectRecord::new));

    public AspectRecord {
        seat = seat < 1 || seat > ArrancarRank.SEATS ? 0 : seat;
        List<Integer> each = new ArrayList<>(ArrancarRank.SEATS);
        for (int i = 0; i < ArrancarRank.SEATS; i++) {
            each.add(i < mastery.size() ? Mth.clamp(mastery.get(i), 0, FULL) : 0);
        }
        mastery = List.copyOf(each);
    }

    /** How far the aspect of this seat is mastered. */
    public int mastered(int seat) {
        return mastery.get(seat - 1);
    }

    public AspectRecord withSeat(int value) {
        return new AspectRecord(value, mastery, readyAt, rests);
    }

    public AspectRecord withMastered(int seat, int points) {
        List<Integer> each = new ArrayList<>(mastery);
        each.set(seat - 1, points);
        return new AspectRecord(this.seat, each, readyAt, rests);
    }

    /** Resting so many ticks from now. */
    public AspectRecord resting(long now, int ticks) {
        return new AspectRecord(seat, mastery, now + ticks, ticks);
    }

    /** At rest no more. */
    public AspectRecord rested() {
        return new AspectRecord(seat, mastery, HollowProgress.NEVER, 0);
    }
}
