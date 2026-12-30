package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Mth;

/**
 * The letter carved into a Quincy's soul. Part of {@link QuincyProgress}, so it is saved with the soul and sent to its owner's
 * client. The rules are in {@link SchriftLogic}.
 *
 * @param letter  the letter borne, if any
 * @param mastery how well each letter this soul has ever borne is mastered, up to {@link #FULL}: a letter drunk again is as
 *                well known as it was
 * @param readyAt game time the letter can be called on again
 * @param drankAt game time the soul last drank of the cup, or {@link ShinigamiProgress#NEVER}
 */
public record SchriftRecord(Optional<Schrift> letter, Map<Schrift, Integer> mastery, long readyAt, long drankAt) {
    /** All there is to master of one letter. */
    public static final int FULL = 100;

    public static final SchriftRecord NONE = new SchriftRecord(Optional.empty(), Map.of(), 0L, ShinigamiProgress.NEVER);

    // Every field is read leniently, so one bad value falls back to its default on its own.
    public static final Codec<SchriftRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Schrift.CODEC.lenientOptionalFieldOf("letter").forGetter(SchriftRecord::letter),
            Codec.unboundedMap(Schrift.CODEC, Codec.INT).lenientOptionalFieldOf("mastery", Map.of())
                    .forGetter(SchriftRecord::mastery),
            Codec.LONG.lenientOptionalFieldOf("ready_at", 0L).forGetter(SchriftRecord::readyAt),
            Codec.LONG.lenientOptionalFieldOf("drank_at", ShinigamiProgress.NEVER).forGetter(SchriftRecord::drankAt)
    ).apply(instance, SchriftRecord::new));

    public SchriftRecord {
        Map<Schrift, Integer> kept = new EnumMap<>(Schrift.class);
        mastery.forEach((each, points) -> kept.put(each, Mth.clamp(points, 0, FULL)));
        mastery = Map.copyOf(kept);
    }

    /** How well the letter it bears is mastered; 0 with none. */
    public int mastered() {
        return letter.map(borne -> mastery.getOrDefault(borne, 0)).orElse(0);
    }

    /** With this letter from now on, or none. It is not at rest. */
    public SchriftRecord withLetter(Optional<Schrift> value) {
        return new SchriftRecord(value, mastery, 0L, drankAt);
    }

    /** With the letter it bears mastered so well; the same with none. */
    public SchriftRecord withMastered(int points) {
        if (letter.isEmpty()) {
            return this;
        }
        Map<Schrift, Integer> changed = new EnumMap<>(Schrift.class);
        changed.putAll(mastery);
        changed.put(letter.get(), points);
        return new SchriftRecord(letter, changed, readyAt, drankAt);
    }

    public SchriftRecord withReadyAt(long value) {
        return new SchriftRecord(letter, mastery, value, drankAt);
    }

    public SchriftRecord withDrankAt(long value) {
        return new SchriftRecord(letter, mastery, readyAt, value);
    }
}
