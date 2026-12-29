package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Kushanada;
import io.github.masteryoga1.bleach.entity.Togabito;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The sinners that come for whoever is in Hell: every few seconds one, or two wretches together, on the ground 24 to 40
 * blocks from each soul there that sees spirits, until enough are about it; and now and then a warden. Never in Peaceful or with mob spawning off, and loading no chunk.
 */
public final class HellDwellers {
    public static final double NEAREST = 24.0, FURTHEST = 40.0;
    /** How far about a soul those already there are counted. */
    public static final double ABOUT = 64.0;
    /** How far over or under the soul the ground may lie: a chain's top is no place for one. */
    private static final double LEVEL = 40.0;
    private static final int TRIES = 8;
    /** How often it is thrown for whether a warden comes, and how far about a soul one there already keeps others off. */
    private static final int WARDEN_TICKS = 200;
    private static final double WARDEN_ABOUT = 128.0;

    private HellDwellers() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel hell = event.getServer().getLevel(BleachWorlds.HELL);
        if (hell != null && event.getServer().getTickCount() % (BleachConfig.get(BleachConfig.TOGABITO_SECONDS) * 20) == 0) {
            for (ServerPlayer soul : hell.players()) {
                if (soul.isAlive() && !soul.isSpectator() && SoulLogic.seesSpirits(soul)) {
                    look(hell, hell.getRandom(), soul.position());
                }
            }
        }
        int minutes = BleachConfig.get(BleachConfig.KUSHANADA_MINUTES);
        if (hell != null && minutes > 0 && event.getServer().getTickCount() % WARDEN_TICKS == 0) {
            for (ServerPlayer soul : hell.players()) {
                if (soul.isAlive() && !soul.isSpectator() && SoulLogic.seesSpirits(soul)
                        && hell.getRandom().nextInt(minutes * 1200 / WARDEN_TICKS) == 0) {
                    warden(hell, hell.getRandom(), soul.position());
                }
            }
        }
    }

    /** Has a warden come up out of the ground about this place, if none is near and one may: that one, or null. */
    @Nullable
    public static Kushanada warden(ServerLevel hell, RandomSource random, Vec3 about) {
        if (shut(hell) || !hell.getEntities(ModEntities.KUSHANADA.get(), warden -> warden.isAlive()
                && warden.position().closerThan(about, WARDEN_ABOUT)).isEmpty()) {
            return null;
        }
        BlockPos spot = spot(hell, random, about, NEAREST, FURTHEST, ModEntities.KUSHANADA.get(), NEAREST - 1.0);
        return spot == null ? null : ModEntities.KUSHANADA.get().spawn(hell, spot, MobSpawnType.NATURAL);
    }

    /** Whether nothing of Hell's comes there: in Peaceful, or with mob spawning off. */
    public static boolean shut(ServerLevel hell) {
        return hell.getDifficulty() == Difficulty.PEACEFUL || !hell.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    /**
     * Ground between these two distances about this place that would hold a body of this type, no nearer to any player than
     * this; null if none of a few tries finds any.
     */
    @Nullable
    public static BlockPos spot(ServerLevel level, RandomSource random, Vec3 about, double nearest, double furthest,
                                EntityType<?> type, double shy) {
        for (int i = 0; i < TRIES; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
            BlockPos feet = ground(level, BlockPos.containing(about.add(way.scale(Mth.nextDouble(random, nearest, furthest)))),
                    about.y, type, shy);
            if (feet != null) {
                return feet;
            }
        }
        return null;
    }

    /** Sets one down about this place, and a second wretch beside a first, if any may come and one fits: that one, or null. */
    @Nullable
    public static Togabito look(ServerLevel hell, RandomSource random, Vec3 about) {
        int allowed = BleachConfig.get(BleachConfig.TOGABITO_NEAR), here = count(hell, about);
        if (shut(hell) || here >= allowed) {
            return null;
        }
        for (int i = 0; i < TRIES; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
            Togabito first = spawnAt(hell, BlockPos.containing(about.add(way.scale(Mth.nextDouble(random, NEAREST, FURTHEST)))),
                    about.y);
            if (first != null) {
                if (first.kind() == Togabito.Kind.WRETCH && here + 1 < allowed) {
                    Togabito second = spawnAt(hell, first.blockPosition().relative(Direction.Plane.HORIZONTAL
                            .getRandomDirection(random), 2), about.y);
                    if (second != null) {
                        second.become(Togabito.Kind.WRETCH);
                    }
                }
                return first;
            }
        }
        return null;
    }

    /** How many are about this place. */
    public static int count(ServerLevel hell, Vec3 about) {
        return hell.getEntities(ModEntities.TOGABITO.get(), sinner -> sinner.isAlive()
                && sinner.position().closerThan(about, ABOUT)).size();
    }

    /** One set down on this column's ground, if it may be ({@link #ground}). */
    @Nullable
    private static Togabito spawnAt(ServerLevel hell, BlockPos column, double height) {
        BlockPos feet = ground(hell, column, height, ModEntities.TOGABITO.get(), NEAREST - 1.0);
        return feet == null ? null : ModEntities.TOGABITO.get().spawn(hell, feet, MobSpawnType.NATURAL);
    }

    /**
     * This column's ground, if its creatures tick now, the ground is firm, dry and near this height, a body of this type and
     * a little more has room there, and no player is nearer than this; else null.
     */
    @Nullable
    private static BlockPos ground(ServerLevel hell, BlockPos column, double height, EntityType<?> type, double shy) {
        if (!hell.isPositionEntityTicking(column)) {
            return null;
        }
        BlockPos feet = hell.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column), floor = feet.below();
        if (Math.abs(feet.getY() - height) > LEVEL || !hell.getBlockState(floor).isFaceSturdy(hell, floor, Direction.UP)) {
            return null;
        }
        if (shy > 0.0 && hell.players().stream().anyMatch(soul -> !soul.isSpectator()
                && soul.position().closerThan(Vec3.atBottomCenterOf(feet), shy))) {
            return null;
        }
        // Room for a brute too, which is half as large again as its type, so that whichever sinner comes fits.
        return hell.noCollision(type.getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5)
                .inflate(0.2, 0.0, 0.2).expandTowards(0.0, 1.0, 0.0)) ? feet : null;
    }
}
