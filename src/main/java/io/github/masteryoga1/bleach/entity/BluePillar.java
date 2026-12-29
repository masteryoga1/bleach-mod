package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A pillar of blue flame, by which the Wandenreich comes: it shoots up out of the ground where anyone can see it, burns
 * whoever stands in it but the Quincy it brings, and at {@link #ARRIVE_AT} those stand in it; then it dies down. Never saved.
 */
public class BluePillar extends Entity {
    /** Its times in ticks from its birth: it has shot up, it sets down whom it brings, and it is gone. */
    public static final int RISE_TICKS = 10, ARRIVE_AT = 30, END_AGE = 60;
    /** How high it stands, and half its width: a soldier's, and that of one of the empire's best. */
    public static final float HEIGHT = 28.0F, SMALL = 0.9F, GREAT = 2.2F;
    private static final int BURNS_EACH = 10;
    private static final float BURN = 4.0F;

    private static final EntityDataAccessor<Long> DATA_BORN_AT =
            SynchedEntityData.defineId(BluePillar.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_HALF_WIDTH =
            SynchedEntityData.defineId(BluePillar.class, EntityDataSerializers.FLOAT);

    /** Whether it is no blue flame but Bazz-B's, off his two fingers. */
    private static final EntityDataAccessor<Boolean> DATA_RED =
            SynchedEntityData.defineId(BluePillar.class, EntityDataSerializers.BOOLEAN);

    /** Whom it brings, not yet in the level. Server only. */
    private List<? extends WandenreichQuincy> brings = List.of();
    /** Whose art it is, or null for one that burns whoever stands in it. Server only. */
    @Nullable
    private WandenreichQuincy by;

    public BluePillar(EntityType<? extends BluePillar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Raises one here, on the ground, that brings these; or null, and they are let go, if the level refuses it. */
    public static BluePillar raise(ServerLevel level, Vec3 at, float halfWidth, List<? extends WandenreichQuincy> brings) {
        return raise(level, at, halfWidth, brings, null, false);
    }

    /** One that brings nobody, off this one, and burns only whom it may strike; red is Bazz-B's Burner Finger 2. */
    public static BluePillar flare(ServerLevel level, Vec3 at, WandenreichQuincy by, boolean red) {
        return raise(level, at, GREAT, List.of(), by, red);
    }

    private static BluePillar raise(ServerLevel level, Vec3 at, float halfWidth, List<? extends WandenreichQuincy> brings,
                                    @Nullable WandenreichQuincy by, boolean red) {
        BluePillar pillar = new BluePillar(ModEntities.BLUE_PILLAR.get(), level);
        pillar.setPos(at);
        pillar.entityData.set(DATA_RED, red);
        pillar.entityData.set(DATA_BORN_AT, level.getGameTime());
        pillar.entityData.set(DATA_HALF_WIDTH, halfWidth);
        pillar.brings = brings;
        pillar.by = by;
        if (!level.addFreshEntity(pillar)) {
            brings.forEach(Entity::discard);
            return null;
        }
        pillar.playSound(ModSounds.BLUE_PILLAR.get(), halfWidth > SMALL ? 5.0F : 3.0F, halfWidth > SMALL ? 0.8F : 1.1F);
        return pillar;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BORN_AT, 0L);
        builder.define(DATA_HALF_WIDTH, SMALL);
        builder.define(DATA_RED, false);
    }

    public boolean red() {
        return entityData.get(DATA_RED);
    }

    /** Ticks since its birth, by the world's own time. Both sides. */
    public long age() {
        return level().getGameTime() - entityData.get(DATA_BORN_AT);
    }

    /** Half its width now, from 0 as it shoots up, full, to 0 as it dies down. Both sides. */
    public float halfWidth(float partialTick) {
        float age = age() + partialTick;
        float share = Math.min(age / RISE_TICKS, (END_AGE - age) / (END_AGE - ARRIVE_AT - 8.0F));
        return entityData.get(DATA_HALF_WIDTH) * Mth.clamp(share, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        long age = age();
        float half = halfWidth(0.0F);
        if (age % 2 == 0 && half > 0.0F) {
            server.sendParticles(red() ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.3, getZ(), 6, half * 0.6, 0.2, half * 0.6, 0.06);
        }
        if (age % BURNS_EACH == 0 && half > 0.0F) {
            burn(half);
        }
        if (age >= ARRIVE_AT && !brings.isEmpty()) {
            List<? extends WandenreichQuincy> now = brings;
            brings = List.of();
            now.forEach(server::addFreshEntity);
        }
        if (age >= END_AGE) {
            discard();
        }
    }

    private void burn(float half) {
        for (LivingEntity caught : level().getEntitiesOfClass(LivingEntity.class,
                new AABB(position(), position()).inflate(half, 0.0, half).expandTowards(0.0, HEIGHT, 0.0),
                caught -> !(caught instanceof WandenreichQuincy) && (by == null || SpiritProjectiles.mayStrike(by, caught)))) {
            if (caught.hurt(damageSources().inFire(), BURN)) {
                caught.igniteForSeconds(3.0F);
            }
        }
    }

    /** Whoever it has not set down yet goes with it. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        // Gone with its chunk, so are they; else they are let go.
        RemovalReason why = getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK ? RemovalReason.UNLOADED_TO_CHUNK
                : RemovalReason.DISCARDED;
        brings.forEach(each -> each.remove(why));
        brings = List.of();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5, 0.0, 1.5).expandTowards(0.0, HEIGHT, 0.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0 * 128.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
