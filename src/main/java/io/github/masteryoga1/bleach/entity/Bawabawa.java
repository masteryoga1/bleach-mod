package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.world.NelCompany;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Bawabawa, the great eel of a Hollow that lives in Dondochakka's stomach and swims through the dunes with Nel's friend on
 * his head and the others on his back ({@link NelCompany}). His body is no more than his head: the rest is drawn, and
 * ridden, along the way the head has come. Nothing harms him, and he is never saved.
 */
public class Bawabawa extends Mob {
    /** How many lengths of body follow the head, the last of them the tail, and how far apart they are. */
    public static final int LENGTHS = 8;
    public static final double GAP = 1.45;
    private static final int SEATS = 5;
    /** How high a rider sits; how far behind the head the second sits, and each after it behind the last. */
    private static final double SADDLE = 1.62, SECOND_SEAT = 1.9, NEXT_SEAT = 1.35;
    /** The most he turns in a tick, in degrees; his share of his speed off the sand. */
    private static final float TURN = 7.0F, OFF_SAND = 0.25F;
    /** What a foe he swims into takes, and the share of his speed it takes. */
    private static final float RAM = 8.0F;
    private static final double RAMS_FROM = 0.5;
    private static final float REIRYOKU = 700.0F;
    /** Blocks a second for each point of a ridden creature's speed over common ground. */
    private static final double PACE = 43.17;
    private static final int STEPS = 240;

    /** Where the head has been, the latest first; on both sides. */
    private final List<Vec3> way = new ArrayList<>();
    private Vec3 before = Vec3.ZERO;

    public Bawabawa(EntityType<? extends Bawabawa> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
        if (!level.isClientSide) {
            SoulData soul = getData(SoulAttachments.SOUL);
            SoulLogic.initialize(soul);
            SoulLogic.changeState(soul, SoulState.HOLLOW);
            soul.setMaxReiryoku(REIRYOKU);
            soul.setReiryoku(REIRYOKU);
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BleachConfig.get(BleachConfig.BAWABAWA_SPEED) / PACE);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.37)
                .add(Attributes.STEP_HEIGHT, 2.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 100.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ---- His body ----

    @Override
    public void tick() {
        super.tick();
        follow();
        if (level() instanceof ServerLevel server) {
            swims(server);
        }
    }

    /** The way the head has come grows by this tick; one put somewhere else lies straight out behind it. */
    private void follow() {
        Vec3 here = position();
        if (!way.isEmpty() && way.getFirst().distanceToSqr(here) > 25.0) {
            way.clear();
        }
        if (way.isEmpty()) {
            Vec3 back = Vec3.directionFromRotation(0.0F, getYRot()).scale(-1.0);
            for (int i = 0; i <= LENGTHS * 2; i++) {
                way.add(here.add(back.scale(i)));
            }
        } else if (way.getFirst().distanceToSqr(here) > 0.0025) {
            way.addFirst(here);
            while (way.size() > STEPS) {
                way.removeLast();
            }
        }
    }

    /** The place on the ground so far behind the head, along the way it came. */
    public Vec3 behind(double back, float partialTick) {
        Vec3 from = getPosition(partialTick);
        if (way.isEmpty()) {
            return from.subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(back));
        }
        double left = back + from.distanceTo(way.getFirst()); // Between two ticks the head is not yet where it last was.
        Vec3 at = way.getFirst(), last = Vec3.directionFromRotation(0.0F, getYRot()).scale(-1.0);
        for (int i = 1; i < way.size(); i++) {
            Vec3 step = way.get(i).subtract(at);
            double length = step.length();
            if (length >= left) {
                return at.add(step.scale(left / length));
            }
            left -= length;
            at = way.get(i);
            last = length > 1.0E-4 ? step.scale(1.0 / length) : last;
        }
        return at.add(last.scale(left));
    }

    /** All of him, so that he is drawn while any of him is in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate((LENGTHS + 1) * GAP);
    }

    /** What he throws up as he swims, for those who see spirits, and whom he swims into. */
    private void swims(ServerLevel level) {
        Vec3 moved = position().subtract(before).multiply(1.0, 0.0, 1.0);
        before = position();
        double speed = moved.length();
        if (speed < 0.1 || speed > 5.0) {
            return;
        }
        if (tickCount % 2 == 0 && !getBlockStateOn().isAir()) {
            SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.2, getZ(),
                    14, 1.0, 0.1, 1.0, 0.2);
        }
        if (tickCount % 5 == 0) {
            playSound(SoundEvents.SAND_BREAK, 0.9F, 0.5F);
        }
        if (speed >= RAMS_FROM * getAttributeValue(Attributes.MOVEMENT_SPEED) * PACE / 20.0 && getControllingPassenger() instanceof ServerPlayer rider) {
            float harm = RAM * (float) BleachConfig.get(BleachConfig.NEL_BROTHERS_DAMAGE);
            AABB ahead = getBoundingBox().inflate(0.4, 0.2, 0.4).move(moved);
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, ahead, one -> NelCompany.fair(rider, one))) {
                if (harm > 0.0F && foe.hurt(damageSources().mobAttack(this), harm)) {
                    foe.knockback(1.4, -moved.x, -moved.z);
                }
            }
        }
    }

    /** Whether he lies on sand, without which he cannot live. */
    private boolean onSand() {
        return getBlockStateOn().is(ModBlocks.WHITE_SAND.get()) || getBlockStateOn().is(BlockTags.SAND);
    }

    // ---- Who rides him ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !SoulLogic.seesSpirits(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer soul) {
            if (soul.isShiftKeyDown()) {
                NelCompany.sendsBack(soul, this);
            } else {
                soul.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < SEATS;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player rider ? rider : null;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(Mth.approachDegrees(getYRot(), rider.getYRot(), TURN), 0.0F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(0.0, 0.0, rider.zza > 0.0F ? rider.zza : rider.zza * 0.25F);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (onSand() || !onGround() ? 1.0F : OFF_SAND);
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        int seat = getPassengers().indexOf(rider);
        if (seat < 0) {
            return;
        }
        Vec3 at = seat == 0 ? position() : behind(SECOND_SEAT + NEXT_SEAT * (seat - 1), 1.0F);
        Vec3 held = rider.getVehicleAttachmentPoint(this);
        move.accept(rider, at.x - held.x, at.y + SADDLE - held.y, at.z - held.z);
        if (rider instanceof NelFriend friend) {
            friend.setYBodyRot(getYRot());
        }
    }

    /** Beside where it sat, if there is room, on either side; else where his head is. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        Vec3 aside = Vec3.directionFromRotation(0.0F, getYRot() + 90.0F).scale((getBbWidth() + rider.getBbWidth()) * 0.5 + 0.4);
        for (Vec3 at : new Vec3[] {rider.position().add(aside), rider.position().subtract(aside), position().add(aside), position().subtract(aside)}) {
            for (double up = 1.0; up >= -2.0; up--) {
                Vec3 place = DismountHelper.findSafeDismountLocation(rider.getType(), level(), BlockPos.containing(at.x, getY() + up, at.z), false);
                if (place != null) {
                    return place;
                }
            }
        }
        return position();
    }

    // ---- What nothing does to him ----

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return attacker instanceof Player;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    /** Pushes only what can touch a spirit. */
    @Override
    protected void doPush(Entity entity) {
        if (SpiritSenses.bodiesTouch(this, entity)) {
            super.doPush(entity);
        }
    }

    /** Every sound goes only to those who can hear spirits. Nothing is played on the client. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (!isSilent() && !level().isClientSide) {
            SpiritSenses.play(this, sound, getSoundSource(), volume, pitch, false);
        }
    }

    /** His call: he has come out, or goes back in. */
    public void calls(float pitch) {
        playSound(ModSounds.BAWABAWA_CALLS.get(), 1.4F, pitch);
    }

    @Override
    protected int getBaseExperienceReward() {
        return 0;
    }
}
