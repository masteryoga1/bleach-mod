package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.HideGame;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * One of the {@link Contender}s who plays hide-and-seek where no player does. What it does there is the game's to say
 * ({@link HideGame}): by itself it only stands. Nothing harms or shoves it, it is never saved, and is gone with its game.
 */
public final class HidePal extends PathfinderMob implements TownLook.Wearer {
    private static final EntityDataAccessor<Byte> WHO = SynchedEntityData.defineId(HidePal.class, EntityDataSerializers.BYTE);
    /** As tall as one may be that goes where players go. */
    private static final double TALLEST = 1.08;
    /** As a player that sneaks. */
    private static final EntityDimensions CROUCHED = EntityDimensions.scalable(0.6F, 1.5F).withEyeHeight(1.27F);
    /** What a body keeps of its speed from one tick to the next, on the ground. */
    private static final double KEEPS = 0.546;
    /** How long it stands about that no game knows. */
    private static final int STRAY_TICKS = 20;

    public HidePal(EntityType<? extends HidePal> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
        setPathfindingMalus(PathType.WATER, 0.0F);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 72.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WHO, (byte) 0);
    }

    // ---- Who it is ----

    public Contender who() {
        return Contender.of(entityData.get(WHO));
    }

    public void setWho(Contender who) {
        entityData.set(WHO, (byte) who.ordinal());
        getAttribute(Attributes.SCALE).setBaseValue(Math.min(TALLEST, who.look().size()));
    }

    @Override
    public TownLook look() {
        return who().look();
    }

    @Override
    protected Component getTypeName() {
        return who().called();
    }

    // ---- How it moves ----

    /** From now on it goes so fast, in blocks a second. */
    public void paces(double speed) {
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.sqrt(speed / 20.0 * (1.0 - KEEPS)));
    }

    /** It sneaks, or stands up again where it can. */
    public void crouches(boolean crouches) {
        if (crouches != isShiftKeyDown()) {
            setShiftKeyDown(crouches);
            setPose(crouches ? Pose.CROUCHING : Pose.STANDING);
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? CROUCHED : super.getDefaultDimensions(pose);
    }

    /** It turns to look that way, all of it. */
    public void faces(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > STRAY_TICKS && HideGame.of(this) == null) {
            discard();
        }
    }

    // ---- It stays as it is ----

    /** Only {@code /kill} and the void reach it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return Bystander.spared(this, source);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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
