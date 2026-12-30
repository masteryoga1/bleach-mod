package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The second {@link Gremmy} that Gremmy imagines: the same to look at, but for what he can bear. He keeps to the first one's
 * other side, and now and then fires a volley of imagined guns of his own. He comes and goes with him, and is never saved.
 */
public class GremmyDouble extends WandenreichQuincy {
    /** The ticks from one volley to the next, those in which one is told, and the shots of it, one each so many ticks. */
    public static final int VOLLEY_EACH = 90, VOLLEY_TOLD = 20, VOLLEY_SHOTS = 5, SHOT_EACH = 3;
    private static final double BESIDE = 8.0, AFRAID = 5.0, SEES = 26.0, LEFT_BEHIND = 24.0;

    @Nullable
    private Gremmy first;
    private int volleyIn = VOLLEY_EACH;

    public GremmyDouble(EntityType<? extends GremmyDouble> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 60.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Is there at this one's side from now on. */
    void follow(Gremmy whom) {
        first = whom;
        setVisiting();
        setUp();
        beside(whom);
    }

    /** At once at this one's side, wherever he was. */
    private void beside(Gremmy whom) {
        for (float turn : new float[] {90.0F, -90.0F, 180.0F, 0.0F}) {
            Vec3 aside = turn == 0.0F ? Vec3.ZERO : Vec3.directionFromRotation(0.0F, whom.getYRot() + turn).scale(2.0);
            moveTo(whom.getX() + aside.x, whom.getY(), whom.getZ() + aside.z, whom.getYRot(), 0.0F);
            if (level().noCollision(this)) {
                break;
            }
        }
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override
    protected void setUp() {
        ensoul(1, 60.0F);
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.WANDENREICH_COAT.get()));
        equip(EquipmentSlot.LEGS, new ItemStack(ModItems.WANDENREICH_TROUSERS.get()));
        equip(EquipmentSlot.FEET, new ItemStack(ModItems.WANDENREICH_BOOTS.get()));
    }

    /** As any of the empire's: he is only imagined. */
    @Override
    public String milestone() {
        return Milestones.SOLDAT;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StayBy());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (first == null || first.isRemoved() || !first.isAlive() || first.level() != level() || !first.released()) {
            withdraw();
            return;
        }
        if (distanceTo(first) > LEFT_BEHIND) {
            // He is only imagined: where the first one steps, he is.
            getNavigation().stop();
            beside(first);
        }
        LivingEntity foe = first.getTarget();
        if (foe == null || !foe.isAlive()) {
            volleyIn = Math.max(volleyIn, VOLLEY_TOLD);
            getLookControl().setLookAt(first, 30.0F, 30.0F);
            return;
        }
        getLookControl().setLookAt(foe, 30.0F, 30.0F);
        if (volleyIn > 0 && (first.lost() || BakudoEffect.bound(this) || volleyIn <= VOLLEY_TOLD
                && (!hasLineOfSight(foe) || distanceTo(foe) > SEES))) {
            volleyIn = Math.max(volleyIn, VOLLEY_TOLD + 1);
            return;
        }
        volleyIn--;
        if (level() instanceof ServerLevel server) {
            if (volleyIn > 0 && volleyIn <= VOLLEY_TOLD) {
                setYRot(getYHeadRot());
                setYBodyRot(getYHeadRot());
                server.sendParticles(ParticleTypes.ENCHANT, getX(), getEyeY() + 0.6, getZ(), 6, 0.3, 0.2, 0.3, 0.2);
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY(1.0) + 0.6, getZ(), 4, 1.2, 0.4, 1.2, 0.0);
            } else if (volleyIn <= 0 && -volleyIn % SHOT_EACH == 0) {
                swing(InteractionHand.MAIN_HAND);
                first.shoot(server, this, -volleyIn / SHOT_EACH, foe);
            }
        }
        if (volleyIn <= -SHOT_EACH * (VOLLEY_SHOTS - 1)) {
            volleyIn += VOLLEY_EACH;
        }
    }

    /** By the first one, and away from the one he fights. */
    private final class StayBy extends Goal {
        private int look;

        private StayBy() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return first != null && first.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (first == null || --look > 0) {
                return;
            }
            look = 10;
            LivingEntity foe = first.getTarget();
            if (foe != null && distanceTo(foe) < AFRAID) {
                Vec3 away = position().subtract(foe.position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
                Vec3 to = position().add(away.yRot(random.nextFloat() - 0.5F).scale(6.0));
                getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            } else if (distanceTo(first) > BESIDE) {
                getNavigation().moveTo(first, 1.0);
            }
        }
    }

    // ---- He bears no arms ----

    @Override
    public boolean wantsToShoot(LivingEntity target) {
        return false;
    }

    @Override
    public int shotInterval() {
        return 20;
    }

    @Override
    public float minRange() {
        return 0.0F;
    }

    @Override
    public float maxRange() {
        return 0.0F;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STERNRITTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STERNRITTER_DEATH.get();
    }
}
