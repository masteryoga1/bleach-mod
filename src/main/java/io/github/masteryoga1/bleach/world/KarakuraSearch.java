package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Looks for land for Karakura Town about one chunk: the flattest and driest near it by the world's generator, read off the
 * server's thread, away from the mod's own houses, the world's spawn, villages and outposts, and of that the best where no
 * player has lived, as the chunks saved so far tell. No chunk is loaded or made for it.
 */
final class KarakuraSearch {
    /** How far out it looks, in chunks, and how far apart its tries lie; the heights it reads lie as far apart. */
    private static final int REACH = 48, STEP = 2;
    /** How many heights a side are read of one try: over the town and its margin. */
    private static final int SAMPLES = 6;
    /** How near a house's chunk, or the world's spawn, the middle chunk may lie: 3 chunks from the margin's edge. */
    private static final int HOUSE_APART = 9, SPAWN_APART = 10;
    /** The most the land may differ in height, and the most of its {@link #SAMPLES} squared that may be water. */
    private static final int ROUGHEST = 34, WETTEST = 5;
    /** What a chunk further out costs, in blocks of unevenness. */
    private static final double WAY = 0.25;
    /** What is kept for a column of water, whose height is then nothing to build on. */
    private static final int WET = Integer.MIN_VALUE;
    private static final String INHABITED = "InhabitedTime", BEFORE_1_18 = "Level";

    /** Land that would do: the town's corner chunk and level, and what it costs, less being better. */
    private record Land(ChunkPos corner, int level, double cost) {
    }

    private final ServerLevel level;
    private final ChunkPos about, spawn;
    private final List<ChunkPos> houses;
    /** The land that would do, the best first, once it has all been looked at; null if that went wrong. */
    private final CompletableFuture<Deque<Land>> found;
    /** The heights read so far, by the thread that looks. */
    private final Long2IntOpenHashMap heights = new Long2IntOpenHashMap();
    /** How long players have been near a chunk, of those asked about so far. */
    private final Long2LongOpenHashMap lived = new Long2LongOpenHashMap();
    /** The land asked about now, and the answers still to come from the disk. */
    @Nullable
    private Land asked;
    private final List<CompletableFuture<?>> answers = new ArrayList<>();

    KarakuraSearch(ServerLevel level, ChunkPos about, List<ChunkPos> houses) {
        this.level = level;
        // Even, so that the heights read for one try serve the next.
        this.about = new ChunkPos(about.x & -STEP, about.z & -STEP);
        this.spawn = new ChunkPos(level.getSharedSpawnPos());
        this.houses = List.copyOf(houses);
        this.found = CompletableFuture.supplyAsync(this::look, Util.backgroundExecutor()).exceptionally(error -> {
            BleachMod.LOGGER.error("The land for Karakura Town could not be looked at, and will be when the world is next opened", error);
            return null;
        });
    }

    /** What the way to a town whose corner is this chunk costs. */
    private double way(ChunkPos corner) {
        return WAY * Math.sqrt(Mth.square(corner.x + KarakuraPlan.CHUNKS / 2 - about.x)
                + Mth.square(corner.z + KarakuraPlan.CHUNKS / 2 - about.z));
    }

    /** One look at how far it has come: the corner once there is one; {@link #failed} tells when there will be none. */
    @Nullable
    BlockPos tick() {
        if (!found.isDone() || found.join() == null || answers.stream().anyMatch(answer -> !answer.isDone())) {
            return null;
        }
        answers.clear();
        if (asked != null && !livedIn(asked.corner())) {
            return asked.corner().getBlockAt(0, asked.level(), 0);
        }
        do {
            asked = found.join().poll();
        } while (asked != null && livedIn(asked.corner()));
        if (asked != null) {
            ask(asked.corner());
        }
        return null;
    }

    boolean failed() {
        return found.isDone() && found.join() != null && found.join().isEmpty() && asked == null;
    }

    /** All the land about that would do, the best first. */
    private Deque<Land> look() {
        List<Land> would = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x += STEP) {
            for (int z = -REACH; z <= REACH; z += STEP) {
                Land land = look(new ChunkPos(about.x + x, about.z + z));
                if (land != null) {
                    would.add(land);
                }
            }
        }
        would.sort(Comparator.comparingDouble(Land::cost));
        return new ArrayDeque<>(would);
    }

    /** The land a town whose corner is this chunk would lie on, or null if it would not do. */
    @Nullable
    private Land look(ChunkPos corner) {
        ChunkPos middle = new ChunkPos(corner.x + KarakuraPlan.CHUNKS / 2, corner.z + KarakuraPlan.CHUNKS / 2);
        if (houses.stream().anyMatch(house -> house.getChessboardDistance(middle) < HOUSE_APART)
                || spawn.getChessboardDistance(middle) < SPAWN_APART
                || !level.getWorldBorder().isWithinBounds(new ChunkPos(corner.x - 1, corner.z - 1))
                || !level.getWorldBorder().isWithinBounds(new ChunkPos(corner.x + KarakuraPlan.CHUNKS, corner.z + KarakuraPlan.CHUNKS))) {
            return null;
        }
        int[] land = new int[SAMPLES * SAMPLES];
        int dry = 0, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int i = 0; i < land.length; i++) {
            int x = (corner.x + (i % SAMPLES) * STEP - 1) * 16 + 8, z = (corner.z + (i / SAMPLES) * STEP - 1) * 16 + 8;
            int height = height(x, z);
            if (height != WET) {
                land[dry++] = height;
                low = Math.min(low, height);
                high = Math.max(high, height);
            }
            if (i + 1 - dry > WETTEST || dry > 1 && high - low > ROUGHEST) {
                return null;
            }
        }
        for (ResourceKey<StructureSet> others : List.of(BuiltinStructureSets.VILLAGES, BuiltinStructureSets.PILLAGER_OUTPOSTS)) {
            Holder<StructureSet> set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(others).orElse(null);
            if (set != null && level.getChunkSource().getGeneratorState()
                    .hasStructureChunkInRange(set, middle.x, middle.z, KarakuraPlan.CHUNKS / 2 + 3)) {
                return null;
            }
        }
        int[] heights = Arrays.copyOf(land, dry);
        Arrays.sort(heights);
        int at = Math.max(heights[dry / 2], level.getSeaLevel() + 1);
        double uneven = Arrays.stream(heights).map(height -> Math.abs(height - at)).average().orElse(0.0);
        return new Land(corner, at, 3.0 * uneven + 0.4 * (high - low) + 3.0 * (land.length - dry) + way(corner));
    }

    /** The first free block over the land at this column, or {@link #WET}, as the generator tells. */
    private int height(int x, int z) {
        long key = ChunkPos.asLong(x, z);
        if (!heights.containsKey(key)) {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            int top = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
            // Rivers, lakes and seas stand at the sea's level, and land so low would be wet soon.
            heights.put(key, top > generator.getSeaLevel() ? top : WET);
        }
        return heights.get(key);
    }

    /** Whether players are known to have lived in any chunk of a town with this corner, or beside it. */
    private boolean livedIn(ChunkPos corner) {
        return about(corner).stream().anyMatch(chunk -> lived.get(chunk.toLong()) >= RingHouse.LIVED_IN_TICKS);
    }

    private static List<ChunkPos> about(ChunkPos corner) {
        return ChunkPos.rangeClosed(new ChunkPos(corner.x - 2, corner.z - 2),
                new ChunkPos(corner.x + KarakuraPlan.CHUNKS + 1, corner.z + KarakuraPlan.CHUNKS + 1)).toList();
    }

    /** Asks of each chunk there not asked about yet how long players have been near it: the chunk itself, or its save. */
    private void ask(ChunkPos corner) {
        for (ChunkPos chunk : about(corner)) {
            long key = chunk.toLong();
            if (lived.containsKey(key)) {
                continue;
            }
            LevelChunk loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            if (loaded != null) {
                lived.put(key, loaded.getInhabitedTime());
                continue;
            }
            lived.put(key, 0L);
            // Before 1.18 it was kept one level further down.
            CollectFields saved = new CollectFields(new FieldSelector(LongTag.TYPE, INHABITED),
                    new FieldSelector(BEFORE_1_18, LongTag.TYPE, INHABITED));
            answers.add(level.getChunkSource().chunkScanner().scanChunk(chunk, saved).whenCompleteAsync((nothing, error) -> {
                if (error != null) {
                    lived.put(key, Long.MAX_VALUE); // Nobody can say, so it is let be.
                } else if (saved.getResult() instanceof CompoundTag tag) {
                    lived.put(key, Math.max(tag.getLong(INHABITED), tag.getCompound(BEFORE_1_18).getLong(INHABITED)));
                }
            }, level.getServer()));
        }
    }
}
