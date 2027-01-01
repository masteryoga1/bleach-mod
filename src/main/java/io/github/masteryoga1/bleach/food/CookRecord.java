package io.github.masteryoga1.bleach.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Which dishes a player has cooked, by name, and which of them extra yummy. Saved and kept through death; only the kitchen's page is
 * told. Names that this version does not know are kept for one that does.
 */
public record CookRecord(Set<String> cooked, Set<String> yummy) {
    public static final CookRecord NONE = new CookRecord(Set.of(), Set.of());
    private static final Codec<Set<String>> NAMES = Codec.STRING.listOf().xmap(Set::copyOf, names -> List.copyOf(new TreeSet<>(names)));
    public static final Codec<CookRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            NAMES.lenientOptionalFieldOf("cooked", Set.of()).forGetter(CookRecord::cooked),
            NAMES.lenientOptionalFieldOf("yummy", Set.of()).forGetter(CookRecord::yummy)).apply(instance, CookRecord::new));

    public CookRecord {
        cooked = Set.copyOf(cooked);
        yummy = Set.copyOf(yummy);
    }

    public boolean has(Dish dish) {
        return cooked.contains(dish.getSerializedName());
    }

    public boolean hasYummy(Dish dish) {
        return yummy.contains(dish.getSerializedName());
    }

    CookRecord with(Dish dish, boolean extra) {
        return new CookRecord(with(cooked, dish), extra ? with(yummy, dish) : yummy);
    }

    private static Set<String> with(Set<String> names, Dish dish) {
        Set<String> all = new TreeSet<>(names);
        all.add(dish.getSerializedName());
        return all;
    }
}
