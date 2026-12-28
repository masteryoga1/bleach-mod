package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HellButterfly;
import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Hell Butterflies the Gotei 13 keeps in Seireitei: about each soul there that sees spirits, one more is let out a
 * second, a little way off under the open sky, until {@code [soul_society] hell_butterflies} are about it. None is ever
 * written: each goes once no such soul is near ({@link HellButterfly}), and more come where one is.
 */
public final class HellButterflies {
    private static final int LOOK_TICKS = 20;
    /** How far across from the soul one comes out: too far to be seen coming, near enough to be seen soon. */
    public static final double NEAREST = 20.0;
    public static final double FURTHEST = 40.0;
    /** How far over or under the soul's feet the place may lie, so none come out on the hill over the cavern in it. */
    public static final double LEVEL = 24.0;
    /** How high over the ground or roof one comes out. */
    private static final double HEIGHT = 1.5;
    /** Short of the Seireiheki, whose top is no place for one. */
    private static final double RADIUS = SeireiteiPlan.SEIREITEI_RADIUS - 4.0;
    /** The places drawn in one look. */
    private static final int TRIES = 6;

    private HellButterflies() {
    }

    /** Takes a look about each soul in Seireitei that sees spirits, once a second. */
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(BleachWorlds.SOUL_SOCIETY);
        if (level != null && event.getServer().getTickCount() % LOOK_TICKS == 0) {
            HellButterfly.souls(level)
                    .filter(soul -> SeireiteiPlan.radius(soul.getBlockX(), soul.getBlockZ()) < SeireiteiPlan.SEIREITEI_RADIUS)
                    .forEach(soul -> look(level, level.getRandom(), soul.position()));
        }
    }

    /** Lets one out about this place, if one may come and a place for it is found: that one, or null. */
    @Nullable
    public static HellButterfly look(ServerLevel level, RandomSource random, Vec3 about) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || count(level, about) >= BleachConfig.get(BleachConfig.HELL_BUTTERFLIES)) {
            return null;
        }
        for (int i = 0; i < TRIES; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
            Vec3 place = placeAt(level, BlockPos.containing(about.add(way.scale(Mth.nextDouble(random, NEAREST, FURTHEST)))));
            if (place != null && Math.abs(place.y - about.y) <= LEVEL) {
                return HellButterfly.loose(level, place);
            }
        }
        return null;
    }

    /** How many are about this place, at any height: as far across as one stays for a soul. */
    public static int count(ServerLevel level, Vec3 about) {
        return level.getEntities(ModEntities.HELL_BUTTERFLY.get(), butterfly -> butterfly.position().subtract(about)
                .horizontalDistance() <= HellButterfly.KEPT_RANGE).size();
    }

    /** Whether this column is one they are kept in: Seireitei's, short of its wall. */
    public static boolean keptAt(int x, int z) {
        return SeireiteiPlan.radius(x, z) < RADIUS;
    }

    /** The place over this column, if they are kept there and it lies in a chunk whose creatures tick now; else null. */
    @Nullable
    private static Vec3 placeAt(ServerLevel level, BlockPos column) {
        if (!keptAt(column.getX(), column.getZ()) || !level.isPositionEntityTicking(column)) {
            return null;
        }
        return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column)).add(0.0, HEIGHT, 0.0);
    }
}
