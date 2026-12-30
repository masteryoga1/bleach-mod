package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

/**
 * What a Fullbringer keeps of the shares of Xcution's Fullbrings ({@link FullbringShare}), each by its owner's place in
 * {@link Person}.
 *
 * @param won     whose it has, a bit each
 * @param taken   whose it has taken up, or -1
 * @param mastery how far it has mastered each, out of {@link #FULL}
 * @param readyAt when it may call on one again
 * @param rests   how long it was to rest after the last call, in ticks
 */
public record ShareRecord(int won, int taken, List<Integer> mastery, long readyAt, int rests) {
    public static final int FULL = 100;
    private static final int PERSONS = Person.values().length;
    public static final ShareRecord NONE = new ShareRecord(0, -1, List.of(), HollowProgress.NEVER, 0);

    public static final Codec<ShareRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("won", 0).forGetter(ShareRecord::won),
            Codec.INT.lenientOptionalFieldOf("taken", -1).forGetter(ShareRecord::taken),
            Codec.INT.listOf().lenientOptionalFieldOf("mastery", List.of()).forGetter(ShareRecord::mastery),
            Codec.LONG.lenientOptionalFieldOf("ready_at", HollowProgress.NEVER).forGetter(ShareRecord::readyAt),
            Codec.INT.lenientOptionalFieldOf("rests", 0).forGetter(ShareRecord::rests)
    ).apply(instance, ShareRecord::new));

    public ShareRecord {
        taken = taken < 0 || taken >= PERSONS ? -1 : taken;
        List<Integer> each = new ArrayList<>(PERSONS);
        for (int i = 0; i < PERSONS; i++) {
            each.add(i < mastery.size() ? Mth.clamp(mastery.get(i), 0, FULL) : 0);
        }
        mastery = List.copyOf(each);
    }

    public boolean has(FullbringShare share) {
        return (won & 1 << share.person().ordinal()) != 0;
    }

    /** How far this one's is mastered. */
    public int mastered(FullbringShare share) {
        return mastery.get(share.person().ordinal());
    }

    ShareRecord withWon(int value) {
        return new ShareRecord(value, taken, mastery, readyAt, rests);
    }

    ShareRecord withTaken(FullbringShare share) {
        return new ShareRecord(won, share.person().ordinal(), mastery, readyAt, rests);
    }

    public ShareRecord withMastered(FullbringShare share, int points) {
        List<Integer> each = new ArrayList<>(mastery);
        each.set(share.person().ordinal(), points);
        return new ShareRecord(won, taken, each, readyAt, rests);
    }

    /** Resting so many ticks from now. */
    ShareRecord resting(long now, int ticks) {
        return new ShareRecord(won, taken, mastery, now + ticks, ticks);
    }

    /** At rest no more. */
    public ShareRecord rested() {
        return new ShareRecord(won, taken, mastery, HollowProgress.NEVER, 0);
    }
}
