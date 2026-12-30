package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * A finger struck off {@link Pernida}, grown into a whole small hand of its own, which runs at whom Pernida fights. Left alone
 * long enough it goes back and is a finger again, and Pernida the better for it.
 */
public class PernidaFinger extends PernidaThrall {
    /** The ticks after which it goes back. */
    public static final int GOES_BACK = 360;
    private static final int STRIKES_EACH = 24;
    private static final double REACH = 1.7, BLOW = 0.28;

    private int age, strikeIn = STRIKES_EACH;

    public PernidaFinger(EntityType<? extends PernidaFinger> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 60.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RunAt());
    }

    @Override
    protected void serve(ServerLevel level, Pernida master) {
        if (++age >= GOES_BACK || distanceTo(master) > 40.0F) {
            master.growsBack(this);
            withdraw();
            return;
        }
        LivingEntity foe = master.getTarget();
        strikeIn = Math.max(0, strikeIn - 1);
        if (foe != null && foe.isAlive() && strikeIn == 0 && distanceToSqr(foe) < REACH * REACH && hasLineOfSight(foe)) {
            strikeIn = STRIKES_EACH;
            // It is Pernida's own strength it strikes with, small as its soul is.
            foe.hurt(level.damageSources().mobAttack(this), (float) (master.harm(BLOW) * weighs(master, foe) / weighs(this, foe)));
            playSound(ModSounds.COMPULSORY_TWITCHES.get(), 1.0F, 1.4F);
        }
    }

    /** What of a blow of this one's its reiatsu lets through to that one. */
    private static double weighs(LivingEntity by, LivingEntity to) {
        return SoulLogic.reiatsuDamageMultiplier(SoulLogic.reiatsu(by) * QuincyLogic.reiatsuFactor(by), SoulLogic.reiatsu(to));
    }

    /** At whom Pernida fights, and else by Pernida. */
    private final class RunAt extends Goal {
        private int look;

        private RunAt() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !orphaned();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (whose == null) {
                return;
            }
            LivingEntity to = whose.getTarget() != null && whose.getTarget().isAlive() ? whose.getTarget() : whose;
            getLookControl().setLookAt(to, 30.0F, 30.0F);
            if (--look <= 0) {
                look = 8;
                if (distanceTo(to) > (to == whose ? 5.0F : 1.2F)) {
                    getNavigation().moveTo(to, 1.0);
                }
            }
        }
    }
}
