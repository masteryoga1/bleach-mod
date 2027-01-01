package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

/**
 * One of the things a festival is made of ({@link FestivalThing}): a stall, the drum, a string of lanterns, the gate. It stands
 * while the festival is on and is gone with it, never saved, so that no town, however old, is changed by it. A stall is solid, and
 * a hand laid on it anywhere is a word with whoever keeps it.
 */
public final class FestivalProp extends Entity {
    private static final EntityDataAccessor<Byte> THING = SynchedEntityData.defineId(FestivalProp.class, EntityDataSerializers.BYTE);
    /** What the server tells of a drum that was beaten. */
    private static final byte BEATEN = 64;
    /** How far off it is still drawn. */
    private static final double SEEN = 160.0;

    /** When the drum was last beaten, by this thing's own age. Client side. */
    private int beaten = -100;

    public FestivalProp(EntityType<? extends FestivalProp> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static FestivalProp of(EntityType<FestivalProp> type, Level level, FestivalThing thing, double x, double y, double z, float yaw) {
        FestivalProp prop = new FestivalProp(type, level);
        prop.entityData.set(THING, (byte) thing.ordinal());
        prop.moveTo(x, y, z, yaw, 0.0F);
        return prop;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(THING, (byte) FestivalThing.RIVER.ordinal());
    }

    public FestivalThing thing() {
        return FestivalThing.of(entityData.get(THING));
    }

    /** How long ago the drum was beaten, in ticks. */
    public float sinceBeaten(float partialTick) {
        return tickCount - beaten + partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel here && tickCount % 20 == 0 && !Festival.on(here)) {
            discard();
        }
    }

    // ---- The room it takes ----

    @Override
    protected AABB makeBoundingBox() {
        FestivalThing thing = thing();
        return thing.solid() ? thing.room(getX(), getY(), getZ(), getYRot()) : super.makeBoundingBox();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (THING.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    @Override
    public void setYRot(float yaw) {
        super.setYRot(yaw);
        setBoundingBox(makeBoundingBox());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return thing().room(getX(), getY(), getZ(), getYRot()).inflate(1.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN * SEEN;
    }

    @Override
    public boolean canBeCollidedWith() {
        return thing().solid();
    }

    @Override
    public boolean isPickable() {
        return thing().solid();
    }

    // ---- A hand on it ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!thing().solid() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor && !visitor.isSpectator()) {
            FestivalStalls.use(visitor, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A blow does nothing to it, but the drum is there to be hit. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer visitor && thing() == FestivalThing.DRUM) {
            FestivalStalls.use(visitor, this);
        }
        return true;
    }

    /** Has all who see it see it shake. */
    public void beat() {
        level().broadcastEntityEvent(this, BEATEN);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == BEATEN) {
            beaten = tickCount;
        } else {
            super.handleEntityEvent(event);
        }
    }

    // ---- Nothing moves or harms it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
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
