package io.github.masteryoga1.bleach.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Which of the mod's dishes a player has cooked, by name, and which of them extra yummy. Saved and kept through death; only the kitchen's page is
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

    public boolean has(Item made) {
        return cooked.contains(name(made));
    }

    public boolean hasYummy(Item made) {
        return yummy.contains(name(made));
    }

    CookRecord with(Item made, boolean extra) {
        return new CookRecord(with(cooked, made), extra ? with(yummy, made) : yummy);
    }

    private static Set<String> with(Set<String> names, Item made) {
        Set<String> all = new TreeSet<>(names);
        all.add(name(made));
        return all;
    }

    private static String name(Item made) {
        return BuiltInRegistries.ITEM.getKey(made).getPath();
    }
}
