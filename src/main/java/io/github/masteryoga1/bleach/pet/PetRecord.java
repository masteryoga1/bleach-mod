package io.github.masteryoga1.bleach.pet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;

/**
 * A player's little spirits ({@link Pets}), one of a kind at most, and which comes along. Saved and kept through death,
 * never sent as it is. Those of a kind this version does not know are kept for one that does.
 *
 * @param pets  by the names of their kinds
 * @param along the name of the kind that comes along, or empty
 */
public record PetRecord(Map<String, Pet> pets, String along) {
    public static final PetRecord NONE = new PetRecord(Map.of(), "");
    public static final Codec<PetRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, Pet.CODEC).lenientOptionalFieldOf("pets", Map.of()).forGetter(PetRecord::pets),
            Codec.STRING.lenientOptionalFieldOf("along", "").forGetter(PetRecord::along)).apply(instance, PetRecord::new));

    public PetRecord {
        pets = Map.copyOf(pets);
    }

    @Nullable
    public Pet pet(PetKind kind) {
        return pets.get(kind.getSerializedName());
    }

    public boolean has(PetKind kind) {
        return pet(kind) != null;
    }

    /** The kinds it has one of. */
    public List<PetKind> kinds() {
        return Arrays.stream(PetKind.values()).filter(this::has).toList();
    }

    /** The one that comes along, or null. */
    @Nullable
    public PetKind company() {
        PetKind kind = PetKind.named(along);
        return kind != null && has(kind) ? kind : null;
    }

    PetRecord with(PetKind kind, Pet pet) {
        Map<String, Pet> all = new TreeMap<>(pets);
        all.put(kind.getSerializedName(), pet);
        return new PetRecord(all, along);
    }

    PetRecord without(PetKind kind) {
        Map<String, Pet> all = new TreeMap<>(pets);
        all.remove(kind.getSerializedName());
        return new PetRecord(all, along);
    }

    PetRecord withAlong(@Nullable PetKind kind) {
        return new PetRecord(pets, kind == null ? "" : kind.getSerializedName());
    }
}
