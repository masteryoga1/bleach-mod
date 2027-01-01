package io.github.masteryoga1.bleach.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * The vanilla goal, and the last step it leaves out. Each way it finds while it chases ends in the block beside its prey's,
 * and from there a narrow body does not reach prey at the far side of its own block: once a blow had thrown one of them
 * back, it would stand before prey that keeps still, and never strike again.
 */
class ClosingMeleeGoal extends MeleeAttackGoal {
    /** How far off its prey may be for that step, across the ground, and how much higher or lower. */
    private static final double STEP = 2.5, LEVEL = 1.0;
    private final double speed;

    ClosingMeleeGoal(PathfinderMob mob, double speed, boolean followsUnseen) {
        super(mob, speed, followsUnseen);
        this.speed = speed;
    }

    /** Whether it wants to come so near at all. */
    protected boolean closes() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity prey = mob.getTarget();
        if (prey != null && closes() && mob.getNavigation().isDone() && !mob.isWithinMeleeAttackRange(prey) && Math.abs(prey.getY() - mob.getY()) < LEVEL
                && prey.position().subtract(mob.position()).horizontalDistanceSqr() < STEP * STEP) {
            mob.getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), speed);
        }
    }
}
