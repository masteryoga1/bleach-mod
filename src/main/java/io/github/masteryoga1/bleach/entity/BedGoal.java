package io.github.masteryoga1.bleach.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Walks Starrk to his bed while he may rest ({@link Starrk#mayRest}), over his strolls and under every goal for a foe, and
 * holds him asleep on its middle, on his back, his feet the way of his post. Whatever moves him less than {@link #NEAR}, a
 * push or a piston, he slides back from, if nothing solid is in the way; moved further, he gets up and walks. How high he
 * lies is left to his weight, so if the wool burns he sleeps on in the hollow.
 */
final class BedGoal extends Goal {
    /** How far off the middle of his bed he lies down, and how far he then slides there every other tick, as goals tick. */
    private static final double NEAR = 1.5, SLIDE = 0.2;
    private final Starrk his;

    BedGoal(Starrk his) {
        this.his = his;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** Not for 2 seconds after a blow, so one that woke him and left him no foe has him on his feet a while. */
    @Override
    public boolean canUse() {
        return his.mayRest() && his.tickCount - his.getLastHurtByMobTimestamp() > 40;
    }

    @Override
    public boolean canContinueToUse() {
        return his.mayRest();
    }

    @Override
    public void tick() {
        Vec3 bed = his.bed(), off = bed.subtract(his.position()).multiply(1.0, 0.0, 1.0);
        if (off.length() < NEAR) {
            if (!his.asleep()) {
                his.getNavigation().stop();
                his.setAct(Starrk.ASLEEP);
            }
            his.turnTo(Vec3.directionFromRotation(0.0F, his.row().ground().yaw()));
            his.move(MoverType.SELF, off.scale(SLIDE / Math.max(SLIDE, off.length())));
            his.setDeltaMovement(0.0, his.getDeltaMovement().y, 0.0);
            return;
        }
        his.setAct(Starrk.UP);
        if (his.getNavigation().isDone() && his.tickCount % 10 < 2) {
            his.getNavigation().moveTo(his.getNavigation().createPath(BlockPos.containing(bed), 0), 0.8);
        }
    }

    @Override
    public void stop() {
        his.getNavigation().stop();
        his.setAct(Starrk.UP);
    }
}
