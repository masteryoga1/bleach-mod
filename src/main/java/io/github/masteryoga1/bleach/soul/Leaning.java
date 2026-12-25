package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.zanpakuto.Nature;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.util.StringRepresentable;

/**
 * What a soul's ways have built in its nameless Asauchi: how far it leans to each kind of spirit, and its points in each
 * {@link Nature}. Both are saved by name in one compound, so a soul saved before there were natures reads as it was, and a
 * name this version does not know is passed over.
 */
public record Leaning(Map<ZanpakutoType, Integer> kinds, Map<Nature, Integer> natures) {
    public static final Leaning NONE = new Leaning(Map.of(), Map.of());

    public static final Codec<Leaning> CODEC =
            Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(Leaning::read, Leaning::write);

    /** Keeps every number in range, and drops what is nothing so equal leanings compare equal. */
    public Leaning {
        kinds = inRange(kinds);
        natures = inRange(natures);
    }

    public boolean isEmpty() {
        return kinds.isEmpty() && natures.isEmpty();
    }

    /** This leaning with one of its numbers changed: a kind's or a nature's. */
    Leaning with(StringRepresentable kindOrNature, int value) {
        Map<String, Integer> changed = write();
        changed.put(kindOrNature.getSerializedName(), value);
        return read(changed);
    }

    private Map<String, Integer> write() {
        Map<String, Integer> raw = new HashMap<>();
        kinds.forEach((kind, value) -> raw.put(kind.getSerializedName(), value));
        natures.forEach((nature, value) -> raw.put(nature.getSerializedName(), value));
        return raw;
    }

    private static Leaning read(Map<String, Integer> raw) {
        return new Leaning(known(raw, ZanpakutoType.values()), known(raw, Nature.values()));
    }

    private static <E extends StringRepresentable> Map<E, Integer> known(Map<String, Integer> raw, E[] names) {
        return Arrays.stream(names).filter(name -> raw.containsKey(name.getSerializedName()))
                .collect(Collectors.toMap(Function.identity(), name -> raw.get(name.getSerializedName())));
    }

    private static <E> Map<E, Integer> inRange(Map<E, Integer> values) {
        return values.entrySet().stream().filter(entry -> entry.getValue() > 0).collect(Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> Math.min(entry.getValue(), ZanpakutoBond.MAX_AFFINITY)));
    }
}
