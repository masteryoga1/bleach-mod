package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A Scorpion Hollow, of Hueco Mundo's dunes: it lies buried with the tip of its tail above the sand, and bursts out under
 * whoever comes near, throwing them up on its sting. Out of the sand it is heavily armoured, and stings further off than
 * another Hollow bites. Its sting poisons, and poison cannot touch it.
 */
public class ScorpionHollow extends SandHollow {
    /** How near its prey must come for it to burst out, across and up or down. */
    public static final double BURST_REACH = 3.5;
    private static final double BURST_HEIGHT = 2.0;
    /** With prey in mind but further than this, and nothing striking it, it goes down to wait for it. */
    private static final double WAIT_BEYOND = 8.0;
    /** How long it waits for prey it knows of before it comes out and goes to it, and how long it is up after. */
    private static final int WAIT_TICKS = 200;
    private static final int UP_TICKS = 300;
    /** How long it must have been let be before it goes down. */
    private static final int LET_BE_TICKS = 60;
    /** How much further than a bite its sting reaches. */
    private static final double STING_REACH = 0.9;
    private static final double THROW_UP = 0.45;

    public ScorpionHollow(EntityType<? extends ScorpionHollow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HollowKind.SCORPION.attributes();
    }

    @Override
    public HollowKind kind() {
        return HollowKind.SCORPION;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new LieInWaitGoal(this));
    }

    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(STING_REACH, 0.5, STING_REACH);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    /** Whether this prey is over it, or near enough. */
    private boolean canBurstAt(LivingEntity prey) {
        double dx = prey.getX() - getX(), dz = prey.getZ() - getZ();
        return dx * dx + dz * dz <= BURST_REACH * BURST_REACH && Math.abs(prey.getY() - getY()) <= BURST_HEIGHT;
    }

    /** Bursts out of the sand and stings this prey, throwing it up. Public for the tests. */
    public void burstAt(LivingEntity prey) {
        unbury(UP_TICKS);
        playSound(ModSounds.SCORPION_HOLLOW_BURST.get(), 1.2F, 0.9F + random.nextFloat() * 0.2F);
        swing(InteractionHand.MAIN_HAND);
        if (doHurtTarget(prey)) {
            prey.push(0.0, THROW_UP, 0.0);
            prey.hurtMarked = true;
        }
    }

    /**
     * Buried and still: it goes down when it has been let be a while and has no prey, or prey far off, and comes out at prey
     * near it, at a blow, or when it has waited long enough for prey it knows of.
     */
    private static final class LieInWaitGoal extends Goal {
        private final ScorpionHollow scorpion;
        private int waited;

        LieInWaitGoal(ScorpionHollow scorpion) {
            this.scorpion = scorpion;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity prey = scorpion.getTarget();
            return scorpion.mayBury() && scorpion.level().getGameTime() - scorpion.lastHurtAt >= LET_BE_TICKS
                    && scorpion.tickCount >= LET_BE_TICKS
                    && (prey == null || scorpion.distanceToSqr(prey) > WAIT_BEYOND * WAIT_BEYOND);
        }

        @Override
        public boolean canContinueToUse() {
            return scorpion.isBuried() && !scorpion.isBaitHeld() && scorpion.packOf() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            waited = 0;
            scorpion.bury();
        }

        @Override
        public void stop() {
            if (scorpion.isBuried()) {
                scorpion.unbury(UP_TICKS);
            }
        }

        @Override
        public void tick() {
            LivingEntity prey = scorpion.getTarget();
            if (prey == null) {
                waited = 0;
            } else if (scorpion.canAttack(prey) && scorpion.canBurstAt(prey)
                    && scorpion.getSensing().hasLineOfSight(prey)) {
                scorpion.burstAt(prey);
            } else if (++waited >= WAIT_TICKS) {
                scorpion.unbury(UP_TICKS);
            }
        }
    }
}
