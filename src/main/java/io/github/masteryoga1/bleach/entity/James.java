package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * James, {@link MaskDeMasculine}'s greatest fan, a little round man who never fights: he stays near his hero, well away from
 * whoever fights him, and cheers every {@link #CHEER_TICKS} ticks. He comes and goes with him, and is never saved.
 */
public class James extends WandenreichQuincy {
    public static final int CHEER_TICKS = 80;
    /** How far his cheers are heard, and how far he likes to be from his hero, at most and at least from the hero's foe. */
    public static final double HEARD = 32.0;
    private static final double BESIDE = 9.0, AFRAID = 7.0;

    @Nullable
    private MaskDeMasculine hero;
    private int cheersIn = CHEER_TICKS;

    public James(EntityType<? extends James> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.SAFE_FALL_DISTANCE, 30.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.SCALE, 0.55);
    }

    /** Comes out from behind this one, to cheer for him from now on. */
    void follow(MaskDeMasculine whom) {
        hero = whom;
        setVisiting();
        setUp();
        Vec3 behind = Vec3.directionFromRotation(0.0F, whom.getYRot()).scale(-1.2);
        moveTo(whom.getX() + behind.x, whom.getY(), whom.getZ() + behind.z, whom.getYRot(), 0.0F);
        if (!level().noCollision(this)) {
            moveTo(whom.getX(), whom.getY(), whom.getZ(), whom.getYRot(), 0.0F);
        }
    }

    @Override
    protected void setUp() {
        ensoul(1, 60.0F);
    }

    /** As any of the empire's: he is no knight. */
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
        if (hero == null || hero.isRemoved() || !hero.isAlive() || hero.level() != level()) {
            withdraw();
            return;
        }
        getLookControl().setLookAt(hero, 30.0F, 30.0F);
        if (--cheersIn <= 0 && !BakudoEffect.bound(this)) {
            cheersIn = CHEER_TICKS;
            if (hero.getTarget() != null) {
                cheer(hero);
                if (distanceTo(hero) <= HEARD && hero.art() != MaskDeMasculine.CHEERED) {
                    hero.hearsCheer();
                }
            }
        }
    }

    /** He jumps and shouts for him. */
    void cheer(MaskDeMasculine whom) {
        if (onGround()) {
            jumpFromGround();
        }
        playSound(ModSounds.JAMES_CHEERS.get(), 1.5F, 1.4F + random.nextFloat() * 0.3F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.NOTE, getX(), getY(1.4), getZ(), 3, 0.3, 0.2, 0.3, 1.0);
        }
    }

    /** By his hero, and away from the one he fights. */
    private final class StayBy extends Goal {
        private int look;

        private StayBy() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return hero != null && hero.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (hero == null || --look > 0) {
                return;
            }
            look = 10;
            LivingEntity foe = hero.getTarget();
            if (foe != null && distanceTo(foe) < AFRAID) {
                Vec3 away = position().subtract(foe.position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
                Vec3 to = position().add(away.yRot(random.nextFloat() - 0.5F).scale(6.0));
                getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            } else if (distanceTo(hero) > BESIDE) {
                getNavigation().moveTo(hero, 1.0);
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
        return ModSounds.SOLDAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SOLDAT_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 1.7F;
    }
}
