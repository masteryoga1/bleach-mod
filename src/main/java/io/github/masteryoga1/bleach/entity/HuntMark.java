package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.hunt.Hunt;
import io.github.masteryoga1.bleach.hunt.Hunts;
import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;

/**
 * What a treasure hunt has led to ({@link Hunts}): a note that hangs in the air, the red cross to dig at, or the chest that was under
 * it. Only those who hunt see it, and it is never saved: it stands there while one of them is near.
 */
public final class HuntMark extends Entity {
    /** What it is, and how much room a hand finds it in. */
    public enum Kind {
        NOTE(0.9F, 1.2F), CROSS(1.5F, 0.6F), CHEST(1.0F, 0.9F);

        private final EntityDimensions room;

        Kind(float wide, float high) {
            room = EntityDimensions.fixed(wide, high);
        }
    }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(HuntMark.class, EntityDataSerializers.BYTE), DIGS = SynchedEntityData.defineId(HuntMark.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(HuntMark.class, EntityDataSerializers.BOOLEAN);
    /** How long a chest that everybody has emptied still stands there. */
    private static final int LEAVES_TICKS = 60;
    /** How fast its lid goes up, and how fast it rises out of the ground, as a share a tick. Client side. */
    private static final float LIFTS = 0.1F;

    /** Who sees it. Server side. */
    private Set<UUID> seen = Set.of();
    private int leaves = -1;
    private float lid, lidBefore, risen, risenBefore;

    public HuntMark(EntityType<? extends HuntMark> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static HuntMark of(ServerLevel level, Hunt hunt, BlockPos at, double floor) {
        HuntMark mark = new HuntMark(ModEntities.HUNT_MARK.get(), level);
        mark.seen = hunt.souls();
        mark.show(hunt);
        mark.moveTo(at.getX() + 0.5, floor, at.getZ() + 0.5, level.random.nextInt(4) * 90.0F, 0.0F);
        return mark;
    }

    /** Has it look as the hunt stands. */
    public void show(Hunt hunt) {
        entityData.set(KIND, (byte) hunt.kind().ordinal());
        entityData.set(DIGS, (byte) Math.min(hunt.digs(), Hunt.DIGS));
        entityData.set(OPEN, hunt.opened());
    }

    /** It is over: gone in a moment. */
    public void leave() {
        if (leaves < 0) {
            leaves = LEAVES_TICKS;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(DIGS, (byte) 0);
        builder.define(OPEN, false);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    /** How much of the ground over the treasure is dug away, from 0 to 1. */
    public float dug() {
        return (float) entityData.get(DIGS) / Hunt.DIGS;
    }

    /** How far its lid is open, and how far the chest is out of the ground, from 0 to 1. */
    public float lid(float partialTick) {
        return Mth.lerp(partialTick, lidBefore, lid);
    }

    public float risen(float partialTick) {
        return Mth.lerp(partialTick, risenBefore, risen);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (leaves >= 0 && leaves-- == 0) {
                discard();
            }
            return;
        }
        lidBefore = lid;
        risenBefore = risen;
        lid = entityData.get(OPEN) ? Math.min(1.0F, lid + LIFTS) : 0.0F;
        // One that was out already as it came into sight does not rise anew.
        risen = kind() != Kind.CHEST ? 0.0F : tickCount < 3 ? 1.0F : Math.min(1.0F, risen + LIFTS);
        if (random.nextInt(kind() == Kind.NOTE ? 4 : 7) == 0) {
            level().addParticle(ParticleTypes.WAX_OFF, getRandomX(0.9), getY() + random.nextDouble() * (kind() == Kind.CROSS ? 0.4 : 1.3), getRandomZ(0.9), 0.0, 0.5, 0.0);
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return seen.contains(player.getUUID());
    }

    // ---- The room it takes ----

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return kind().room;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    /** What others shoot goes past it: they do not see it. */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    // ---- A hand on it ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer finder) {
            Hunts.touch(finder, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A blow does as well: a spade is used so by whoever has one in hand. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer finder) {
            Hunts.touch(finder, this);
        }
        return true;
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
