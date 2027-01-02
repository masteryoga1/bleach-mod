package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.registry.ModEntities;
import javax.annotation.Nullable;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;

/** A thing of the story adventure to put a hand on. Only those who are in it see it, it lies in nobody's way, and it is never saved. */
public final class StoryThing extends Entity implements StoryPart {
    public enum Kind {
        /** Somebody's dream, as a marble that glows. */
        DREAM
    }

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BYTE), INDEX = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(StoryThing.class, EntityDataSerializers.BOOLEAN);
    /** How long it takes to be gone once it is found. */
    public static final int BURSTS = 10;
    private static final int STRAY_TICKS = 10;

    @Nullable
    private StoryRun run;
    /** How long ago it was found. */
    private int burst;

    public StoryThing(EntityType<? extends StoryThing> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static StoryThing of(ServerLevel level, StoryRun run, Kind kind, int index, BlockPos at) {
        StoryThing thing = new StoryThing(ModEntities.STORY_THING.get(), level);
        thing.run = run;
        thing.entityData.set(KIND, (byte) kind.ordinal());
        thing.entityData.set(INDEX, (byte) index);
        thing.moveTo(at.getBottomCenter());
        return thing;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(INDEX, (byte) 0);
        builder.define(BURST, false);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    /** Which of its like it is, from 0. */
    public int index() {
        return entityData.get(INDEX);
    }

    @Nullable
    @Override
    public StoryRun run() {
        return run;
    }

    /** It is found, or needed no more: gone in a moment. */
    void burst() {
        entityData.set(BURST, true);
    }

    public boolean isBurst() {
        return entityData.get(BURST);
    }

    /** How much of it is still there, from 1 to 0. Client side. */
    public float left(float partialTick) {
        return isBurst() ? Mth.clamp(1.0F - (burst + partialTick) / BURSTS, 0.0F, 1.0F) : 1.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (isBurst()) {
            burst++;
        }
        if (!level().isClientSide) {
            if (burst > BURSTS || (run == null || run.over) && tickCount > STRAY_TICKS) {
                discard();
            }
        } else if (isBurst() || random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5) * 0.9, getY() + 0.4 + random.nextDouble() * 0.9, getZ() + (random.nextDouble() - 0.5) * 0.9, 0.0, isBurst() ? 0.15 : 0.02, 0.0);
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return run != null && run.has(player.getUUID());
    }

    // ---- A hand on it ----

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isBurst();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer one) {
            Stories.touch(one, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer one) {
            Stories.touch(one, this);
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
