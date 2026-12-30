package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hand of stone that {@link Pernida}'s nerves raise out of the ground: a picture and nothing more, as a {@link Sphere} is.
 * The harm is Pernida's own. Never saved.
 */
public class StoneHand extends Entity {
    /** How long it stands, and the ticks in which it shoots up and sinks back. */
    public static final int STANDS = 36, RISES = 3, SINKS = 10;
    private static final EntityDataAccessor<Long> DATA_BORN_AT = SynchedEntityData.defineId(StoneHand.class, EntityDataSerializers.LONG);

    public StoneHand(EntityType<? extends StoneHand> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void raise(ServerLevel level, Vec3 at, float yaw) {
        StoneHand hand = new StoneHand(ModEntities.STONE_HAND.get(), level);
        hand.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        hand.entityData.set(DATA_BORN_AT, level.getGameTime());
        level.addFreshEntity(hand);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BORN_AT, 0L);
    }

    private float age(float partialTick) {
        return level().getGameTime() - entityData.get(DATA_BORN_AT) + partialTick;
    }

    /** How much of it is out of the ground, from 0 to 1. Both sides. */
    public float risen(float partialTick) {
        float age = age(partialTick);
        return Mth.clamp(Math.min(age / RISES, (STANDS - age) / SINKS), 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && age(0.0F) >= STANDS) {
            discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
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
