package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Gotei 13's barracks, {@code bleach:seireitei_barracks}, in chunks made before them: a compound, or the rest of one
 * that worldgen laid in part, is stamped once its chunks and those beside them are loaded, and whoever it buries is moved
 * out. Unlike the Academy or a gate house it is never laid over anything of a player's: the lawn it would stand on must be
 * as the world made it (see {@link #mayBuild}). A world made with structures off has none.
 */
public final class BarracksSite {
    public static final ResourceKey<Structure> STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, BleachMod.id("seireitei_barracks"));
    /**
     * Two blocks in each chunk of a compound, before its turn, the same in all thirteen: a gate post and the banner on it
     * either side of the gate, and behind the hall a quarter's corner post and the tile that caps the wall's corner.
     */
    public static final List<SiteStamp.Marker> MARKERS = List.of(
            post(13, 1, 1), marker(13, 2, 0, ModBlocks.DIVISION_BANNER),
            post(18, 1, 1), marker(18, 2, 0, ModBlocks.DIVISION_BANNER),
            post(2, 1, 25), marker(0, 4, 31, ModBlocks.ROOF_TILES),
            post(29, 1, 29), marker(31, 4, 31, ModBlocks.ROOF_TILES));
    /** The compounds the log has said were not laid, since this world was opened. Server thread only. */
    private static final Set<SeireiteiPlan.Site> TOLD = new HashSet<>();
    /** A stamp for each compound, in the divisions' order. */
    public static final List<SiteStamp> STAMPS = SeireiteiPlan.sites("barracks").stream().map(BarracksSite::stamp).toList();

    private BarracksSite() {
    }

    private static SiteStamp.Marker marker(int x, int y, int z, Supplier<? extends Block> block) {
        return new SiteStamp.Marker(new BlockPos(x, y, z), block);
    }

    /** A gate's or a quarter's post of stripped dark oak. */
    private static SiteStamp.Marker post(int x, int y, int z) {
        return marker(x, y, z, () -> Blocks.STRIPPED_DARK_OAK_LOG);
    }

    /** The stamp for one compound, 10 high, on the lawn. */
    private static SiteStamp stamp(SeireiteiPlan.Site site) {
        return new SiteStamp(BleachWorlds.SOUL_SOCIETY, STRUCTURE, "The compound " + site.template(), List.of(site),
                new Vec3i(site.width(), 10, site.depth()), MARKERS, BarracksSite::placed,
                (level, bare) -> mayBuild(level, site, bare, TOLD, BleachMod.LOGGER::warn));
    }

    /** A compound's box, as worldgen lays it on the lawn. */
    public static BoundingBox box(SiteStamp stamp) {
        return stamp.box(0, SeireiteiPlan.PLATEAU_Y);
    }

    /**
     * A chunk of a compound, or one beside it, has loaded: see {@link SiteStamp#onChunkLoad}. Nothing else has a compound
     * looked at, so one held back is looked at again whenever its chunks load.
     */
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && structures(level.getServer())) {
            STAMPS.forEach(stamp -> stamp.onChunkLoad(event));
        }
    }

    /** The further tries, one a tick, that a stamp's check asked for. */
    public static void onServerTick(ServerTickEvent.Post event) {
        if (structures(event.getServer())) {
            STAMPS.forEach(stamp -> stamp.onServerTick(event));
        }
    }

    /** Whether this world was made with structures on. A stamp does not ask, as Soul Society needs its gates either way. */
    private static boolean structures(MinecraftServer server) {
        return server.getWorldData().worldGenOptions().generateStructures();
    }

    /** A world closed: the log says afresh in the next what was not laid. */
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
    }

    /**
     * A soul that logged out where a compound was laid while it was away is moved out of its blocks as it comes back; where
     * none stands it is let be, though it left crouched under a roof of its own. The chunks about it are loaded first: in
     * one that is not, nothing reads as solid, nor as ground to set it on.
     */
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer soul) || soul.isSpectator()
                || soul.level().dimension() != BleachWorlds.SOUL_SOCIETY) {
            return;
        }
        for (SiteStamp stamp : STAMPS) {
            BoundingBox box = box(stamp);
            SeireiteiPlan.Site site = stamp.sites().get(0);
            if (AABB.of(box).intersects(soul.getBoundingBox())) {
                ServerLevel level = soul.serverLevel();
                stamp.covered(0).forEach(pos -> level.getChunk(pos.x, pos.z));
                if (stamp.stands(level, 0, new BlockPos(site.x(), box.minY(), site.z()))) {
                    ChunkPos.rangeClosed(soul.chunkPosition(), 1).forEach(pos -> level.getChunk(pos.x, pos.z));
                    AcademySite.moveOut(level, soul, box);
                }
            }
        }
    }

    /** Moves each soul or creature a compound now buries in this part out past its nearer north or south side. */
    private static void placed(ServerLevel level, BoundingBox part) {
        STAMPS.stream().map(BarracksSite::box).filter(part::intersects).forEach(compound ->
                level.getEntitiesOfClass(LivingEntity.class, AABB.of(part).intersect(AABB.of(compound)))
                        .forEach(living -> AcademySite.moveOut(level, living, compound)));
    }

    /**
     * Whether this compound may be laid over these chunks of it still bare: only where nothing is {@link #inTheWay}. The
     * ground itself is the answer, with no mark kept, as time spent near it, the shop's rule, would count whoever has walked
     * through Seireitei. A no is told to this line the first time, and noted among those told. Public for game tests.
     */
    public static boolean mayBuild(ServerLevel level, SeireiteiPlan.Site site, List<? extends ChunkAccess> bare,
                                   Set<SeireiteiPlan.Site> told, Consumer<String> warn) {
        String why = inTheWay(level, site, bare);
        if (why != null && told.add(site)) {
            warn.accept(String.format(Locale.ROOT, "The compound %s was not laid at %d, %d, as its lawn is not as the world"
                    + " made it: %s. It is looked at again whenever its chunks load; an operator in Soul Society can lay it"
                    + " over what is there with /place structure %s %d ~ %d", site.template(), site.x(), site.z(), why,
                    STRUCTURE.location(), site.x(), site.z()));
        }
        return why == null;
    }

    /**
     * What keeps a compound off these bare chunks of it, and where, or null if nothing does: a block on the lawn, or changed
     * turf ({@link #changed}), in their columns or the four about them that the plan keeps for it, so that no wall rises
     * against a player's door or bed; or, in their own columns, a thing somebody has set down ({@link #setDown}). The
     * columns of its other chunks, where its own walls stand, are passed over.
     */
    @Nullable
    private static String inTheWay(ServerLevel level, SeireiteiPlan.Site site, List<? extends ChunkAccess> bare) {
        BoundingBox own = site.footprint();
        Set<ChunkPos> lawn = bare.stream().map(ChunkAccess::getPos).collect(Collectors.toSet());
        for (ChunkPos pos : lawn) {
            int margin = SeireiteiPlan.SITE_MARGIN;
            for (int x = pos.getMinBlockX() - margin; x <= pos.getMaxBlockX() + margin; x++) {
                for (int z = pos.getMinBlockZ() - margin; z <= pos.getMaxBlockZ() + margin; z++) {
                    if (own.isInside(x, own.minY(), z) && !lawn.contains(new ChunkPos(x >> 4, z >> 4))) {
                        continue;
                    }
                    BlockPos at = changed(level, x, z);
                    if (at != null) {
                        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()) + " is at "
                                + at.toShortString();
                    }
                }
            }
            AABB columns = new AABB(pos.getMinBlockX(), SeireiteiPlan.PLATEAU_Y, pos.getMinBlockZ(),
                    pos.getMaxBlockX() + 1, level.getMaxBuildHeight(), pos.getMaxBlockZ() + 1);
            List<Entity> things = level.getEntitiesOfClass(Entity.class, columns, BarracksSite::setDown);
            if (!things.isEmpty()) {
                return EntityType.getKey(things.get(0).getType()) + " is at "
                        + things.get(0).blockPosition().toShortString();
            }
        }
        return null;
    }

    /**
     * Where this column is not as the world made it, or null if it is: turf at the lawn's height, or the paving of a gate's
     * path where the plan lays one, and over it, up to the sky, nothing but what {@link #grows} there.
     */
    @Nullable
    private static BlockPos changed(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos at =
                new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        for (; at.getY() >= SeireiteiPlan.PLATEAU_Y; at.move(Direction.DOWN)) {
            if (!grows(level.getBlockState(at))) {
                return at.immutable();
            }
        }
        BlockState turf = level.getBlockState(at.setY(SeireiteiPlan.PLATEAU_Y - 1));
        return turf.is(Blocks.GRASS_BLOCK) || turf.is(Blocks.STONE_BRICKS)
                && SeireiteiPlan.street(x, z) == SeireiteiPlan.Street.PAVING ? null : at.immutable();
    }

    /**
     * What a compound may be laid over: air, snow, grass, ferns and flowers, or the footing of a soul that walks the air,
     * which fades. A sapling, a crop or a mushroom is something planted, and keeps it off as a wall would.
     */
    private static boolean grows(BlockState state) {
        return state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.TALL_FLOWERS) || state.is(ModBlocks.REISHI_FOOTING.get());
    }

    /**
     * Whether somebody has set this down: a frame on the grass, a boat or a cart, with what it holds, an armour stand or a
     * dummy. Creatures, a named pet too, and souls are moved out instead, and a dropped item floats up through a floor.
     */
    private static boolean setDown(Entity entity) {
        return entity instanceof BlockAttachedEntity || entity instanceof VehicleEntity
                || entity instanceof LivingEntity && !(entity instanceof Mob) && !(entity instanceof Player);
    }
}
