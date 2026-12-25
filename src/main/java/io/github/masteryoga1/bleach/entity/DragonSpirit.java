package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.soul.RimeEffect;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Hyōrinmaru drawn out (see {@link MaterialisedSpirit}): his ice dragon at four times its size, coiled in the air
 * {@link #LIFT} blocks over the ground. His box is his coils and his head, without the horns and the muzzle, and nothing is
 * under it; a blade swung from the ground reaches it all the same. He flies as the Shrieker does, round what stands
 * between, and hangs a stride from his wielder at that height over its feet. He bites, and now and then hangs still while
 * frost gathers at his jaws, and looses his {@link IceDragon}, as hard a blow as the bite, at where his wielder stood as it
 * began to gather. The bite lays a coat of rime and the dragon two. A spirit's cold holds nobody ({@link RimeEffect#lay}),
 * so the wielder is slowed at the worst, and can always strike back. He wears no rime himself.
 */
public class DragonSpirit extends MaterialisedSpirit {
    /** How far over the ground he is drawn out and hangs, his size, and how high up it his head is, in blocks. */
    public static final float LIFT = 1.5F, WIDTH = 3.6F, HEIGHT = 4.4F, HEAD = 3.1F;
    /** What he steers for; with the air's drag he makes 0.28 blocks a tick, as the other spirits do over the ground. */
    private static final double FLYING_SPEED = 0.38;
    /** How far his middle keeps from his wielder's, on the further axis: within his bite, and his box clear of it. */
    private static final double KEEPS = WIDTH / 2.0 + 0.7;
    /** Ticks between two bites, between two dragons, and for which a dragon gathers. */
    private static final int BITE_TICKS = 20, DRAGON_TICKS = 120, GATHER_TICKS = 20;
    /** Ticks for which he goes on by a path once a wall has stopped or hidden him, and between two looks for one. */
    private static final int ROUND_TICKS = 40, REPATH_TICKS = 10;

    /** The Shrieker's move control reads none of its mob's fields, so it may be made here. */
    public DragonSpirit(EntityType<? extends DragonSpirit> type, Level level) {
        super(type, level);
        moveControl = new ShriekerMoveControl(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return MaterialisedSpirit.createAttributes().add(Attributes.FLYING_SPEED, FLYING_SPEED);
    }

    @Override
    public float lift() {
        return LIFT;
    }

    @Override
    protected BossEvent.BossBarColor barColour() {
        return BossEvent.BossBarColor.BLUE;
    }

    /** Made in the mob's constructor, so from constants only. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Fight());
    }

    /** Down to the ground under him, or whoever crouches there would never be bitten. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().expandTowards(0.0, -LIFT, 0.0);
    }

    /** His bite, which lays a coat if it did any harm, unless it has just won him the fight. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean bitten = super.doHurtTarget(target);
        if (bitten && !isRemoved() && target instanceof LivingEntity prey && prey.isAlive()) {
            RimeEffect.lay(prey, 1, this);
        }
        return bitten;
    }

    /** Looses his dragon from his head at this point. */
    public void looseAt(ServerLevel level, Vec3 aim) {
        Vec3 from = getEyePosition();
        IceDragon.loose(level, this, from, aim.subtract(from), (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 2);
    }

    /** He is of the same ice: no coat of rime lies on him, whoever lays it. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(ModEffects.RIME) && super.canBeAffected(effect);
    }

    /** He never falls, however often he sinks to that height. */
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /** With the horns, the muzzle and what his coils reach past his box. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.4, 1.0, 1.4);
    }

    /** How he fights the only target he ever has, as his class tells. */
    private final class Fight extends Goal {
        private int biteIn, dragonIn = DRAGON_TICKS, gathering, round;
        @Nullable
        private Vec3 aim;

        private Fight() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            aim = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity prey = getTarget();
            if (prey == null || !(level() instanceof ServerLevel server)) {
                return;
            }
            getLookControl().setLookAt(prey, 30.0F, 40.0F);
            biteIn--;
            dragonIn--;
            if (aim != null) {
                gather(server);
                return;
            }
            boolean seen = hasLineOfSight(prey);
            if (seen && dragonIn <= 0 && !hasEffect(ModEffects.BAKUDO_HELD)) {
                aim = prey.getBoundingBox().getCenter();
                gathering = GATHER_TICKS;
                dragonIn = DRAGON_TICKS;
                getNavigation().stop();
                playSound(SoundEvents.ENDER_DRAGON_GROWL, 0.8F, 1.3F);
                return;
            }
            come(prey, seen);
            if (seen && biteIn <= 0 && isWithinMeleeAttackRange(prey)) {
                biteIn = BITE_TICKS;
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(prey);
            }
        }

        /** With no wish to move he eases to a stop where he hangs. A Bakudō that holds him ends it, his dragon unloosed. */
        private void gather(ServerLevel level) {
            if (hasEffect(ModEffects.BAKUDO_HELD)) {
                aim = null;
                return;
            }
            Vec3 jaws = getEyePosition().add(calculateViewVector(getXRot(), getYHeadRot()).scale(2.4));
            SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, jaws.x, jaws.y, jaws.z, 6, 0.5, 0.5, 0.5, 0.02);
            if (--gathering <= 0) {
                looseAt(level, aim);
                aim = null;
            }
        }

        /** To a stride from his prey, on the side he is on: straight, or by a path once a wall has stopped or hidden him. */
        private void come(LivingEntity prey, boolean seen) {
            if (round <= 0 && (!seen || horizontalCollision && !isWithinMeleeAttackRange(prey))) {
                round = ROUND_TICKS;
            }
            if (round > 0 && round-- % REPATH_TICKS == 0) {
                getNavigation().moveTo(prey.getX(), prey.getY() + LIFT, prey.getZ(), 1.0);
            }
            if (round <= 0 || getNavigation().isDone()) {
                getNavigation().stop();
                Vec3 off = position().subtract(prey.position()).multiply(1.0, 0.0, 1.0);
                off = off.scale(KEEPS / Math.max(0.01, Math.max(Math.abs(off.x), Math.abs(off.z))));
                getMoveControl().setWantedPosition(prey.getX() + off.x, prey.getY() + LIFT, prey.getZ() + off.z, 1.0);
            }
        }
    }
}
