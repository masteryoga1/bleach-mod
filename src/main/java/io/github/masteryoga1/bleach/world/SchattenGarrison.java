package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Soldat;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Schatten Bereich's garrison: every {@code [wandenreich] garrison_seconds} a patrol of two or three Soldaten turns into
 * a street 28 to 48 blocks from each soul there that sees spirits, until {@code garrison} are about it. They walk the
 * streets from crossing to crossing ({@link Rounds}), the others behind the first of them. Whom they fight is the
 * Wandenreich's own rule: a Quincy in the whole uniform passes them by. None comes in Peaceful, with mob spawning off or
 * inside the palace's walls, and no chunk is loaded for them.
 */
public final class SchattenGarrison {
    public static final double NEAREST = 28.0, FURTHEST = 48.0;
    /** How far about a soul those already there are counted. */
    public static final double ABOUT = 64.0;
    private static final int TRIES = 12;

    private SchattenGarrison() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel shadow = event.getServer().getLevel(BleachWorlds.SCHATTEN_BEREICH);
        if (shadow == null || event.getServer().getTickCount() % (BleachConfig.get(BleachConfig.GARRISON_SECONDS) * 20) != 0) {
            return;
        }
        for (ServerPlayer soul : shadow.players()) {
            if (soul.isAlive() && !soul.isSpectator() && SoulLogic.seesSpirits(soul)) {
                look(shadow, shadow.getRandom(), soul.position());
            }
        }
    }

    /** Has a patrol come about this place, if any may and there is street for it: those that came. */
    public static List<Soldat> look(ServerLevel shadow, RandomSource random, Vec3 about) {
        int room = BleachConfig.get(BleachConfig.GARRISON) - count(shadow, about);
        if (room <= 0 || shadow.getDifficulty() == Difficulty.PEACEFUL
                || !shadow.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return List.of();
        }
        for (int i = 0; i < TRIES; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
            BlockPos first = BlockPos.containing(about.add(way.scale(Mth.nextDouble(random, NEAREST, FURTHEST))));
            List<Soldat> patrol = patrol(shadow, first, Math.min(room, 2 + random.nextInt(2)));
            if (!patrol.isEmpty()) {
                return patrol;
            }
        }
        return List.of();
    }

    /** How many are about this place. */
    public static int count(ServerLevel shadow, Vec3 about) {
        return shadow.getEntities(ModEntities.SOLDAT.get(), soldier -> soldier.isAlive()
                && soldier.position().closerThan(about, ABOUT)).size();
    }

    /** So many set down on the street about this column, the first on it; none if it is no street or somebody is near. */
    private static List<Soldat> patrol(ServerLevel shadow, BlockPos column, int many) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos each : List.of(column, column.offset(1, 0, 1), column.offset(-1, 0, 1), column.offset(1, 0, -1))) {
            BlockPos feet = street(shadow, each);
            if (feet != null) {
                spots.add(feet);
            }
            if (spots.isEmpty()) {
                return List.of();
            }
        }
        List<Soldat> patrol = new ArrayList<>();
        // The corner of a street has room for one only: no place for a patrol, unless one is all that may come.
        for (BlockPos feet : spots.subList(0, spots.size() < Math.min(many, 2) ? 0 : Math.min(many, spots.size()))) {
            Soldat soldier = ModEntities.SOLDAT.get().spawn(shadow, feet, MobSpawnType.NATURAL);
            if (soldier != null) {
                patrol.add(soldier);
            }
        }
        return patrol;
    }

    /** Where one stands in the street on this column, if its creatures tick, it is free and no player is near; else null. */
    @Nullable
    private static BlockPos street(ServerLevel shadow, BlockPos column) {
        SchattenPlan.Ground ground = SchattenPlan.ground(column.getX(), column.getZ());
        if (ground != SchattenPlan.Ground.STREET && ground != SchattenPlan.Ground.AVENUE || !beyondLake(column.getX(), column.getZ())
                || !shadow.isPositionEntityTicking(column)) {
            return null;
        }
        BlockPos feet = shadow.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        boolean near = shadow.players().stream().anyMatch(soul -> !soul.isSpectator()
                && soul.position().closerThan(Vec3.atBottomCenterOf(feet), NEAREST - 4.0));
        return feet.getY() == SchattenPlan.GROUND_Y && !near && shadow.noCollision(ModEntities.SOLDAT.get()
                .getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5)) ? feet : null;
    }

    /** Whether this column lies outside the palace's lake, where the streets are. */
    private static boolean beyondLake(double x, double z) {
        return Math.hypot(x, z) > SilbernPlan.LAKE_OUTER + 2;
    }

    // ---- Their rounds ----

    /** Whether streets cross there: a corner of the grid of plots, on the streets' side of the lake and inside the wall. */
    public static boolean crossing(BlockPos at) {
        int x = at.getX(), z = at.getZ();
        return Math.floorMod(x, SchattenPlan.PLOT) == 0 && Math.floorMod(z, SchattenPlan.PLOT) == 0 && beyondLake(x, z)
                && SchattenPlan.ground(x, z) != SchattenPlan.Ground.SNOW && Math.hypot(x, z) < SchattenPlan.RADIUS - 8;
    }

    /** The crossing nearest to this place, if it is one. */
    @Nullable
    private static BlockPos nearest(Vec3 from) {
        BlockPos at = new BlockPos((int) Math.round(from.x / SchattenPlan.PLOT) * SchattenPlan.PLOT, SchattenPlan.GROUND_Y,
                (int) Math.round(from.z / SchattenPlan.PLOT) * SchattenPlan.PLOT);
        return crossing(at) ? at : null;
    }

    /** The next crossing from this one, by any street but the one come by, if there is another. */
    public static BlockPos next(RandomSource random, BlockPos from, @Nullable BlockPos last) {
        List<BlockPos> ways = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos to = from.relative(side, SchattenPlan.PLOT);
            if (!to.equals(last) && crossing(to)) {
                ways.add(to);
            }
        }
        return ways.isEmpty() ? last == null ? from : last : ways.get(random.nextInt(ways.size()));
    }

    /**
     * The rounds one of them walks while it has no foe, in the Schatten Bereich alone: from crossing to crossing, or, with
     * another near that was there before it, behind that one, which it then keeps to though it falls back a little.
     */
    public static final class Rounds extends Goal {
        private static final double COMPANY = 12.0, LOST = 32.0, BEHIND = 2.5, THERE = 3.0, SPEED = 0.75;
        private final Soldat soldier;
        @Nullable
        private BlockPos to, last;
        @Nullable
        private Soldat led;
        private int look;

        public Rounds(Soldat soldier) {
            this.soldier = soldier;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return soldier.level().dimension() == BleachWorlds.SCHATTEN_BEREICH && soldier.getTarget() == null
                    && !soldier.isPassenger() && (to != null || nearest(soldier.position()) != null);
        }

        @Override
        public void start() {
            look = 0;
        }

        @Override
        public void stop() {
            soldier.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--look > 0) {
                return;
            }
            look = adjustedTickDelay(10);
            Soldat first = first();
            if (first != null) {
                to = null;
                if (soldier.distanceTo(first) > BEHIND) {
                    soldier.getNavigation().moveTo(first, SPEED * 1.1);
                } else {
                    soldier.getNavigation().stop();
                }
                return;
            }
            if (to == null) {
                to = nearest(soldier.position());
            }
            if (to != null && soldier.position().closerThan(Vec3.atBottomCenterOf(to), THERE)) {
                BlockPos here = to;
                to = next(soldier.getRandom(), here, last);
                last = here;
            }
            if (to != null && !soldier.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, SPEED)) {
                to = null;
            }
        }

        /** The one it walks behind: of those near it, itself too, the one longest there; null if that is itself. */
        @Nullable
        private Soldat first() {
            boolean keeps = led != null && led.isAlive() && led.getTarget() == null && led.level() == soldier.level() && led.closerThan(soldier, LOST);
            Soldat first = keeps ? led : soldier;
            for (Soldat each : soldier.level().getEntitiesOfClass(Soldat.class, soldier.getBoundingBox().inflate(COMPANY, 4.0, COMPANY),
                    each -> each.isAlive() && each.getTarget() == null)) {
                if (each.getId() < first.getId()) {
                    first = each;
                }
            }
            led = first == soldier ? null : first;
            return led;
        }
    }
}
