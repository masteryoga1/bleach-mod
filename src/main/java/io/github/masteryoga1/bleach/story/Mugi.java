package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Mugi, a little baku on a little cloud, who goes along in the story adventure. It floats near whoever is nearest, a little ahead and
 * to the side so that it is seen, and keeps out of the way while there is a fight.
 */
public final class Mugi extends StoryFigure {
    private static final EntityDataAccessor<Boolean> BUSY = SynchedEntityData.defineId(Mugi.class, EntityDataSerializers.BOOLEAN);
    /** How near and how far off its friend it floats before it looks for another place, and how far off is so far that it is there at once. */
    private static final double CLOSE = 1.3, FAR = 4.5, LOST = 20.0;
    private static final double AHEAD = 2.6, FASTEST = 0.42;
    /** How long it takes a bite, in ticks. */
    public static final int BITE = 12;

    @Nullable
    private Vec3 waits;
    /** Where it floats to; null while it has yet to look for a place. */
    @Nullable
    private Vec3 goes;
    /** How long ago it began to eat something. */
    private int bite = BITE;

    public Mugi(EntityType<? extends Mugi> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        goes = position();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }

    static Mugi of(ServerLevel level, StoryRun run, Vec3 at) {
        Mugi mugi = new Mugi(ModEntities.MUGI.get(), level);
        mugi.plays(run, StoryFace.MUGI);
        mugi.moveTo(at);
        mugi.goes = at;
        return mugi;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BUSY, false);
    }

    /** It stays here. */
    void waits(Vec3 at) {
        waits = at;
        entityData.set(BUSY, false);
    }

    /** It goes along, and while they fight it floats over them. */
    void follows(boolean fight) {
        waits = null;
        if (entityData.get(BUSY) && !fight) {
            // Down again, to where it can be talked to.
            goes = null;
        }
        entityData.set(BUSY, fight);
    }

    /** It eats what is left of a bad dream. */
    void eats() {
        bite = 0;
        level().broadcastEntityEvent(this, (byte) 60);
        playSound(SoundEvents.GENERIC_EAT, 0.7F, 1.5F);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == 60) {
            bite = 0;
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** How far it is with a bite, from 0 to 1, or 1 when it eats nothing. Client side. */
    public float bite(float partialTick) {
        return Mth.clamp((bite + partialTick) / BITE, 0.0F, 1.0F);
    }

    /** In a fight no blow that was meant for a foe is caught by it. */
    @Override
    public boolean isPickable() {
        return super.isPickable() && !entityData.get(BUSY);
    }

    @Override
    public void tick() {
        super.tick();
        bite = Math.min(BITE, bite + 1);
        if (level().isClientSide && random.nextInt(12) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getY() + random.nextDouble() * 0.3, getRandomZ(0.8), 0.0, 0.01, 0.0);
        }
    }

    @Override
    protected void customServerAiStep() {
        LivingEntity near = nearest(64.0);
        if (near != null) {
            getLookControl().setLookAt(near, 30.0F, 30.0F);
        }
        if (waits != null) {
            goes = waits;
        } else if (near != null) {
            boolean busy = entityData.get(BUSY);
            Vec3 over = near.getEyePosition().add(0.0, 1.6, 0.0);
            double far = goes == null ? LOST : goes.distanceTo(busy ? over : near.getEyePosition());
            if (far > (busy ? 3.0 : FAR) || !busy && far < CLOSE) {
                goes = busy ? free(near, over) : beside(near);
            }
            if (distanceToSqr(near) > LOST * LOST) {
                moveTo(goes);
            }
        }
        Vec3 way = goes == null ? Vec3.ZERO : goes.subtract(position());
        double fast = Math.min(FASTEST * (way.length() > 6.0 ? 2.0 : 1.0), way.length() * 0.16);
        setDeltaMovement(way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(fast));
        setYBodyRot(Mth.approachDegrees(yBodyRot, getYHeadRot(), 10.0F));
    }

    /** A little ahead of this one, to the side where it is already, at the height of its breast. */
    Vec3 beside(LivingEntity near) {
        Vec3 left = beside(near, -28.0F), right = beside(near, 28.0F);
        return free(near, distanceToSqr(left) < distanceToSqr(right) ? left : right);
    }

    private static Vec3 beside(LivingEntity near, float turn) {
        return near.getEyePosition().add(Vec3.directionFromRotation(0.0F, near.getYRot() + turn).scale(AHEAD * Math.max(1.0, near.getBbHeight() / 2.5))).add(0.0, -0.75, 0.0);
    }

    /** That place, or as far to it as one sees from there. */
    private Vec3 free(LivingEntity near, Vec3 wanted) {
        Vec3 from = near.getEyePosition();
        HitResult hit = SpiritClip.clip(level(), new ClipContext(from, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
        return hit.getType() == HitResult.Type.MISS ? wanted : from.lerp(hit.getLocation(), 0.75);
    }

    /** It flies where it will. */
    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
