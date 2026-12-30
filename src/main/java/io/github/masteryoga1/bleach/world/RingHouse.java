package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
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
 * there or the land will not hold it, when it is given up and logged once.
 */
public final class RingHouse {
    /**
     * A chunk players have spent this long near in all, by the game's own count of ticks with a player within 128 blocks
     * of it over every visit, has been lived in, and the stamp builds nothing over it: a minute.
     */
    public static final long LIVED_IN_TICKS = 1200L;
    /** How far the land under a stamped house may lie below or above the level its floor rests on. */
    private static final int GROUND_STEP = 6;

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
        ChunkPos spot = spot(overworld, overworld.getChunkSource().getGeneratorState());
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
        BlockPos corner = new BlockPos(site.x(), site.y(), site.z());
        BoundingBox box = BoundingBox.fromCorners(corner,
                corner.offset(new BlockPos(size.getX() - 1, size.getY() - 1, size.getZ() - 1).rotate(site.rotation())));
        return new SiteStamp(Level.OVERWORLD, structure, called, List.of(site), size, List.of(),
                (level, part) -> placed(level, part, box, site),
                (level, bare) -> mayBuild(level, site, box, mark, warn, bare));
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
            warn.accept(String.format(Locale.ROOT, "%s was not built in chunk %s, at %d, %d: %s. An operator"
                    + " can build it with /place structure %s %d ~ %d, here or at another chunk", called, site.chunk(),
                    site.x(), site.z(), why, structure.location(), site.x(), site.z()));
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
        for (BlockPos column : List.of(new BlockPos(box.minX(), 0, box.minZ()), new BlockPos(box.maxX(), 0, box.minZ()),
                new BlockPos(box.minX(), 0, box.maxZ()), new BlockPos(box.maxX(), 0, box.maxZ()), box.getCenter())) {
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

    /** The further tries, one a tick, that a check asked for. */
    public void onServerTick(ServerTickEvent.Post event) {
        Plan here = plan;
        if (here != null && here.stamp() != null && !here.mark().decided()) {
            here.stamp().onServerTick(event);
        }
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

    /** The plan for this Overworld, from its saved mark, its ring's spot and the site there. */
    private Plan planned(ServerLevel overworld) {
        BuildMark mark = mark(overworld);
        if (mark.decided() || !overworld.getServer().getWorldData().worldGenOptions().generateStructures()) {
            return new Plan(overworld, null, mark);
        }
        ChunkPos spot = spot(overworld, overworld.getChunkSource().getGeneratorState());
        SeireiteiPlan.Site site = spot == null ? null : site(overworld, spot);
        return new Plan(overworld, site == null ? null : stamp(site, mark, BleachMod.LOGGER::warn), mark);
    }

    /** This server's in its Overworld: no stamp with structures off, with no ring, or once its choice is made. */
    private record Plan(ServerLevel level, @Nullable SiteStamp stamp, BuildMark mark) {
        /** Hands this chunk's load to the stamp while it is neither built nor given up. */
        void look(ChunkEvent.Load event) {
            if (stamp != null && !mark.decided()) {
                stamp.onChunkLoad(event);
            }
        }
    }
}
