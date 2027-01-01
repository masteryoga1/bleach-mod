package io.github.masteryoga1.bleach.fish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What spirit fish a player has caught, by name: how many, and how long the longest was. Saved and kept through death. Names that this version does not know are kept for one that does. */
public record FishRecord(Map<String, Caught> caught) {
    /** @param best the longest, in centimetres */
    public record Caught(int count, int best) {
        static final Caught NONE = new Caught(0, 0);
        static final Codec<Caught> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("count", 1).forGetter(Caught::count),
                Codec.INT.lenientOptionalFieldOf("best", 0).forGetter(Caught::best)).apply(instance, Caught::new));
    }

    public static final FishRecord NONE = new FishRecord(Map.of());
    public static final Codec<FishRecord> CODEC = Codec.unboundedMap(Codec.STRING, Caught.CODEC).xmap(FishRecord::new, FishRecord::caught);

    public FishRecord {
        caught = Map.copyOf(caught);
    }

    public Caught of(SpiritFish fish) {
        return caught.getOrDefault(fish.getSerializedName(), Caught.NONE);
    }

    public int count(SpiritFish fish) {
        return of(fish).count();
    }

    public boolean has(SpiritFish fish) {
        return count(fish) > 0;
    }

    /** The kinds it has caught. */
    public List<SpiritFish> kinds() {
        return Arrays.stream(SpiritFish.values()).filter(this::has).toList();
    }

    /** With one more of these, this long. */
    public FishRecord with(SpiritFish fish, int length) {
        Map<String, Caught> more = new TreeMap<>(caught);
        more.merge(fish.getSerializedName(), new Caught(1, length), (had, one) -> new Caught(had.count() + 1, Math.max(had.best(), one.best())));
        return new FishRecord(more);
    }
}
