package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.HollowPack;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.EnumSet;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Brute Hollow: a huge, slow, thick-armed Hollow whose blows send its prey flying. Near its prey it heaves both arms up
 * over its head for a second, then brings them down: everyone it hunts on the ground about it is struck and thrown into the
 * air, but one who has jumped or backed away. With its arms up nothing guards its mask, and a blow to the mask then breaks
 * the slam off.
 */
public class BruteHollow extends Hollow {
    /** Its own synced flag: its arms are up, about to come down. */
    private static final int FLAG_ARMS_UP = 16;
    /** How long its arms are up, and how long it is after one slam, or a broken one, before the next. */
    public static final int WIND_UP_TICKS = 22;
    private static final int SLAM_REST_TICKS = 120;
    /** It slams with its prey this near, and strikes this far out, at a foot height within this of its own. */
    private static final double SLAM_FROM = 3.4;
    public static final double SLAM_REACH = 4.0;
    private static final double SLAM_HEIGHT = 1.0;
    private static final double THROW_UP = 0.6;
    /** How much of the way its arms go up, or come down, each tick it is seen. */
    private static final float ARM_STEP = 0.2F;

    /** Ticks its arms have been up; -1 while it winds up to nothing. Server side, not saved. */
    private int windUp = -1;
    private long slamReadyAt;
    /** How far up its arms are, now and a tick ago, for the model. Client side. */
    private float armsUp;
    private float armsUpBefore;

    public BruteHollow(EntityType<? extends BruteHollow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HollowKind.BRUTE.attributes();
    }

    @Override
    public HollowKind kind() {
        return HollowKind.BRUTE;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SlamGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            armsUpBefore = armsUp;
            armsUp = Math.clamp(armsUp + (armsRaised() ? ARM_STEP : -2.0F * ARM_STEP), 0.0F, 1.0F);
        }
    }

    /** Whether its arms are up, about to come down. On both sides. */
    public boolean armsRaised() {
        return getFlag(FLAG_ARMS_UP);
    }

    /** How far up its arms are, from 0 to 1, for its model. */
    public float armsUp(float partialTick) {
        return armsUpBefore + (armsUp - armsUpBefore) * partialTick;
    }

    /** Begins to heave its arms up; public for the tests, which drive one with no will of its own. */
    public void windUp() {
        windUp = 0;
        setFlag(FLAG_ARMS_UP, true);
        getNavigation().stop();
        playSound(ModSounds.BRUTE_HOLLOW_WIND_UP.get(), 1.2F, 0.9F + random.nextFloat() * 0.2F);
    }

    /** Lets its arms down with no blow, and rests as after one. */
    private void lower() {
        windUp = -1;
        setFlag(FLAG_ARMS_UP, false);
        slamReadyAt = level().getGameTime() + SLAM_REST_TICKS;
    }

    /**
     * Brings its arms down: whoever it hunts or fights within {@link #SLAM_REACH} of it, with feet near its own height, is
     * struck as by its fists and thrown up and away; one of a player's pack strikes its leader's foe alone. Returns how many it struck. Public for the tests.
     */
    public int slam() {
        lower();
        if (!(level() instanceof ServerLevel server)) {
            return 0;
        }
        swing(InteractionHand.MAIN_HAND);
        lastAttackTick = tickCount;
        playSound(ModSounds.BRUTE_HOLLOW_SLAM.get(), 1.5F, 0.8F + random.nextFloat() * 0.1F);
        BlockState ground = getBlockStateOn();
        for (int i = 0; i < 24 && !ground.isAir(); i++) {
            double angle = Math.PI * i / 12.0, out = i % 2 == 0 ? SLAM_REACH * 0.9 : SLAM_REACH * 0.5;
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, ground),
                    getX() + Math.cos(angle) * out, getY() + 0.2, getZ() + Math.sin(angle) * out, 6, 0.3, 0.1, 0.3, 0.2);
        }
        int struck = 0;
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(SLAM_REACH, SLAM_HEIGHT, SLAM_REACH), foe -> packOf() == null ? CeroBeam.mayStrike(this, foe) : HollowPack.fights(this, foe))) {
            Vec3 away = foe.position().subtract(position());
            if (away.horizontalDistance() - foe.getBbWidth() * 0.5 > SLAM_REACH || Math.abs(away.y) > SLAM_HEIGHT
                    || !hasLineOfSight(foe) || !(packOf() == null ? foe.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))
                    : HollowPack.bite(this, foe))) {
                continue;
            }
            foe.knockback(0.6, -away.x, -away.z);
            foe.push(0.0, THROW_UP * (1.0 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            foe.hurtMarked = true;
            struck++;
        }
        return struck;
    }

    /** A blow to its mask while its arms are up breaks the slam off. */
    @Override
    public boolean onMaskStruck(long now) {
        boolean fresh = super.onMaskStruck(now);
        if (armsRaised()) {
            lower();
        }
        return fresh;
    }

    /** Its goals stop with its life: its arms come down here, or the model would hold them up in death. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead) {
            setFlag(FLAG_ARMS_UP, false);
        }
    }

    /** A deeper voice than other Hollows'. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    /** With its prey near and level with it, now and then, it stands and slams the ground. */
    private static final class SlamGoal extends Goal {
        private final BruteHollow brute;

        SlamGoal(BruteHollow brute) {
            this.brute = brute;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity prey = brute.getTarget();
            return prey != null && prey.isAlive() && brute.onGround() && !brute.isSeized()
                    && brute.level().getGameTime() >= brute.slamReadyAt
                    && Math.abs(prey.getY() - brute.getY()) <= SLAM_HEIGHT * 2.0
                    && brute.distanceToSqr(prey) <= SLAM_FROM * SLAM_FROM && brute.canAttack(prey)
                    && brute.getSensing().hasLineOfSight(prey);
        }

        /** Begun, it goes on though its prey runs: that is how to dodge it. */
        @Override
        public boolean canContinueToUse() {
            return brute.windUp >= 0;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            brute.windUp();
        }

        @Override
        public void stop() {
            if (brute.armsRaised()) {
                brute.lower();
            }
        }

        @Override
        public void tick() {
            LivingEntity prey = brute.getTarget();
            if (prey != null) {
                brute.getLookControl().setLookAt(prey, 30.0F, 30.0F);
            }
            if (brute.windUp >= 0 && ++brute.windUp >= WIND_UP_TICKS) {
                brute.slam();
            }
        }
    }
}
