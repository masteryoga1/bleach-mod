package io.github.masteryoga1.bleach.garden;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** What a player has had of a garden, by name ({@link Garden#all}). Saved and kept through death. Names that this version does not know are kept for one that does. */
public record GardenRecord(Set<String> had) {
    public static final GardenRecord NONE = new GardenRecord(Set.of());
    public static final Codec<GardenRecord> CODEC = Codec.STRING.listOf().xmap(names -> new GardenRecord(Set.copyOf(names)), record -> List.copyOf(new TreeSet<>(record.had)));

    public GardenRecord {
        had = Set.copyOf(had);
    }

    public boolean has(String name) {
        return had.contains(name);
    }

    GardenRecord with(String name) {
        Set<String> more = new TreeSet<>(had);
        more.add(name);
        return new GardenRecord(more);
    }
}
