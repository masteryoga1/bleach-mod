package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The sinners that come for whoever is in Hell: every few seconds one, or two wretches together, on the ground 24 to 40
 * blocks from each soul there that sees spirits, until enough are about it. Never in Peaceful or with mob spawning off, and loading no chunk.
 */
public final class HellDwellers {
    public static final double NEAREST = 24.0, FURTHEST = 40.0;
    /** How far about a soul those already there are counted. */
    public static final double ABOUT = 64.0;
    /** How far over or under the soul the ground may lie: a chain's top is no place for one. */
    private static final double LEVEL = 40.0;
    private static final int TRIES = 8;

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
    }

    /** Sets one down about this place, and a second wretch beside a first, if any may come and one fits: that one, or null. */
    @Nullable
    public static Togabito look(ServerLevel hell, RandomSource random, Vec3 about) {
        int allowed = BleachConfig.get(BleachConfig.TOGABITO_NEAR), here = count(hell, about);
        if (hell.getDifficulty() == Difficulty.PEACEFUL || !hell.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || here >= allowed) {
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

    /** One set down on this column's ground, if its creatures tick now and the ground is firm, dry and near this height. */
    @Nullable
    private static Togabito spawnAt(ServerLevel hell, BlockPos column, double height) {
        if (!hell.isPositionEntityTicking(column)) {
            return null;
        }
        BlockPos feet = hell.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column), floor = feet.below();
        // Never beside another soul than the one it comes for.
        if (hell.players().stream().anyMatch(soul -> !soul.isSpectator()
                && soul.position().closerThan(Vec3.atBottomCenterOf(feet), NEAREST - 1.0))) {
            return null;
        }
        // The largest kind's room, so that whichever comes fits.
        if (Math.abs(feet.getY() - height) > LEVEL || !hell.getBlockState(floor).isFaceSturdy(hell, floor, Direction.UP)
                || !hell.noCollision(ModEntities.TOGABITO.get().getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5)
                        .inflate(0.2, 0.0, 0.2).expandTowards(0.0, 1.0, 0.0))) {
            return null;
        }
        return ModEntities.TOGABITO.get().spawn(hell, feet, MobSpawnType.NATURAL);
    }
}
