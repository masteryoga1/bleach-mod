package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A ball of something about a place, for show alone: what is done to who stands in it is its maker's, one of the
 * Sternritter. It swells up, stands there and shrinks away, may be as flat as a pool, or comes down on the place, and goes
 * with its maker. Never saved. One look is no ball: {@link Look#WEDGES}, every other wedge of a round of floor gone dark, whose
 * height is the angle its first wedge begins at.
 */
public class Sphere extends Entity {
    /** What it is a ball of. */
    public enum Look { GIFT, SPACE, METEOR, ICICLE, WEDGES }

    /** The ticks in which it swells up, and those in which it shrinks away. */
    public static final int SWELLS = 8, SHRINKS = 6;
    private static final double SEEN_FROM = 96.0;
    /** How high over its place a meteor is as it comes, and an icicle. */
    private static final float FALLS_FROM = 52.0F, HANGS_AT = 12.0F;
    private static final EntityDataAccessor<Byte> DATA_LOOK = SynchedEntityData.defineId(Sphere.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(Sphere.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEIGHT = SynchedEntityData.defineId(Sphere.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DATA_BORN_AT = SynchedEntityData.defineId(Sphere.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(Sphere.class, EntityDataSerializers.INT);
    /** Whose it is. Server only. */
    @Nullable
    private Entity maker;

    public Sphere(EntityType<? extends Sphere> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** One about this place, so far to every side and so far up and down, for so many ticks; or null if the level refuses it. */
    @Nullable
    public static Sphere show(ServerLevel level, Entity maker, Look look, Vec3 middle, float radius, float height, int life) {
        Sphere sphere = new Sphere(ModEntities.SPHERE.get(), level);
        sphere.setPos(middle);
        sphere.maker = maker;
        sphere.entityData.set(DATA_LOOK, (byte) look.ordinal());
        sphere.entityData.set(DATA_RADIUS, radius);
        sphere.entityData.set(DATA_HEIGHT, height);
        sphere.entityData.set(DATA_BORN_AT, level.getGameTime());
        sphere.entityData.set(DATA_LIFE, life);
        return level.addFreshEntity(sphere) ? sphere : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_LOOK, (byte) 0);
        builder.define(DATA_RADIUS, 1.0F);
        builder.define(DATA_HEIGHT, 1.0F);
        builder.define(DATA_BORN_AT, 0L);
        builder.define(DATA_LIFE, 1);
    }

    public Look look() {
        return Look.values()[Mth.clamp(entityData.get(DATA_LOOK), 0, Look.values().length - 1)];
    }

    /** Ticks since it came, by the world's own time. Both sides. */
    public float age(float partialTick) {
        return level().getGameTime() - entityData.get(DATA_BORN_AT) + partialTick;
    }

    /** How far over its place it is now: a meteor comes down on it as its time runs out, and an icicle, ever faster. Both sides. */
    public float drop(float partialTick) {
        float gone = gone(partialTick);
        return switch (look()) {
            case METEOR -> FALLS_FROM * (1.0F - gone);
            case ICICLE -> HANGS_AT * (1.0F - gone * gone);
            default -> 0.0F;
        };
    }

    /** How much of its size it has now, from 0 to 1. Both sides. */
    public float grown(float partialTick) {
        if (look().ordinal() >= Look.METEOR.ordinal()) {
            return 1.0F;
        }
        float age = age(partialTick), part = Mth.clamp(Math.min(age / SWELLS, (entityData.get(DATA_LIFE) - age) / SHRINKS), 0.0F, 1.0F);
        return part * (2.0F - part);
    }

    /** How much of its time is gone, from 0 to 1. Both sides. */
    public float gone(float partialTick) {
        return Mth.clamp(age(partialTick) / entityData.get(DATA_LIFE), 0.0F, 1.0F);
    }

    public float radius() {
        return entityData.get(DATA_RADIUS);
    }

    public float height() {
        return entityData.get(DATA_HEIGHT);
    }

    /** It begins to shrink away now, whatever time it had left. */
    public void end() {
        entityData.set(DATA_LIFE, Math.min(entityData.get(DATA_LIFE), (int) age(0.0F) + SHRINKS));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (age(0.0F) >= entityData.get(DATA_LIFE) || maker == null || maker.isRemoved())) {
            discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position()).inflate(radius(), look() == Look.WEDGES ? 1.0 : height(), radius()).expandTowards(0.0, drop(0.0F), 0.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN_FROM * SEEN_FROM;
    }

    @Override
    public boolean canUsePortal(boolean riding) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
