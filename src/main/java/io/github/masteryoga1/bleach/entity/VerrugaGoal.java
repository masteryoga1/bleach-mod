package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tesla's charge once released: his head goes down, his way locked on where his foe stands then; a second later he runs it
 * out along the ground, striking once whom he may of those he meets, and then stands spent. A wall over a block high, a
 * Dankū, a drop and the edge of his master's ground stop him short; a Bakudō ends it anywhere. No {@link WindUpGoal}, which
 * only a named Espada can own. Public for the tests.
 */
public final class VerrugaGoal extends Goal {
    /** The ticks he tells it, those he then stands spent, and those from the start of one to the soonest next. */
    private static final int TOLD = 20, SPENT = 40, WAIT = 120;
    /** The farthest a foe may stand and he then runs, and how much of that a tick, in blocks. */
    private static final double FAR = 8.0, STRIDE = 0.75;
    private final Tesla tesla;
    private final Set<LivingEntity> met = new HashSet<>();
    private Vec3 way = Vec3.ZERO;
    /** The blocks he has yet to run, and the ticks left of his telling or of his standing spent. */
    private double togo;
    private int left;
    private long readyAt;

    VerrugaGoal(Tesla tesla) {
        this.tesla = tesla;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** Whether he is the brute, held by nothing and his arms free. */
    private boolean may() {
        return tesla.released() && !tesla.isImmobile() && !BakudoEffect.bound(tesla) && !BakudoEffect.held(tesla);
    }

    @Override
    public boolean canUse() {
        LivingEntity foe = tesla.getTarget();
        return foe != null && tesla.level().getGameTime() >= readyAt && may() && tesla.onGround()
                && tesla.distanceTo(foe) <= FAR && tesla.canAttack(foe) && CeroBeam.mayStrike(tesla, foe)
                && tesla.hasLineOfSight(foe);
    }

    @Override
    public boolean canContinueToUse() {
        return left > 0 && may();
    }

    @Override
    public void start() {
        way = tesla.getTarget().position().subtract(tesla.position()).multiply(1.0, 0.0, 1.0).normalize();
        readyAt = tesla.level().getGameTime() + WAIT;
        togo = FAR;
        left = TOLD;
        tesla.become(Tesla.LOWERED);
        SpiritSenses.play(tesla, ModSounds.TESLA_CHARGE.get(), tesla.getSoundSource(), 1.0F, 0.8F, false);
    }

    /** Rooted but for his own strides, as {@link TeslaGuardGoal}. A goal is asked only every other tick, so it asks too. */
    @Override
    public void tick() {
        if (!canContinueToUse() || !(tesla.level() instanceof ServerLevel server)) {
            return;
        }
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        tesla.setDeltaMovement(0.0, Math.min(0.0, tesla.getDeltaMovement().y), 0.0);
        tesla.setYRot(yaw);
        tesla.setYBodyRot(yaw);
        tesla.setYHeadRot(yaw);
        byte act = tesla.act();
        if (act == Tesla.CHARGES ? !runs(server) : --left == 0 && act == Tesla.LOWERED) {
            left = SPENT; // Kept through his run too, which ends by itself.
            tesla.become(act == Tesla.CHARGES ? Tesla.SPENT : Tesla.CHARGES);
        }
    }

    /** One stride, a blow of his to each he may strike on it. Whether he runs on: false once run out or stopped. */
    private boolean runs(ServerLevel server) {
        double stride = Math.min(STRIDE, togo);
        AABB box = tesla.getBoundingBox();
        FlashStep.DashPath path = FlashStep.sweep(server, tesla, box, way, stride, true);
        Vec3 step = path.end().subtract(tesla.position()), chest = tesla.position().add(0.0, 1.0, 0.0);
        // As far as his front, which a Dankū is to stop, and not his middle.
        Vec3 front = chest.add(step).add(way.scale(tesla.getBbWidth() * 0.5));
        if (!path.supported() || !tesla.mayLand(server, path.end())
                || DankuWall.meet(server, chest, front, tesla, DankuWall.Art.PROJECTILE) != null) {
            return false;
        }
        for (LivingEntity foe : SpiritProjectiles.creaturesIn(server, box.minmax(box.move(step)),
                each -> CeroBeam.mayStrike(tesla, each) && tesla.canAttack(each) && met.add(each))) {
            foe.hurt(tesla.damageSources().mobAttack(tesla), (float) BleachConfig.get(BleachConfig.NNOITRA_VERRUGA_DAMAGE));
        }
        tesla.setPos(path.end());
        togo -= stride;
        return togo > 0.0 && step.horizontalDistance() > stride - 0.01;
    }

    @Override
    public void stop() {
        met.clear();
        tesla.become(tesla.released() ? Tesla.VERRUGA : Tesla.MAN);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
