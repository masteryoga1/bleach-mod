package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Tesla between Nnoitra and a foe while his master's blade is out on its chain ({@link Nnoitra#away}): one step there, his
 * ring shield up, his place and the way he faces locked till it is home. It makes nobody his foe. Public for the tests.
 */
public final class TeslaGuardGoal extends Goal {
    /** How near his master a foe must be; how far before his master he then stands; and his most ticks there. */
    private static final double NEAR = 6.0, BEFORE = 1.2;
    private static final int MOST = 45;
    private final Tesla tesla;
    /** The game time he last began at: before any world's till he has. */
    private long began = Integer.MIN_VALUE;
    private float yaw;

    TeslaGuardGoal(Tesla tesla) {
        this.tesla = tesla;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** Whether his master's blade is away and he a man, his arms free. */
    private boolean may() {
        Nnoitra his = tesla.master();
        return his != null && his.away() && !tesla.released() && !BakudoEffect.bound(tesla);
    }

    /**
     * Before the nearest foe the blade would strike, on his master's ground, with no creature in his place there. His step
     * is taken here, asked last: one that a wall, a drop, too long a way or a hold on him refuses leaves him as he was.
     */
    @Override
    public boolean canUse() {
        int seconds = BleachConfig.get(BleachConfig.NNOITRA_GUARD_SECONDS);
        if (seconds == 0 || tesla.level().getGameTime() - began < seconds * 20L || !may()) {
            return false;
        }
        Nnoitra his = tesla.master();
        Vec3 way = SpiritProjectiles.creaturesIn(his.level(), his.getBoundingBox().inflate(NEAR), other ->
                CeroBeam.mayStrike(his, other) && his.canAttack(other) && NnoitraArts.off(his, other) <= NEAR).stream()
                .min(Comparator.comparingDouble(other -> NnoitraArts.off(his, other))).map(foe -> foe.position()
                .subtract(his.position()).multiply(1.0, 0.0, 1.0).normalize()).orElse(Vec3.ZERO);
        Vec3 spot = his.position().add(way.scale(BEFORE));
        yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        return way != Vec3.ZERO && tesla.isWithinRestriction(BlockPos.containing(spot)) && SpiritProjectiles.creaturesIn(
                his.level(), tesla.getBoundingBox().move(spot.subtract(tesla.position())), other -> other != tesla
                && other != his).isEmpty() && tesla.stepTo(spot);
    }

    @Override
    public boolean canContinueToUse() {
        return tesla.level().getGameTime() - began < MOST && tesla.guarding() && may();
    }

    @Override
    public void start() {
        began = tesla.level().getGameTime();
        tesla.guard(true);
    }

    /** Rooted: no push or knock since his last tick moves him. */
    @Override
    public void tick() {
        tesla.setDeltaMovement(0.0, Math.min(0.0, tesla.getDeltaMovement().y), 0.0);
        tesla.setYRot(yaw);
        tesla.setYBodyRot(yaw);
        tesla.setYHeadRot(yaw);
    }

    @Override
    public void stop() {
        tesla.guard(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
