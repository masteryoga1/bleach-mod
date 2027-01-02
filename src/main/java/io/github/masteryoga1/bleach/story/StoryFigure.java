package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.entity.Bystander;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Somebody of the story adventure whom one can talk to. Nothing harms it, it is never saved, and only those who are in the adventure see it. */
public abstract class StoryFigure extends Mob implements StoryPart {
    private static final EntityDataAccessor<Byte> FACE = SynchedEntityData.defineId(StoryFigure.class, EntityDataSerializers.BYTE);
    /** How long it stays once its chapter is over, so that nobody is gone all at once. */
    private static final int STAYS_TICKS = 160;
    /** How long it turns to whom it talks to. */
    private static final int TALKS_TICKS = 100;

    @Nullable
    private StoryRun run;
    private int talks, over;

    StoryFigure(EntityType<? extends StoryFigure> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        // Others may build where it stands: they do not see it.
        blocksBuilding = false;
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FACE, (byte) 0);
    }

    void plays(StoryRun run, StoryFace face) {
        this.run = run;
        entityData.set(FACE, (byte) face.ordinal());
    }

    public StoryFace face() {
        return StoryFace.of(entityData.get(FACE));
    }

    @Nullable
    @Override
    public StoryRun run() {
        return run;
    }

    /** It has been asked, and answers. */
    void talks() {
        talks = TALKS_TICKS;
    }

    boolean isTalking() {
        return talks > 0;
    }

    @Override
    protected Component getTypeName() {
        return face().title();
    }

    /** The nearest of those it is there for, or null. */
    @Nullable
    LivingEntity nearest(double range) {
        return run == null ? null : level().getNearestPlayer(getX(), getY(), getZ(), range, one -> one instanceof ServerPlayer player && run.has(player.getUUID()) && !player.isSpectator());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            talks = Math.max(0, talks - 1);
            over = run == null || run.over ? over + 1 : 0;
            if (over > STAYS_TICKS) {
                ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 8, 0.2, 0.3, 0.2, 0.02);
                discard();
            }
        }
    }

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return run != null && run.has(player.getUUID());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer one) {
            Stories.touch(one, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A blow is a hand on it as well: a child hits what it wants to talk to. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer one) {
            Stories.touch(one, this);
        }
        return true;
    }

    // ---- It stays as it is ----

    /** Only {@code /kill} and the void reach it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return Bystander.spared(this, source);
    }

    /** What others shoot goes past it: they do not see it. */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }
}
