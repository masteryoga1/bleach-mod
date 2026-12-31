package io.github.masteryoga1.bleach.trophy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * Which trophies a player has been handed, each with the world's time when it last was, and how many others it was last told
 * of. That it has won one is its advancement's to say, so a player of an older world has all it won there.
 */
public record TrophyRecord(Map<String, Long> handed, int told) {
    public static final TrophyRecord NONE = new TrophyRecord(Map.of(), 0);
    public static final Codec<TrophyRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("handed", Map.of()).forGetter(TrophyRecord::handed),
            Codec.INT.optionalFieldOf("told", 0).forGetter(TrophyRecord::told)).apply(instance, TrophyRecord::new));

    public TrophyRecord {
        handed = Map.copyOf(handed);
    }

    public boolean has(Trophy trophy) {
        return handed.containsKey(trophy.id());
    }

    TrophyRecord with(Trophy trophy, long now) {
        Map<String, Long> more = new HashMap<>(handed);
        more.put(trophy.id(), now);
        return new TrophyRecord(more, told);
    }

    TrophyRecord withTold(int waiting) {
        return new TrophyRecord(handed, waiting);
    }
}
