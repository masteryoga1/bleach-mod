package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.BleachMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Who has won each {@link Cup} in this world, and how often, for the tournaments' page. Kept with the world. */
public final class TournamentChampions extends SavedData {
    public static final String NAME = "bleach_tournaments";
    /** How many are kept for each cup. */
    private static final int KEPT = 50;

    /** Who it is, by id and by the name it had, and how often it has won. */
    public record Champion(UUID soul, String name, int wins) {
        static final Codec<Champion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("soul").forGetter(Champion::soul),
                Codec.STRING.fieldOf("name").forGetter(Champion::name),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("wins").forGetter(Champion::wins)).apply(instance, Champion::new));
    }

    private final Map<Cup, List<Champion>> champions = new EnumMap<>(Cup.class);

    public TournamentChampions() {
        for (Cup cup : Cup.values()) {
            champions.put(cup, new ArrayList<>());
        }
    }

    public static TournamentChampions get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(TournamentChampions::new, TournamentChampions::load, null), NAME);
    }

    /** Who has won it, the one who has most often first; of two as often, the one who was so first. */
    public List<Champion> of(Cup cup) {
        return List.copyOf(champions.get(cup));
    }

    /** This one has won it, and so often by now. */
    public void won(Cup cup, UUID soul, String name, int wins) {
        List<Champion> all = champions.get(cup);
        all.removeIf(each -> each.soul().equals(soul));
        all.add(new Champion(soul, name, Math.max(1, wins)));
        all.sort(Comparator.comparingInt(Champion::wins).reversed());
        while (all.size() > KEPT) {
            all.removeLast();
        }
        setDirty();
    }

    /** Never throws: what can't be read is left out. */
    public static TournamentChampions load(CompoundTag tag, HolderLookup.Provider registries) {
        TournamentChampions loaded = new TournamentChampions();
        for (Cup cup : Cup.values()) {
            for (Tag each : tag.getList(cup.key(), Tag.TAG_COMPOUND)) {
                try {
                    Champion.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> BleachMod.LOGGER.warn("Left out a champion: {}", why)).ifPresent(loaded.champions.get(cup)::add);
                } catch (IllegalArgumentException why) {
                    BleachMod.LOGGER.warn("Left out a champion who is nobody: {}", why.getMessage());
                }
            }
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        champions.forEach((cup, all) -> tag.put(cup.key(), Champion.CODEC.listOf().encodeStart(NbtOps.INSTANCE, all).getOrThrow()));
        return tag;
    }
}
