package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.YearsEffect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan's breath: heads that creep over the floor, each after the soul it marks, and the bed they lay, every cell of which
 * lies its time. Neither a body nor a block, only what he remembers, server side and never saved, so it goes with him. No
 * block and no dropped thing is changed by it: dust is all that is seen of it, and years all that it does, up to five.
 */
public final class Respira {
    /** How far about its head it lies, and how high over the bed feet are in it still: a jump does not leave it. */
    public static final double REACH = 2.5;
    /** How far over the floor a head asks for stone and for a Dankū, a hand more than the step it can climb. */
    private static final double OVER = 1.1;
    public static final DustParticleOptions HEAD = new DustParticleOptions(Vec3.fromRGB24(0x7A4FC0).toVector3f(), 2.5F);
    public static final DustParticleOptions BED = new DustParticleOptions(Vec3.fromRGB24(0x17111F).toVector3f(), 2.5F);
    private final Baraggan his;
    /** Its heads; and by the block feet stand in there, the game time each cell of its bed clears. Public for the tests. */
    public final List<Head> heads = new ArrayList<>();
    public final Map<BlockPos, Long> bed = new HashMap<>();
    /** How many ticks each has stood in it, since it stepped in or it last did it anything. */
    private final Map<LivingEntity, Integer> within = new HashMap<>();

    /** Where it is, where it last had gained a block, and the side it took along stone; its soul; the Dankū it waits at. */
    public static final class Head {
        public Vec3 at;
        private Vec3 gained, side = Vec3.ZERO;
        private float yaw;
        private int age, tries, waited, clear;
        @Nullable
        private LivingEntity mark;
        @Nullable
        private DankuWall wall;
    }

    Respira(Baraggan his) {
        this.his = his;
    }

    /** A head goes out from before his feet, this way at first, after this soul. Public, as more below is, for tests. */
    public void goesOut(@Nullable LivingEntity mark, float yaw) {
        Vec3 before = Vec3.directionFromRotation(0.0F, yaw).scale(1.5);
        Head head = new Head();
        head.at = along((ServerLevel) his.level(), his, his.position(), before.x, before.z);
        head.at = head.gained = head.at == null ? his.position() : head.at;
        head.yaw = yaw;
        head.mark = mark;
        heads.add(head);
    }

    public void clear() {
        heads.clear();
        bed.clear();
    }

    /** One tick of all of it; as he falls it goes. A mote a cell each second but its last 3, which thin. */
    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        boolean fallen = his.isBeaten() || !his.isAlive();
        heads.removeIf(head -> fallen || !creeps(level, head));
        bed.values().removeIf(clears -> fallen || clears <= now);
        bed.forEach((at, clears) -> {
            if (clears - now > 60 && Math.floorMod(at.getX() * 7 + at.getZ() * 13 + now, 20) == 0) {
                mote(level, at);
            }
        });
        ages(level);
    }

    private static void mote(ServerLevel level, BlockPos at) {
        SpiritSenses.particles(level, BED, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 1, 0.25, 0.05, 0.25, 0.0);
    }

    /**
     * One tick of a head, of its 140 at most: whether it goes on. It settles upon its soul, or going by it with its bed under
     * the soul's feet, as nobody is followed for being caught; or where it has gained no block in 40. A Dankū holds it 40.
     * While its soul is dead, off his ground or not his to fight, it goes straight on. Nor does it hurry in his ring.
     */
    private boolean creeps(ServerLevel level, Head head) {
        boolean after = head.mark != null && head.mark.level() == level && his.canAttack(head.mark)
                && CeroBeam.mayStrike(his, head.mark);
        Vec3 way = Vec3.directionFromRotation(0.0F, head.yaw);
        Vec3 toward = after ? head.mark.position().subtract(head.at).multiply(1.0, 0.0, 1.0) : way.scale(99.0);
        SpiritSenses.particles(level, HEAD, head.at.x, head.at.y + 0.8, head.at.z, 3, 0.4, 0.3, 0.4, 0.0);
        SpiritSenses.particles(level, HEAD, head.at.x, head.at.y + 0.3, head.at.z, 3, 1.1, 0.1, 1.1, 0.0);
        boolean over = ++head.age > 140 || head.tries >= 40 || toward.length() <= (toward.dot(way) > 0.0 ? 1.0 : REACH);
        if (over || head.wall == null && head.age % 4 == 1) {
            lays(level, head);
        }
        if (over || head.wall != null && ++head.waited < 40 && head.wall.standing()) {
            return !over;
        }
        if (head.wall != null) {
            head.wall.shatter();
            head.wall = null;
        }
        head.yaw = Mth.approachDegrees(head.yaw, (float) (Mth.atan2(toward.z, toward.x) * Mth.RAD_TO_DEG) - 90.0F, 3.5F);
        head.tries++;
        Vec3 to = goes(level, head, Vec3.directionFromRotation(0.0F, head.yaw).scale(his.inRing(head.at) ? 0.1 : 0.125));
        DankuWall.Meeting held = to == null ? null : DankuWall.meet(level, head.at.add(0.0, OVER, 0.0),
                to.add(0.0, OVER, 0.0), his, DankuWall.Art.HADO);
        if (held != null) {
            head.wall = held.wall();
            head.waited = 0;
        } else if (to != null) {
            head.at = to;
            if (to.distanceTo(head.gained) >= 1.0) {
                head.gained = to;
                head.tries = 0;
            }
        }
        return true;
    }

    /**
     * Where a head comes to by a step this way; or, with stone or a pit there, along the axis that is free and nearer it. The
     * side it takes it keeps until its way has been clear 8 ticks, or the end of a wall would turn it back. Null if none is.
     */
    @Nullable
    private Vec3 goes(ServerLevel level, Head head, Vec3 way) {
        Vec3 to = along(level, his, head.at, way.x, way.z);
        if (to != null) {
            head.side = ++head.clear < 8 ? head.side : Vec3.ZERO;
            return to;
        }
        head.clear = 0;
        double x = Math.copySign(way.length(), head.side.x == 0.0 ? way.x : head.side.x);
        double z = Math.copySign(way.length(), head.side.z == 0.0 ? way.z : head.side.z);
        Vec3 byX = along(level, his, head.at, x, 0.0), byZ = along(level, his, head.at, 0.0, z);
        boolean first = byZ == null || byX != null && x * way.x >= z * way.z;
        if ((byX != null || byZ != null) && head.side.equals(Vec3.ZERO)) {
            head.side = first ? new Vec3(x, 0.0, 0.0) : new Vec3(0.0, 0.0, z);
        }
        return first ? byX : byZ;
    }

    /**
     * The floor so far over from this one, a block up or down at most, half slabs and stairs as they are and under water as
     * dry; null with stone, a shut door or a fence between, with a pit there, or past what is loaded. For the breath of an Arrancar
     * player that has his aspect too.
     */
    @Nullable
    public static Vec3 along(ServerLevel level, Entity his, Vec3 from, double x, double z) {
        Vec3 high = from.add(0.0, OVER, 0.0), over = high.add(x, 0.0, z);
        if (!level.isLoaded(BlockPos.containing(over)) || clip(level, his, high, over).getType() != HitResult.Type.MISS) {
            return null;
        }
        BlockHitResult floor = clip(level, his, over, over.add(0.0, -OVER - 1.05, 0.0));
        return floor.getType() == HitResult.Type.MISS || floor.isInside() ? null : floor.getLocation();
    }

    private static BlockHitResult clip(ServerLevel level, Entity his, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, his))
                .block();
    }

    /** Lays, or lays afresh, every cell about this head that it can reach. */
    private void lays(ServerLevel level, Head head) {
        lays(level, head.at, REACH, (x, z) -> x * x + z * z <= REACH * REACH,
                BleachConfig.get(BleachConfig.BARAGGAN_RESPIRA_LIES_SECONDS) * 20L);
    }

    /** What his axe leaves, come so many degrees round to this yaw: a way one wide, 3 to 4 from him, that lies 5 seconds. */
    void wake(float hand, float by) {
        lays((ServerLevel) his.level(), his.position(), 4.0, (x, z) -> {
            double off = Math.hypot(x, z), yaw = Mth.atan2(z, x) * Mth.RAD_TO_DEG - 90.0;
            return off >= 3.0 && off < 4.0 && Mth.positiveModulo(hand - yaw, 360.0) < by + 0.01;
        }, 100L);
    }

    /** Lays each of these cells about here that it can reach, none behind a Dankū, so long; a new one is seen at once. */
    private void lays(ServerLevel level, Vec3 from, double reach, BiPredicate<Double, Double> here, long ticks) {
        for (BlockPos each : BlockPos.betweenClosed(BlockPos.containing(from.add(-reach, 0.0, -reach)),
                BlockPos.containing(from.add(reach, 0.0, reach)))) {
            double x = each.getX() + 0.5 - from.x, z = each.getZ() + 0.5 - from.z;
            Vec3 floor = here.test(x, z) ? along(level, his, from, x, z) : null;
            if (floor != null && !DankuWall.shelters(level, from.add(0.0, OVER, 0.0), floor.add(0.0, OVER, 0.0), his,
                    DankuWall.Art.HADO)) {
                BlockPos cell = BlockPos.containing(floor.add(0.0, 0.01, 0.0));
                if (!bed.containsKey(cell)) {
                    mote(level, cell);
                }
                bed.merge(cell, level.getGameTime() + ticks, Math::max);
            }
        }
    }

    /** Whether it stands in the breath: the middle of its feet over a cell of it, less than {@link #REACH} up. */
    public boolean holds(LivingEntity each) {
        BlockPos feet = BlockPos.containing(each.position().add(0.0, 0.01, 0.0));
        return bed.containsKey(feet) || bed.containsKey(feet.below())
                || each.getY() - feet.getY() < 0.5 && bed.containsKey(feet.below(2));
    }

    /**
     * Whoever he may fight and stands in it carries a year more each half second, to five; then, still in it, it loses a
     * tenth of its whole health a second, its years begun afresh. One who steps out for a tick begins its half second again.
     */
    private void ages(ServerLevel level) {
        AABB about = bed.keySet().stream().map(AABB::new).reduce(AABB::minmax).orElse(null);
        List<LivingEntity> in = about == null ? List.of() : level.getEntitiesOfClass(LivingEntity.class, about.inflate(REACH),
                each -> holds(each) && his.canAttack(each) && CeroBeam.mayStrike(his, each));
        within.keySet().retainAll(in);
        for (LivingEntity each : in) {
            boolean full = YearsEffect.of(each) == YearsEffect.MOST;
            if (within.merge(each, 1, Integer::sum) >= (full ? 20 : 10)) {
                within.put(each, 0);
                if (full) { // Its ceiling is half its whole health then, so a fifth of that.
                    each.hurt(CeroBeam.sourceOf(level, his, null, new CeroBeam.Kind(Baraggan.BREATH_DAMAGE, true, 1)),
                            each.getMaxHealth() * 0.2F);
                }
                if (each.isAlive()) {
                    his.ages(each, 1);
                }
            }
        }
    }
}
