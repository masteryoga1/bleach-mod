package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a Bankai has out about its wielder that goes on its own feet: up out of the ground, over it, and after whom he fights.
 * It is no creature: no blow finds it, nothing hunts it, bodies pass through it, and it is never saved.
 */
public abstract class Summoned extends Entity {
    /** How much faster it falls each tick. */
    private static final double FALLS = 0.08;

    /** Whose Bankai it is. Server side. */
    @Nullable
    protected Player wielder;
    // Client side: where the server last had it, in how many ticks it will be there, and how far it has gone.
    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYRot;
    private float gone, goneBefore;

    protected Summoned(EntityType<? extends Summoned> type, Level level) {
        super(type, level);
    }

    /** Whether he is there in this world to have it out. */
    protected final boolean isFollowed() {
        return wielder != null && wielder.isAlive() && wielder.level() == level();
    }

    /** One tick this way over the ground, falling if there is none. */
    protected final void crawl(Vec3 way) {
        double falls = onGround() ? 0.0 : Math.max(getDeltaMovement().y, -2.0);
        move(MoverType.SELF, new Vec3(way.x, falls - FALLS, way.z));
        setDeltaMovement(way.x, onGround() ? 0.0 : falls - FALLS, way.z);
    }

    /** Turns toward this yaw, by so many degrees at most. */
    protected final void turn(float yaw, float most) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
    }

    /** The yaw of this way. */
    protected static float yawOf(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** The ground here, a little over his feet or under them, that it has room on and that he could see, or null. */
    @Nullable
    protected final Vec3 ground(ServerLevel level, Player wielder, Vec3 over) {
        for (int up = 2; up >= -4 && level.isLoaded(BlockPos.containing(over)); up--) {
            AABB box = getDimensions(getPose()).makeBoundingBox(over.add(0.0, up + 0.01, 0.0));
            if (level.noCollision(this, box) && !level.noCollision(this, box.move(0.0, -1.0, 0.0))
                    && open(level, wielder, box.getCenter())) {
                return over.add(0.0, up, 0.0);
            }
        }
        return null;
    }

    /** Whether no stone is between his eyes and here. */
    protected static boolean open(ServerLevel level, Player wielder, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(wielder.getEyePosition(), to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder)).block().getType() == HitResult.Type.MISS;
    }

    /** So much dust about it, so far to each side, as it comes or goes. */
    protected final void dust(ServerLevel level, int much, double wide) {
        SpiritSenses.particles(level, ParticleTypes.POOF, getX(), getY() + 1.0, getZ(), much, wide, 0.8, wide, 0.02);
    }

    // ---- What a client sees ----

    /** One tick of a client's: it goes to where the server last had it. */
    protected void follow() {
        goneBefore = gone;
        if (lerpSteps > 0) {
            double x = getX(), z = getZ();
            lerpPositionAndRotationStep(lerpSteps, lerpTo.x, lerpTo.y, lerpTo.z, lerpYRot, 0.0);
            lerpSteps--;
            gone += (float) Math.min(1.0, Math.hypot(getX() - x, getZ() - z));
        }
    }

    /** How far it has gone, in blocks. */
    public final float gone(float partialTick) {
        return Mth.lerp(partialTick, goneBefore, gone);
    }

    @Override
    public final void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYRot = yRot;
        lerpSteps = steps;
    }

    // ---- No creature ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** No steps, sounds or splashes, which the unaware would hear or see. */
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void doWaterSplashEffect() {
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    /** Redstone ore does not light up under it, nor does it wear out turtle eggs. */
    @Override
    public boolean isSteppingCarefully() {
        return true;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
