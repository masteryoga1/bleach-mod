package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where {@link Pernida}'s nerve has knotted itself into someone, a step before that one, on Pernida's side: while it is there the
 * nerve jerks that one about and bends it, and in the end crushes it. Cut it, and it is over.
 */
public class NerveKnot extends PernidaThrall {
    /** The ticks after which it crushes whom it holds, and those from one jerk to the next. */
    public static final int HOLDS = 100, JERK_EACH = 14;
    /** How far before the one it holds it hangs, and how far from Pernida it still holds. */
    private static final double BEFORE = 1.4, REACHES = 32.0;
    /** What of Pernida's blow a jerk deals, and the crushing. */
    private static final double JERK = 0.14, CRUSH = 1.5;

    @Nullable
    private LivingEntity held;
    private int age;

    public NerveKnot(EntityType<? extends NerveKnot> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** Knots itself into this one now. */
    void take(Pernida to, LivingEntity whom) {
        belong(to);
        held = whom;
        setPos(before(to, whom));
    }

    @Nullable
    public LivingEntity held() {
        return held;
    }

    private static Vec3 before(Pernida from, LivingEntity whom) {
        Vec3 heart = whom.getBoundingBox().getCenter(), to = from.chest().subtract(heart);
        Vec3 there = heart.add(to.scale(Math.min(BEFORE, to.length() * 0.4) / Math.max(to.length(), 0.01)));
        // On this side of any wall, where it can be cut.
        BlockHitResult wall = SpiritClip.clip(whom.level(), new ClipContext(heart, there, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, whom)).block();
        if (wall.getType() != HitResult.Type.MISS) {
            there = heart.lerp(wall.getLocation(), 0.6);
        }
        return there.subtract(0.0, 0.35, 0.0);
    }

    @Override
    protected void serve(ServerLevel level, Pernida master) {
        if (held == null || !held.isAlive() || held.level() != level || !master.hunts(held) || held.distanceTo(master) > REACHES) {
            withdraw();
            return;
        }
        age++;
        setPos(before(master, held));
        setDeltaMovement(Vec3.ZERO);
        Vec3 here = position().add(0.0, 0.35, 0.0);
        if (age % 2 == 0) {
            master.nerve(level, master.chest(), here, 0.07F, 3);
            master.nerve(level, here, held.getBoundingBox().getCenter(), 0.07F, 3);
        }
        if (age % 10 == 1) {
            held.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 15, 2, false, false));
        }
        if (age >= HOLDS) {
            level.sendParticles(ParticleTypes.CRIT, here.x, here.y, here.z, 30, 0.4, 0.5, 0.4, 0.3);
            master.bends(held, CRUSH);
            playSound(ModSounds.COMPULSORY_CRUSHES.get(), 2.0F, 1.0F);
            discard();
        } else if (age % JERK_EACH == 0) {
            master.bends(held, JERK);
            // Now this way, now that, and always a little nearer.
            Vec3 pull = master.position().subtract(held.position()).multiply(1.0, 0.0, 1.0).normalize().yRot((random.nextFloat() - 0.5F) * 2.6F);
            // Whom something else has thrown up already is not thrown higher.
            held.push(pull.x * 0.5, held.onGround() ? 0.22 : 0.0, pull.z * 0.5);
            held.hurtMarked = true;
            playSound(ModSounds.COMPULSORY_TWITCHES.get(), 1.0F, 1.0F);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {
    }
}
