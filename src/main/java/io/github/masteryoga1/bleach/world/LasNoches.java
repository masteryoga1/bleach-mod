package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Las Noches at Hueco Mundo's centre, the structures {@code bleach:las_noches}, {@code bleach:las_noches_halls} and
 * one of each palace's id: worldgen lays its wall, dome and towers, then the halls under the dome, then the Espada's
 * palaces, from {@link HuecoMundoPlan}'s tables, in chunks made since each was added with structures on,
 * and a stamp each lays them a chunk at a time into chunks made before, or with structures off, the halls once the shell
 * stands about the chunk and a palace once the halls stand in it, or one outside the dome, where no hall comes, once the
 * shell does. A soul or creature any of them is laid over, or that
 * the shell shuts in where the halls do not yet stand, is set down outside the wall, as a Garganta sets one down, but a
 * resident a palace is laid over is discarded. An Arrancar with no spawn of its own wakes on the court's floor
 * ({@link #wakeSpot}).
 */
public final class LasNoches {
    /** Its structure, whose one piece lays the plan's shell. */
    public static final ResourceKey<Structure> STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, BleachMod.id("las_noches"));
    /** Its halls, whose one piece lays them under the dome and cuts its doors and the stair through the crown. */
    public static final ResourceKey<Structure> HALLS =
            ResourceKey.create(Registries.STRUCTURE, BleachMod.id("las_noches_halls"));
    /** The Sexta's palace, whose one piece lays it on the halls' floor between the south and west corridors. */
    public static final ResourceKey<Structure> SEXTA_PALACE =
            ResourceKey.create(Registries.STRUCTURE, BleachMod.id("sexta_palace"));
    /** The chunk they all start in, the centre's: its references reach every chunk any covers, 8 at most away. */
    public static final ChunkPos HOME = new ChunkPos(0, 0);
    /** The stamp that lays each of the shell's 256 chunks alone, once it and those beside it have loaded. */
    public static final SiteStamp STAMP = SiteStamp.chunkwise(BleachWorlds.HUECO_MUNDO, STRUCTURE,
            "Las Noches in Hueco Mundo", HOME, HuecoMundoPlan.SHELL_BOX, LasNoches::placed);
    /** The stamp that lays each of the halls' 64 chunks alone, once the shell stands in it and in the 8 beside it. */
    public static final SiteStamp HALLS_STAMP = SiteStamp.chunkwise(BleachWorlds.HUECO_MUNDO, HALLS,
            "Las Noches' halls in Hueco Mundo", HOME, HuecoMundoPlan.HALLS_BOX, LasNoches::hallsPlaced,
            LasNoches::shellAround);
    /** Each laid palace's structure, by the palace's id, which names it; a bare palace has none. */
    private static final Map<String, ResourceKey<Structure>> KEYS = HuecoMundoPlan.Palace.LAID.stream().collect(
            Collectors.toUnmodifiableMap(HuecoMundoPlan.Palace::id,
                    palace -> ResourceKey.create(Registries.STRUCTURE, BleachMod.id(palace.id()))));
    /** Each laid palace's stamp, in the table's order: each lays every chunk of it alone, once {@link #mayLay} lets it. */
    private static final List<SiteStamp> PALACE_STAMPS = HuecoMundoPlan.Palace.LAID.stream()
            .map(palace -> SiteStamp.chunkwise(BleachWorlds.HUECO_MUNDO, key(palace), palace.name() + " in Las Noches",
                    HOME, palace.ground(), LasNoches::palacePlaced, (level, bare) -> mayLay(level, bare, palace)))
            .toList();
    /** Where an Arrancar wakes inside, in this order: the court's floor in the centre's chunk, about the tower's foot. */
    public static final List<Vec3> WAKE_SPOTS = List.of(new Vec3(12.5, HuecoMundoPlan.LEVEL_Y, 12.5),
            new Vec3(0.5, HuecoMundoPlan.LEVEL_Y, 12.5), new Vec3(12.5, HuecoMundoPlan.LEVEL_Y, 0.5));
    /** How many ticks a soul in {@link #JOINED} waits for the chunks under it to load before it is let be. */
    private static final int JOIN_WAIT = 600;
    /**
     * Souls that joined in the shell's box or under it, each with the ticks it may wait: over an unloaded chunk nothing reads
     * as solid, so one is judged only once every chunk under it is. Server thread only.
     */
    private static final Map<LivingEntity, Integer> JOINED = new HashMap<>();

    private LasNoches() {
    }

    /**
     * Lays a chunk of the shell, then of the halls, then of the palaces, once it and the chunks beside it have loaded (see
     * {@link SiteStamp}).
     */
    public static void onChunkLoad(ChunkEvent.Load event) {
        STAMP.onChunkLoad(event);
        HALLS_STAMP.onChunkLoad(event);
        PALACE_STAMPS.forEach(stamp -> stamp.onChunkLoad(event));
    }

    /** The further tries the stamps' checks asked for, and the souls that joined whose chunks have loaded. */
    public static void onServerTick(ServerTickEvent.Post event) {
        STAMP.onServerTick(event);
        HALLS_STAMP.onServerTick(event);
        PALACE_STAMPS.forEach(stamp -> stamp.onServerTick(event));
        MinecraftServer server = event.getServer();
        List<LivingEntity> due = new ArrayList<>();
        for (Iterator<Map.Entry<LivingEntity, Integer>> each = JOINED.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<LivingEntity, Integer> joined = each.next();
            LivingEntity living = joined.getKey();
            if (living.isRemoved() || living.level().getServer() != server
                    || living.level().dimension() != BleachWorlds.HUECO_MUNDO || joined.getValue() <= 0) {
                each.remove();
            } else if (GateHouses.loadedUnder((ServerLevel) living.level(), living)) {
                each.remove();
                due.add(living);
            } else {
                joined.setValue(joined.getValue() - 1);
            }
        }
        due.forEach(living -> free((ServerLevel) living.level(), living, true));
    }

    /**
     * A soul or creature joining in the shell's box or in the crust under it, as one saved there before a lay, is judged at
     * the end of a tick once the chunks under it have loaded, and freed if buried or still shut in. Elsewhere it costs a few
     * comparisons.
     */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity living && event.getLevel() instanceof ServerLevel level
                && level.dimension() == BleachWorlds.HUECO_MUNDO
                && AABB.of(HuecoMundoPlan.SHELL_BOX).expandTowards(0.0, HuecoMundoPlan.CAVERN_CEILING_Y
                - HuecoMundoPlan.LEVEL_Y, 0.0).intersects(living.getBoundingBox())) {
            JOINED.put(living, JOIN_WAIT);
        }
    }

    /**
     * A chunk's part of the shell the stamp has just laid: every soul or creature in its column it buries or shuts in is
     * moved, and the halls and the palaces about the chunk are checked again, as the halls and a palace outside the dome
     * wait for the shell; one inside still asks the halls.
     */
    private static void placed(ServerLevel level, BoundingBox part) {
        level.getEntitiesOfClass(LivingEntity.class, AABB.of(part)).forEach(living -> free(level, living, true));
        ChunkPos laid = new ChunkPos(part.minX() >> 4, part.minZ() >> 4);
        HALLS_STAMP.recheck(level, laid);
        PALACE_STAMPS.forEach(stamp -> stamp.recheck(level, laid));
    }

    /**
     * A chunk's part of the halls their stamp has just laid, which opens it: every soul or creature they bury is moved, and
     * each palace about the chunk is checked again, as those inside wait for the halls; the check comes once the reference is
     * set.
     */
    private static void hallsPlaced(ServerLevel level, BoundingBox part) {
        level.getEntitiesOfClass(LivingEntity.class, AABB.of(part)).forEach(living -> free(level, living, false));
        // H3's halls stand only in (-1, 3), so this nudge lays the laboratory's south wall there and nothing in (-2, 2).
        PALACE_STAMPS.forEach(stamp -> stamp.recheck(level, new ChunkPos(part.minX() >> 4, part.minZ() >> 4)));
    }

    /**
     * A chunk's part of a palace its stamp has just laid, on the floor, under it, on the dome or outside it: each soul or
     * creature it buries is moved, but a resident is discarded, as one set down outside the wall would stand there for
     * good, still counted against the residents' cap; never saved, it comes again as residents do.
     */
    private static void palacePlaced(ServerLevel level, BoundingBox part) {
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, AABB.of(part))) {
            if (living instanceof ArrancarNpc npc && npc.isResident() && buried(level, npc.getBoundingBox())) {
                npc.discard();
            } else {
                free(level, living, false);
            }
        }
    }

    /** Whether the shell stands, by its reference, in each chunk bare of the halls and in the 8 beside it, all loaded. */
    private static boolean shellAround(ServerLevel level, List<? extends ChunkAccess> bare) {
        Structure shell = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(STRUCTURE);
        return shell != null && bare.stream().allMatch(chunk -> ChunkPos.rangeClosed(chunk.getPos(), 1).allMatch(pos -> {
            ChunkAccess beside = level.getChunkSource().getChunkNow(pos.x, pos.z);
            return beside != null && beside.getReferencesForStructure(shell).contains(HOME.toLong());
        }));
    }

    /**
     * Whether this cell is air the shell still shuts in, so that a soul there could leave only by digging: under the dome
     * or in the fifth tower's room, in a chunk whose halls are not laid yet. The chunk is loaded first if it is not.
     */
    public static boolean shutIn(ServerLevel level, int x, int y, int z) {
        if (!HuecoMundoPlan.enclosed(x, y, z)) {
            return false;
        }
        return !hallsStand(level, level.getChunk(x >> 4, z >> 4));
    }

    /** Whether the halls stand in this chunk, by its reference to them; never where their structure is missing. */
    public static boolean hallsStand(ServerLevel level, ChunkAccess chunk) {
        return marked(level, chunk, HALLS);
    }

    /** Whether this chunk holds this structure's reference from the centre's; never where the structure is missing. */
    private static boolean marked(ServerLevel level, ChunkAccess chunk, @Nullable ResourceKey<Structure> key) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(key);
        return structure != null && chunk.getReferencesForStructure(structure).contains(HOME.toLong());
    }

    /** Whether what this palace waits for stands in this chunk: the halls, or for one outside the dome the shell. */
    private static boolean groundStands(HuecoMundoPlan.Palace row, ServerLevel level, ChunkAccess chunk) {
        return marked(level, chunk, row.offTheHalls() ? STRUCTURE : HALLS);
    }

    /**
     * Whether this palace stands in this chunk: by its reference to it, never where its structure is missing; a bare
     * one, which lays nothing, wherever the halls stand, or outside the dome the shell.
     */
    public static boolean stands(HuecoMundoPlan.Palace row, ServerLevel level, ChunkAccess chunk) {
        return row.bare() ? groundStands(row, level, chunk) : marked(level, chunk, key(row));
    }

    /**
     * This palace's structure, named by its id ({@link #SEXTA_PALACE} for the Sexta's), or null for a bare one or one the
     * table lacks.
     */
    @Nullable
    public static ResourceKey<Structure> key(HuecoMundoPlan.Palace palace) {
        return KEYS.get(palace.id());
    }

    /** This palace's stamp, found by its id; a bare one, or one the table lacks, has none. */
    public static SiteStamp stamp(HuecoMundoPlan.Palace palace) {
        int row = HuecoMundoPlan.Palace.LAID.stream().map(HuecoMundoPlan.Palace::id).toList().indexOf(palace.id());
        if (row < 0) {
            throw new IllegalArgumentException("No stamp for " + palace.id());
        }
        return PALACE_STAMPS.get(row);
    }

    /**
     * Whether this palace's stamp may lay these chunks: once the halls stand in each, or outside the dome the shell, and
     * while stamp_in_old_worlds is on.
     */
    public static boolean mayLay(ServerLevel level, List<? extends ChunkAccess> bare, HuecoMundoPlan.Palace palace) {
        return BleachConfig.get(BleachConfig.ESPADA_STAMP_IN_OLD_WORLDS)
                && bare.stream().allMatch(chunk -> groundStands(palace, level, chunk));
    }

    /**
     * Where a soul wakes inside the dome: the shell in the centre's chunk and the 8 beside it, then the halls in the
     * centre's chunk, laid now where they are not yet, then the first wake spot where a soul can stand on the floor under
     * the dome; null if none will hold it.
     */
    @Nullable
    public static Vec3 wakeSpot(Entity soul, ServerLevel level) {
        ChunkPos.rangeClosed(HOME, 1).forEach(pos -> STAMP.layNow(level, pos));
        HALLS_STAMP.layNow(level, HOME);
        for (Vec3 spot : WAKE_SPOTS) {
            Vec3 landed = SafeLanding.landingSpot(soul, level, spot);
            // Through a floor dug out, it would drop into the Forest of Menos.
            if (landed != null && HuecoMundoPlan.enclosed(Mth.floor(landed.x), Mth.floor(landed.y), Mth.floor(landed.z))) {
                return landed;
            }
        }
        return null;
    }

    /**
     * If the shell's, the halls' or a palace's blocks bury this soul or creature, or it stands where the shell still
     * shuts it in and {@code shutInToo}, moves it with what it rides to where a Garganta from there sets one down, past the
     * wall on its bearing, else to the top of its own column.
     */
    private static void free(ServerLevel level, LivingEntity living, boolean shutInToo) {
        BlockPos feet = living.blockPosition();
        if (living.isRemoved() || living.level() != level || living.isSpectator()
                || !(buried(level, living.getBoundingBox())
                        || shutInToo && shutIn(level, feet.getX(), feet.getY(), feet.getZ()))) {
            return;
        }
        // A rider moved alone is set back on its seat by its vehicle's next tick, so the whole stack goes.
        Entity moved = living.getRootVehicle();
        AABB body = moved.getBoundingBox();
        for (Entity rider : moved.getIndirectPassengers()) {
            body = body.minmax(rider.getBoundingBox());
        }
        Vec3 at = moved.position();
        // The one place the stamps may load a chunk: the landing's, at r 136, made first if it never was.
        Vec3 to = TravelEvents.huecoMundoLanding(moved, level, at.x, at.z);
        if (to == null || !level.noBlockCollision(moved, body.move(to.subtract(at)))) {
            // The open sky over the wall, a tower or the dome, which the shell always leaves: over the highest column
            // the stack covers, then raised until no block holds it.
            int top = level.getMinBuildHeight();
            for (int x = Mth.floor(body.minX); x <= Mth.floor(body.maxX); x++) {
                for (int z = Mth.floor(body.minZ); z <= Mth.floor(body.maxZ); z++) {
                    top = Math.max(top, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
                }
            }
            to = new Vec3(at.x, top, at.z);
            while (to.y < level.getMaxBuildHeight() && !level.noBlockCollision(moved, body.move(to.subtract(at)))) {
                to = to.add(0.0, 1.0, 0.0);
            }
        }
        moved.teleportTo(to.x, to.y, to.z);
    }

    /**
     * Whether this box reaches into a block the shell, the halls or a palace laid that still stands: a body on a step, a
     * seat or the dais's slab is not buried by it, and the ground or a dug hole buries no one.
     */
    private static boolean buried(ServerLevel level, AABB box) {
        AABB inner = box.deflate(1.0E-7);
        for (BlockPos cell : BlockPos.betweenClosed(Mth.floor(inner.minX), Mth.floor(inner.minY), Mth.floor(inner.minZ),
                Mth.floor(inner.maxX), Mth.floor(inner.maxY), Mth.floor(inner.maxZ))) {
            HuecoMundoPlan.Hall hall = HuecoMundoPlan.hallsAt(cell.getX(), cell.getY(), cell.getZ());
            if (HuecoMundoPlan.shellAt(cell.getX(), cell.getY(), cell.getZ()) == null
                    && (hall == null || hall == HuecoMundoPlan.Hall.CUT)
                    && HuecoMundoPlan.Palace.laidAt(cell.getX(), cell.getY(), cell.getZ()) == null) {
                continue;
            }
            for (AABB part : level.getBlockState(cell).getCollisionShape(level, cell).toAabbs()) {
                if (part.move(cell).intersects(inner)) {
                    return true;
                }
            }
        }
        return false;
    }
}
