package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.BleachMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** The world's best games in the Hollow arena, as such a machine keeps them, in the Overworld's saved data: one line for the same players. */
public final class ArenaScores extends SavedData {
    public static final String NAME = "bleach_arena";
    /** How many are kept. */
    public static final int KEPT = 10;
    private static final String SCORES = "scores";

    /** Who played together, by id and by the names they had, and the last wave they beat. */
    public record Score(List<UUID> souls, List<String> names, int wave) {
        static final Codec<Score> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).listOf().fieldOf("souls").forGetter(Score::souls),
                Codec.STRING.listOf().fieldOf("names").forGetter(Score::names),
                Codec.INT.fieldOf("wave").forGetter(Score::wave)).apply(instance, Score::new));

        private boolean isOf(List<UUID> others) {
            return souls.size() == others.size() && souls.containsAll(others);
        }
    }

    private final List<Score> scores = new ArrayList<>();

    public static ArenaScores get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ArenaScores::new, ArenaScores::load, null), NAME);
    }

    /** The best first; of two as good, the older one. */
    public List<Score> best() {
        return List.copyOf(scores);
    }

    /** Notes a game of these down; the place it has on the list, from 1, or 0 for one that is no better than they were, or than the rest. */
    public int enter(List<UUID> souls, List<String> names, int wave) {
        if (wave <= 0 || souls.isEmpty() || scores.stream().anyMatch(score -> score.isOf(souls) && score.wave >= wave)) {
            return 0;
        }
        Score fresh = new Score(List.copyOf(souls), List.copyOf(names), wave);
        scores.removeIf(score -> score.isOf(souls));
        scores.add(fresh);
        scores.sort(Comparator.comparingInt(Score::wave).reversed());
        int place = scores.indexOf(fresh) + 1;
        while (scores.size() > KEPT) {
            scores.removeLast();
        }
        setDirty();
        return place > KEPT ? 0 : place;
    }

    /** Never throws: a list that can't be read is an empty one. */
    public static ArenaScores load(CompoundTag tag, HolderLookup.Provider registries) {
        ArenaScores loaded = new ArenaScores();
        for (Tag each : tag.getList(SCORES, Tag.TAG_COMPOUND)) {
            Score.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> BleachMod.LOGGER.warn("Left out a score of the Hollow arena: {}", why)).ifPresent(loaded.scores::add);
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(SCORES, Score.CODEC.listOf().encodeStart(NbtOps.INSTANCE, scores).getOrThrow());
        return tag;
    }
}
