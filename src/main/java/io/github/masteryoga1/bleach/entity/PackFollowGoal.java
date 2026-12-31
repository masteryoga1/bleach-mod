package io.github.masteryoga1.bleach.entity;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** A Hollow of a player's pack ({@link Hollow#packOf}) with nobody to fight keeps near its leader. */
final class PackFollowGoal extends Goal {
    /** It sets out from further than this, squared, and stops within that. */
    private static final double FAR_SQR = 7.0 * 7.0, NEAR_SQR = 3.5 * 3.5;
    private static final int REPATH_TICKS = 10;
    private static final double SPEED = 1.25;

    private final Hollow hollow;
    private int repathIn;

    PackFollowGoal(Hollow hollow) {
        this.hollow = hollow;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Whom to go after now, or null. */
    @Nullable
    private LivingEntity leader() {
        return hollow.packOf() == null || hollow.getTarget() != null ? null : hollow.getOwner();
    }

    @Override
    public boolean canUse() {
        LivingEntity leader = leader();
        return leader != null && leader.isAlive() && !leader.isSpectator() && hollow.distanceToSqr(leader) > FAR_SQR;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity leader = leader();
        return leader != null && leader.isAlive() && hollow.distanceToSqr(leader) > NEAR_SQR;
    }

    @Override
    public void start() {
        repathIn = 0;
    }

    @Override
    public void tick() {
        LivingEntity leader = leader();
        if (leader != null) {
            hollow.getLookControl().setLookAt(leader, 10.0F, hollow.getMaxHeadXRot());
            if (--repathIn <= 0) {
                repathIn = adjustedTickDelay(REPATH_TICKS);
                hollow.getNavigation().moveTo(leader, SPEED);
            }
        }
    }

    @Override
    public void stop() {
        hollow.getNavigation().stop();
    }
}
