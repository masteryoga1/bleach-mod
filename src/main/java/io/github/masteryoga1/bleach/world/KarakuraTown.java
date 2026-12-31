package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.world.gen.Brush;
import io.github.masteryoga1.bleach.world.gen.Karakura;
import io.github.masteryoga1.bleach.world.gen.KarakuraGround;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Karakura Town in the Overworld: one in each world made with structures on, new or played before, near the Urahara Shop, on
 * land no player has lived on ({@link KarakuraSearch}). Once its spot is known, each chunk of it is levelled and built the
 * first time it and those beside it are loaded, one a tick, and never again, so what players change there stays.
 */
public final class KarakuraTown {
    /** What a chunk of it is marked with once it is built, so that a later town can tell the chunks this one laid. */
    public static final int PLAN = 1;
    /** How far off a monster may still shoot at the town. */
    private static final int SHOT = 48;
    /** This server's: its Overworld, the search while it runs, and the chunks not known to be built. */
    @Nullable
    private static ServerLevel here;
    @Nullable
    private static KarakuraSearch search;
    @Nullable
    private static List<ChunkPos> left;
    /** The chunks whose light a lay has changed, each with the server's tick by which it has settled and is told of. */
    private static final Map<ChunkPos, Integer> RELIT = new HashMap<>();
    private static final int LIGHT_SETTLES = 20;

    private KarakuraTown() {
    }

    /** Its north-west corner in this world, at the lowest block over its streets, or null while there is none. */
    @Nullable
    public static BlockPos corner(ServerLevel overworld) {
        return KarakuraMark.get(overworld).corner();
    }

    /** The crossing of the avenue and the bridge's street, in the town's middle, or null while there is no town. */
    @Nullable
    public static BlockPos middle(MinecraftServer server) {
        BlockPos corner = corner(server.overworld());
        return corner == null ? null : corner.offset(KarakuraPlan.AVENUE + 5, 0, KarakuraPlan.MAIN_FROM + 4);
    }

    /** Where this place of the town's own terms lies in this world, or null while there is no town. */
    @Nullable
    public static BlockPos at(ServerLevel overworld, BlockPos place) {
        BlockPos corner = corner(overworld);
        return corner == null ? null : corner.offset(place);
    }

    /** Whether this block of this world lies in the town, its margin left out, no further than a cellar below its streets. */
    public static boolean contains(Level level, BlockPos at) {
        if (level.dimension() != Level.OVERWORLD || !(level instanceof ServerLevel overworld)) {
            return false;
        }
        BlockPos corner = corner(overworld);
        return corner != null && KarakuraPlan.inTown(at.getX() - corner.getX(), at.getZ() - corner.getZ())
                && at.getY() >= corner.getY() + KarakuraPlan.BOTTOM;
    }

    /** Whether this chunk lies in the town of this world or fewer than so many chunks from it. */
    static boolean near(ServerLevel overworld, ChunkPos chunk, int apart) {
        BlockPos corner = corner(overworld);
        if (corner == null) {
            return false;
        }
        int half = KarakuraPlan.CHUNKS / 2;
        return new ChunkPos((corner.getX() >> 4) + half, (corner.getZ() >> 4) + half).getChessboardDistance(chunk) < half + apart;
    }

    /** Sets the town down with its corner here, for a command or a test: its chunks are built as they load. None with null. */
    public static void found(ServerLevel overworld, @Nullable BlockPos corner) {
        KarakuraMark.get(overworld).decide(corner);
        search = null;
        left = null;
    }

    /** The corner of a town whose middle would lie about here. */
    public static BlockPos about(BlockPos here) {
        ChunkPos chunk = new ChunkPos(here);
        return new ChunkPos(chunk.x - KarakuraPlan.CHUNKS / 2, chunk.z - KarakuraPlan.CHUNKS / 2).getBlockAt(0, here.getY(), 0);
    }

    /** Whether land for it is still being looked for. */
    public static boolean seeking() {
        return search != null;
    }

    /** Takes this player to the crossing in its middle. */
    public static boolean take(ServerPlayer player) {
        BlockPos middle = middle(player.server);
        return middle != null && player.teleportTo(player.server.overworld(), middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot());
    }

    // ---- Each tick ----

    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        if (here != overworld) {
            onServerStopped(null);
            here = overworld;
        }
        if (event.getServer() instanceof GameTestServer) {
            return;
        }
        KarakuraMark mark = KarakuraMark.get(overworld);
        if (mark.corner() != null) {
            build(overworld, mark.corner());
            light(overworld);
        } else if (!mark.decided() && BleachConfig.get(BleachConfig.KARAKURA_TOWN)
                && event.getServer().getWorldData().worldGenOptions().generateStructures()
                && !(overworld.getChunkSource().getGenerator() instanceof FlatLevelSource)) {
            seek(overworld, mark);
        }
    }

    /** A world closed: the next is asked afresh. */
    public static void onServerStopped(@Nullable ServerStoppedEvent event) {
        here = null;
        search = null;
        left = null;
        RELIT.clear();
    }

    private static void seek(ServerLevel overworld, KarakuraMark mark) {
        if (search == null) {
            ChunkPos shop = UraharaShop.HOUSE.at(overworld);
            search = new KarakuraSearch(overworld, shop != null ? shop : new ChunkPos(overworld.getSharedSpawnPos()),
                    RingHouse.all(overworld));
        }
        BlockPos corner = search.tick();
        if (corner != null) {
            BleachMod.LOGGER.info("Karakura Town is to stand at {}", corner.toShortString());
            found(overworld, corner);
        } else if (search.failed()) {
            BleachMod.LOGGER.warn("Karakura Town found no land. An operator can build it with /bleach karakura build");
            mark.decide(null);
            search = null;
        }
    }

    /** Builds one chunk of it that waits and is loaded, with those beside it and the creatures saved in it. Public for tests. */
    public static void build(ServerLevel overworld, BlockPos corner) {
        if (left == null) {
            left = new ArrayList<>(KarakuraPlan.chunks(corner));
        }
        for (Iterator<ChunkPos> each = left.iterator(); each.hasNext(); ) {
            ChunkPos pos = each.next();
            LevelChunk chunk = overworld.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) {
                continue;
            }
            if (chunk.getExistingData(SoulAttachments.KARAKURA).orElse(0) > 0) {
                each.remove();
            } else if (overworld.areEntitiesLoaded(pos.toLong()) && ChunkPos.rangeClosed(pos, 1)
                    .allMatch(beside -> overworld.getChunkSource().getChunkNow(beside.x, beside.z) != null)) {
                lay(overworld, chunk, corner);
                each.remove();
                return;
            }
        }
    }

    /**
     * Tells whoever sees a chunk how it is lit now, once no chunk beside it was built for a while: of one not yet ticking,
     * as at the edge of sight, the game itself sends no change of light.
     */
    private static void light(ServerLevel overworld) {
        int now = overworld.getServer().getTickCount();
        RELIT.entrySet().removeIf(each -> {
            if (each.getValue() > now) {
                return false;
            }
            List<ServerPlayer> near = overworld.getChunkSource().chunkMap.getPlayers(each.getKey(), false);
            if (!near.isEmpty()) {
                ClientboundLightUpdatePacket lit = new ClientboundLightUpdatePacket(each.getKey(), overworld.getLightEngine(), null, null);
                near.forEach(player -> player.connection.send(lit));
            }
            return true;
        });
    }

    /** Levels and builds this chunk of the town with its corner here, marks it, and lifts whoever it buried. Public for tests. */
    public static void lay(ServerLevel overworld, LevelChunk chunk, BlockPos corner) {
        ChunkPos pos = chunk.getPos();
        KarakuraGround.level(overworld, pos, corner);
        Karakura.draw(overworld, pos, corner);
        join(overworld, pos, corner);
        chunk.setData(SoulAttachments.KARAKURA, PLAN);
        chunk.setUnsaved(true);
        int settled = overworld.getServer().getTickCount() + LIGHT_SETTLES;
        ChunkPos.rangeClosed(pos, 1).forEach(lit -> RELIT.put(lit, settled));
        AABB column = new AABB(pos.getMinBlockX(), overworld.getMinBuildHeight(), pos.getMinBlockZ(),
                pos.getMaxBlockX() + 1.0, overworld.getMaxBuildHeight(), pos.getMaxBlockZ() + 1.0);
        for (LivingEntity living : overworld.getEntitiesOfClass(LivingEntity.class, column,
                living -> living.getY() > corner.getY() + 2 * KarakuraPlan.BOTTOM)) {
            if (!overworld.noCollision(living)) {
                BlockPos out = outdoors(overworld, pos, corner, living.blockPosition());
                living.getRootVehicle().teleportTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5);
            }
        }
    }

    /** The open ground of this chunk nearest to this place, or the roof over it where the chunk has none. */
    private static BlockPos outdoors(ServerLevel overworld, ChunkPos chunk, BlockPos corner, BlockPos from) {
        BlockPos best = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, from);
        double nearest = Double.MAX_VALUE;
        for (BlockPos column : BlockPos.betweenClosed(chunk.getBlockAt(0, 0, 0), chunk.getBlockAt(15, 0, 15))) {
            BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            double far = column.distToCenterSqr(from.getX() + 0.5, 0.5, from.getZ() + 0.5);
            if (top.getY() <= corner.getY() + 1 && far < nearest && overworld.getFluidState(top.below()).isEmpty()) {
                best = top;
                nearest = far;
            }
        }
        return best;
    }

    /** Has the panes, stairs and walls at the edges of the chunks beside this one take note of it, where they were built before. */
    private static void join(ServerLevel overworld, ChunkPos pos, BlockPos corner) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            LevelChunk beside = overworld.getChunkSource().getChunkNow(pos.x + side.getStepX(), pos.z + side.getStepZ());
            if (beside == null || beside.getExistingData(SoulAttachments.KARAKURA).orElse(0) == 0) {
                continue;
            }
            for (int along = 0; along < 16; along++) {
                int x = side.getAxis() == Direction.Axis.X ? (side.getStepX() > 0 ? pos.getMaxBlockX() + 1 : pos.getMinBlockX() - 1)
                        : pos.getMinBlockX() + along;
                int z = side.getAxis() == Direction.Axis.Z ? (side.getStepZ() > 0 ? pos.getMaxBlockZ() + 1 : pos.getMinBlockZ() - 1)
                        : pos.getMinBlockZ() + along;
                for (int y = KarakuraPlan.BOTTOM; y <= KarakuraPlan.TOP; y++) {
                    Brush.shape(overworld, at.set(x, corner.getY() + y, z));
                }
            }
        }
    }

    /** The monsters of the night keep out of its lit streets; Hollows do not. */
    public static void onSpawnCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity() instanceof Enemy
                && !EntityType.getKey(event.getEntity().getType()).getNamespace().equals(BleachMod.MODID)
                && contains(event.getLevel().getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /** No monster breaks the town, a Hollow's Cero no more than a creeper, nor shoots it to pieces from beside it. */
    public static void onGrief(EntityMobGriefingEvent event) {
        if (event.getEntity() instanceof Enemy && event.getEntity().level() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            BlockPos corner = corner(level), at = event.getEntity().blockPosition();
            if (corner != null && KarakuraPlan.out(at.getX() - corner.getX(), at.getZ() - corner.getZ()) <= SHOT) {
                event.setCanGrief(false);
            }
        }
    }
}
