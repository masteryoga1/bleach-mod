package io.github.masteryoga1.bleach.race;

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

/** The world's fastest on each track ({@link RaceTrack}), each player with its best time there, in the Overworld's saved data. */
public final class RaceScores extends SavedData {
    public static final String NAME = "bleach_races";
    /** How many are kept for each track. */
    public static final int KEPT = 10;

    /** Who it was, by id and by the name it had, and how long it took, in thousandths of a second. */
    public record Score(UUID soul, String name, int time) {
        static final Codec<Score> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("soul").forGetter(Score::soul),
                Codec.STRING.fieldOf("name").forGetter(Score::name),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("time").forGetter(Score::time)).apply(instance, Score::new));
    }

    private final Map<RaceTrack, List<Score>> scores = new EnumMap<>(RaceTrack.class);

    public RaceScores() {
        for (RaceTrack track : RaceTrack.values()) {
            scores.put(track, new ArrayList<>());
        }
    }

    public static RaceScores get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(RaceScores::new, RaceScores::load, null), NAME);
    }

    /** The fastest first; of two as fast, the one who was so first. */
    public List<Score> best(RaceTrack track) {
        return List.copyOf(scores.get(track));
    }

    /** Notes a race down; the place it has on the track's list, from 1, or 0 for one that is no faster than this player was, or than the rest. */
    public int enter(RaceTrack track, UUID soul, String name, int time) {
        List<Score> best = scores.get(track);
        if (time <= 0 || best.stream().anyMatch(score -> score.soul().equals(soul) && score.time() <= time)) {
            return 0;
        }
        Score fresh = new Score(soul, name, time);
        best.removeIf(score -> score.soul().equals(soul));
        best.add(fresh);
        best.sort(Comparator.comparingInt(Score::time));
        int place = best.indexOf(fresh) + 1;
        while (best.size() > KEPT) {
            best.removeLast();
        }
        setDirty();
        return place > KEPT ? 0 : place;
    }

    /** Never throws: what can't be read is left out. */
    public static RaceScores load(CompoundTag tag, HolderLookup.Provider registries) {
        RaceScores loaded = new RaceScores();
        for (RaceTrack track : RaceTrack.values()) {
            for (Tag each : tag.getList(track.key(), Tag.TAG_COMPOUND)) {
                try {
                    Score.CODEC.parse(NbtOps.INSTANCE, each).resultOrPartial(why -> BleachMod.LOGGER.warn("Left out a time of a race: {}", why)).ifPresent(loaded.scores.get(track)::add);
                } catch (IllegalArgumentException why) {
                    BleachMod.LOGGER.warn("Left out a time of a race, of nobody: {}", why.getMessage());
                }
            }
        }
        return loaded;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        scores.forEach((track, best) -> tag.put(track.key(), Score.CODEC.listOf().encodeStart(NbtOps.INSTANCE, best).getOrThrow()));
        return tag;
    }
}
