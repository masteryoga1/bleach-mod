package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * A building of which there is one in each Overworld made with structures on, at the one spot its structure set's ring of one
 * gives, never at the world's centre, on dry, gentle land where the world has land near that spot; a default flat world has
 * no ring, so none. Worldgen builds it in chunks made since and a stamp in chunks made before, unless players have lived
 * there or the land will not hold it: then it moves on to another place around that spot, whose chunks are loaded for it,
 * so an old world gets it too. Only where none of those will do is it given up.
 */
public final class RingHouse {
    /**
     * A chunk players have spent this long near in all, by the game's own count of ticks with a player within 128 blocks
     * of it over every visit, has been lived in, and the stamp builds nothing over it: a minute.
     */
    public static final long LIVED_IN_TICKS = 1200L;
    /** How far the land under a stamped house may lie below or above the level its floor rests on. */
    private static final int GROUND_STEP = 6;
    /**
     * How far out from its first spot the other places lie, in chunks, each distance in eight directions: the nearest past the
     * 128 blocks within which a player counts as near.
     */
    private static final int[] FURTHER = {12, 20, 28, 40};
    /** How many chunks at least another place keeps from the other houses. */
    private static final int APART = 8;
    /** Loads the chunks of another place, so that it is built or passed over with nobody there; it runs out by itself. */
    private static final TicketType<ChunkPos> LOOK = TicketType.create("bleach_ring_house",
            Comparator.comparingLong(ChunkPos::toLong), 2 * SiteStamp.SWEEP_TICKS);
    /** How far the chunks so loaded reach: the widest house turned any way about its corner, and those beside it. */
    private static final int LOOK_REACH = 3;
    /** Every such house, so that none moves next to another. */
    private static final List<RingHouse> ALL = new CopyOnWriteArrayList<>();

    private final String id, called, markName;
    private final ResourceKey<Structure> structure;
    private final ResourceKey<StructureSet> set;
    private final ResourceLocation template;
    private final Vec3i size;
    private final BlockPos door;
    private final Predicate<LivingEntity> keeps;
    /** This server's: its Overworld, its stamp (none where there is nothing to build) and its mark. */
    @Nullable
    private Plan plan;

    /**
     * @param id the name its structure, its set and its template share
     * @param called what the log calls it
     * @param size the template's before its turn, its front at z 0
     * @param door before the doorway, outside the template: where a creature the stamp builds over is set down
     * @param keeps who lives in it, and so is never set down outside
     */
    RingHouse(String id, String called, Vec3i size, BlockPos door, Predicate<LivingEntity> keeps) {
        this.id = id;
        this.called = called;
        this.markName = "bleach_" + id;
        this.structure = ResourceKey.create(Registries.STRUCTURE, BleachMod.id(id));
        this.set = ResourceKey.create(Registries.STRUCTURE_SET, BleachMod.id(id));
        this.template = BleachMod.id(id);
        this.size = size;
        this.door = door;
        this.keeps = keeps;
        ALL.add(this);
    }

    public ResourceKey<Structure> structure() {
        return structure;
    }

    public ResourceKey<StructureSet> set() {
        return set;
    }

    public ResourceLocation template() {
        return template;
    }

    public Vec3i size() {
        return size;
    }

    public BlockPos door() {
        return door;
    }

    /** This world's mark for it. */
    BuildMark mark(ServerLevel overworld) {
        return BuildMark.get(overworld, markName);
    }

    /** The ring's one spot for it in this world, or null where its set is not placed, as in a default flat world. */
    @Nullable
    public ChunkPos spot(ServerLevel overworld, ChunkGeneratorStructureState state) {
        StructureSet placed = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(set);
        // Rings are kept by their placement itself, so it must be the registry's own.
        if (placed == null || !(placed.placement() instanceof ConcentricRingsStructurePlacement rings)) {
            return null;
        }
        List<ChunkPos> spots = state.getRingPositionsFor(rings);
        return spots == null || spots.isEmpty() ? null : spots.get(0);
    }

    /** Where it stands or is to stand in this world: the other place it was moved to, or its first spot; null for none. */
    @Nullable
    ChunkPos at(ServerLevel overworld) {
        ChunkPos moved = mark(overworld).spot();
        return moved != null ? moved : spot(overworld, overworld.getChunkSource().getGeneratorState());
    }

    /** The other places around this first spot, in the order they are tried: the nearest first. */
    public static List<ChunkPos> others(ChunkPos first) {
        List<ChunkPos> others = new ArrayList<>();
        for (int far : FURTHER) {
            for (Direction8 way : Direction8.values()) {
                int x = 0, z = 0;
                for (Direction part : way.getDirections()) {
                    x += part.getStepX();
                    z += part.getStepZ();
                }
                others.add(new ChunkPos(first.x + far * x, first.z + far * z));
            }
        }
        return others;
    }

    /**
     * After it was given up in this mark: moves it on to the next of the {@link #others} around this first spot that will do as
     * far as the world's generator tells, where its stamp asks again. Null, and given up still, where none is left.
     */
    @Nullable
    public ChunkPos moveOn(ServerLevel overworld, BuildMark mark, ChunkPos first) {
        List<ChunkPos> others = others(first);
        for (int next = mark.tried(); next < others.size(); next++) {
            if (willDo(overworld, others.get(next))) {
                mark.move(next + 1, others.get(next));
                return others.get(next);
            }
        }
        mark.move(others.size(), null);
        return null;
    }

    /**
     * Whether this chunk may be another place for it, told without making or loading it: in the world, away from the other
     * houses, in a land its structure stands in, dry and gentle under its corners and centre.
     */
    private boolean willDo(ServerLevel overworld, ChunkPos spot) {
        for (RingHouse other : ALL) {
            ChunkPos theirs = other == this ? null : other.at(overworld);
            if (theirs != null && theirs.getChessboardDistance(spot) < APART) {
                return false;
            }
        }
        if (KarakuraTown.near(overworld, spot, APART - KarakuraPlan.CHUNKS / 2)) {
            return false;
        }
        Structure laid = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE).get(structure);
        SeireiteiPlan.Site site = overworld.getWorldBorder().isWithinBounds(spot) ? site(overworld, spot) : null;
        if (laid == null || site == null) {
            return false;
        }
        ChunkGenerator generator = overworld.getChunkSource().getGenerator();
        RandomState random = overworld.getChunkSource().randomState();
        BoundingBox box = box(site);
        for (BlockPos column : columns(box)) {
            int x = column.getX(), z = column.getZ();
            int top = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, overworld, random);
            if (top != generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, overworld, random)
                    || Math.abs(top - site.y()) > GROUND_STEP || !laid.biomes().contains(generator.getBiomeSource()
                    .getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top), QuartPos.fromBlock(z), random.sampler()))) {
                return false;
            }
        }
        return true;
    }

    /** Loads the chunks of this place, and those beside them, for some seconds. Public for tests. */
    public static void look(ServerLevel overworld, ChunkPos spot) {
        overworld.getChunkSource().addRegionTicket(LOOK, spot, LOOK_REACH, spot);
    }

    /**
     * About where this server's stands or will stand, for the guide: its chunk's middle, which its floor covers. Null
     * where there is none: with structures off, in a default flat world, or once it has been given up.
     */
    @Nullable
    public BlockPos whereabouts(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        BuildMark mark = mark(overworld);
        if (mark.decided() ? !mark.built() : !server.getWorldData().worldGenOptions().generateStructures()) {
            return null;
        }
        ChunkPos spot = at(overworld);
        return spot == null ? null : spot.getMiddleBlockPosition(overworld.getSeaLevel());
    }

    /**
     * Its site at this spot, as worldgen lays it out there: at the chunk's corner, turned and set at its height;
     * null if none lays out.
     */
    @Nullable
    public SeireiteiPlan.Site site(ServerLevel overworld, ChunkPos spot) {
        Structure laid = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE).get(structure);
        if (laid == null) {
            return null;
        }
        ChunkGenerator generator = overworld.getChunkSource().getGenerator();
        StructureStart start = laid.generate(overworld.registryAccess(), generator, generator.getBiomeSource(),
                overworld.getChunkSource().randomState(), overworld.getStructureManager(), overworld.getSeed(), spot, 0,
                overworld, biome -> true);
        if (!start.isValid() || !(start.getPieces().get(0) instanceof PoolElementStructurePiece piece)) {
            return null;
        }
        BlockPos corner = piece.getPosition();
        return new SeireiteiPlan.Site(id, corner.getX(), corner.getZ(), template, piece.getRotation(),
                size.getX(), size.getZ(), corner.getY());
    }

    /** The stamp for it at this site, keeping its choice in this mark and telling a refusal to this line. */
    public SiteStamp stamp(SeireiteiPlan.Site site, BuildMark mark, Consumer<String> warn) {
        BoundingBox box = box(site);
        return new SiteStamp(Level.OVERWORLD, structure, called, List.of(site), size, List.of(),
                (level, part) -> placed(level, part, box, site),
                (level, bare) -> mayBuild(level, site, box, mark, warn, bare));
    }

    /** Its box at this site, turned about its corner. */
    private BoundingBox box(SeireiteiPlan.Site site) {
        BlockPos corner = new BlockPos(site.x(), site.y(), site.z());
        return BoundingBox.fromCorners(corner,
                corner.offset(new BlockPos(size.getX() - 1, size.getY() - 1, size.getZ() - 1).rotate(site.rotation())));
    }

    /** The chunks where every such house stands or is to stand in this world. */
    static List<ChunkPos> all(ServerLevel overworld) {
        return ALL.stream().map(house -> house.at(overworld)).filter(Objects::nonNull).toList();
    }

    /** The columns its land is read at: its box's corners and centre. */
    private static List<BlockPos> columns(BoundingBox box) {
        return List.of(new BlockPos(box.minX(), 0, box.minZ()), new BlockPos(box.maxX(), 0, box.minZ()),
                new BlockPos(box.minX(), 0, box.maxZ()), new BlockPos(box.maxX(), 0, box.maxZ()), box.getCenter());
    }

    /**
     * Whether it may be built over these chunks of its site still bare, none when it stands whole: not where one has
     * been lived in or the land will not hold it. The first answer is marked and kept, and a refusal logged once.
     */
    private boolean mayBuild(ServerLevel level, SeireiteiPlan.Site site, BoundingBox box, BuildMark mark,
                             Consumer<String> warn, List<? extends ChunkAccess> bare) {
        if (mark.decided()) {
            return mark.built();
        }
        long most = bare.stream().mapToLong(ChunkAccess::getInhabitedTime).max().orElse(0L);
        String why = most >= LIVED_IN_TICKS ? "players have spent " + most + " ticks near where it would stand"
                : badGround(level, site, box, bare);
        if (why != null) {
            warn.accept(String.format(Locale.ROOT, "%s was not built in chunk %s, at %d, %d: %s", called, site.chunk(),
                    site.x(), site.z(), why));
        }
        mark.decide(why == null);
        return why == null;
    }

    /**
     * Why the land at this site will not hold it, or null if it will: at its box's corners and centre in these chunks,
     * the first block down past air, logs, leaves, plants, bamboo, huge mushrooms, ice and snow must be dry and within 6 of
     * where its floor rests.
     */
    @Nullable
    private String badGround(ServerLevel level, SeireiteiPlan.Site site, BoundingBox box,
                             List<? extends ChunkAccess> bare) {
        int rests = site.y() - 1;
        int lowest = Math.max(level.getMinBuildHeight(), rests - GROUND_STEP);
        for (BlockPos column : columns(box)) {
            // Only where it is still to be built, so a part worldgen made is never read as land.
            if (bare.stream().noneMatch(chunk -> chunk.getPos().equals(new ChunkPos(column)))) {
                continue;
            }
            // A loaded chunk's heightmaps are its own, so this reads the land as it stands.
            BlockPos.MutableBlockPos at = column.mutable()
                    .setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1);
            while (at.getY() >= lowest && open(level.getBlockState(at))) {
                at.move(Direction.DOWN);
            }
            String where = " at " + column.getX() + ", " + column.getZ();
            if (at.getY() < lowest) {
                return "there is no land within " + GROUND_STEP + " blocks below the level its floor rests on" + where;
            } else if (!level.getBlockState(at).getFluidState().isEmpty()) {
                return "it would stand over water or lava" + where;
            } else if (at.getY() > rests + GROUND_STEP) {
                return "the land rises more than " + GROUND_STEP + " blocks above the level its floor rests on" + where;
            }
        }
        return null;
    }

    /**
     * Whether the walk down to the land goes on past this: air, a log, leaves or a plant a tree grows through, bamboo or
     * a huge mushroom, which stand taller than the land may rise, all dry, or ice, a lily pad or snow, which may lie over
     * water.
     */
    static boolean open(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.is(BlockTags.LOGS)
                || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(Blocks.BAMBOO) || state.is(Blocks.BAMBOO_SAPLING)
                || state.is(Blocks.MUSHROOM_STEM) || state.is(Blocks.BROWN_MUSHROOM_BLOCK)
                || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(BlockTags.ICE) || state.is(Blocks.LILY_PAD)
                || state.is(Blocks.SNOW));
    }

    /**
     * An Overworld chunk has loaded: the stamp looks at it, unless this world has none to build or chose already. The
     * load posts this on the server thread inside itself, so the plan is made in a task queued after it.
     */
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            Plan here = plan;
            if (here != null && here.level() == level) {
                here.look(event);
            } else {
                MinecraftServer server = level.getServer();
                server.tell(new TickTask(server.getTickCount(), () -> plan(level).look(event)));
            }
        }
    }

    /**
     * The further tries, one a tick, that a check asked for; once it is given up where it was to stand, it moves on, and the
     * chunks of the place it moved to are kept loaded until it is built there or given up again.
     */
    public void onServerTick(ServerTickEvent.Post event) {
        Plan here = plan;
        if (here == null || here.stamp() == null || here.mark().built()) {
            return;
        }
        if (here.mark().decided()) {
            plan = planned(here.level());
            return;
        }
        ChunkPos moved = here.mark().spot();
        if (moved != null && event.getServer().getTickCount() % SiteStamp.SWEEP_TICKS == 0) {
            look(here.level(), moved);
            // Chunks loaded already, as about a player who sees far, tell of no load.
            here.stamp().recheck(here.level(), moved);
        }
        here.stamp().onServerTick(event);
    }

    /** A world closed: the next is planned afresh. */
    public void onServerStopped(ServerStoppedEvent event) {
        plan = null;
    }

    /** This server's plan for this Overworld, made on first asking, and again for another Overworld. */
    private Plan plan(ServerLevel overworld) {
        Plan here = plan;
        if (here == null || here.level() != overworld) {
            here = planned(overworld);
            plan = here;
        }
        return here;
    }

    /** Moves each creature but its own keepers that this part of it now buries, with what it rides, out before its door. */
    private void placed(ServerLevel level, BoundingBox part, BoundingBox box, SeireiteiPlan.Site site) {
        BlockPos out = new BlockPos(site.x(), site.y(), site.z()).offset(door.rotate(site.rotation()));
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, AABB.of(box).intersect(AABB.of(part)))) {
            if (!keeps.test(living) && !living.isRemoved() && !level.noCollision(living)) {
                living.getRootVehicle().teleportTo(out.getX() + 0.5, level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, out.getX(), out.getZ()), out.getZ() + 0.5);
            }
        }
    }

    /** The plan for this Overworld, from its saved mark, moved on if it was given up, and the site where it is to stand. */
    private Plan planned(ServerLevel overworld) {
        BuildMark mark = mark(overworld);
        ChunkPos first = mark.built() || !overworld.getServer().getWorldData().worldGenOptions().generateStructures() ? null
                : spot(overworld, overworld.getChunkSource().getGeneratorState());
        if (first == null) {
            return new Plan(overworld, null, mark);
        }
        if (mark.decided() && mark.tried() < others(first).size()) {
            ChunkPos to = moveOn(overworld, mark, first);
            if (to != null) {
                BleachMod.LOGGER.info("{} is to stand in chunk {} instead", called, to);
            } else {
                BleachMod.LOGGER.warn("{} found no other place. An operator can build it with /place structure {}", called,
                        structure.location());
            }
        }
        SeireiteiPlan.Site site = mark.decided() ? null : site(overworld, at(overworld));
        return new Plan(overworld, site == null ? null : stamp(site, mark, BleachMod.LOGGER::warn), mark);
    }

    /** This server's in its Overworld: no stamp with structures off, with no ring, or once it is built or given up. */
    private record Plan(ServerLevel level, @Nullable SiteStamp stamp, BuildMark mark) {
        /** Hands this chunk's load to the stamp while it is neither built nor given up. */
        void look(ChunkEvent.Load event) {
            if (stamp != null && !mark.decided()) {
                stamp.onChunkLoad(event);
            }
        }
    }
}
