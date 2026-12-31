package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;

/**
 * How far a soul has come in the Hollow arena ({@link WaveArena}). Saved and kept through death; every field lenient.
 *
 * @param alone  the last wave it has beaten by itself, from none of them
 * @param helped the same with friends beside it
 * @param games  how many games it has played
 * @param prized the waves whose treasure it has had, each once
 */
public record ArenaRecord(int alone, int helped, int games, List<Integer> prized) {
    public static final ArenaRecord NONE = new ArenaRecord(0, 0, 0, List.of());
    public static final Codec<ArenaRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("alone", 0).forGetter(ArenaRecord::alone),
            Codec.INT.lenientOptionalFieldOf("helped", 0).forGetter(ArenaRecord::helped),
            Codec.INT.lenientOptionalFieldOf("games", 0).forGetter(ArenaRecord::games),
            Codec.INT.listOf().lenientOptionalFieldOf("prized", List.of()).forGetter(ArenaRecord::prized)).apply(instance, ArenaRecord::new));

    public ArenaRecord {
        prized = List.copyOf(prized);
    }

    /** The last wave it has beaten at all. */
    public int best() {
        return Math.max(alone, helped);
    }

    ArenaRecord withBeaten(int wave, boolean withFriends) {
        return new ArenaRecord(withFriends ? alone : Math.max(alone, wave), withFriends ? Math.max(helped, wave) : helped, games, prized);
    }

    ArenaRecord withGame() {
        return new ArenaRecord(alone, helped, games + 1, prized);
    }

    ArenaRecord withPrized(List<Integer> waves) {
        return new ArenaRecord(alone, helped, games, Stream.concat(prized.stream(), waves.stream()).distinct().sorted().toList());
    }
}
