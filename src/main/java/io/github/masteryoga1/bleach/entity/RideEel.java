package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.ride.RideKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The body of a dune eel, which swims through sand as others do through water, and is half as fast on hard ground. Only its
 * head is there to touch: the rest is drawn, and sat on, along the way the head has come.
 */
public class RideEel extends RideBeast {
    /** How many lengths of body follow the head, the last of them the tail, and how far apart they are. */
    public static final int LENGTHS = 7;
    public static final double GAP = 1.0;
    /** How far behind the head the first sits, and each other behind the one before. */
    private static final double SADDLE = 1.0, NEXT_SEAT = 1.0;
    private static final float ON_HARD_GROUND = 0.5F;

    /** How wide a ring it lies in, in a picture, from the middle. */
    private static final double COIL = 1.5;

    private final BodyTrail trail = new BodyTrail();
    /** Whether the ground it last touched was sand. */
    private boolean sandy;

    public RideEel(EntityType<? extends RideBeast> type, Level level, RideKind kind) {
        super(type, level, kind);
    }

    @Override
    public void tick() {
        super.tick();
        trail.follow(this, LENGTHS * GAP);
        if (onGround()) {
            sandy = onSand();
        }
        if (level().isClientSide && onGround() && sandy && walkAnimation.speed() > 0.5F) {
            spray();
        }
    }

    private boolean onSand() {
        BlockState ground = getBlockStateOn();
        return ground.is(BlockTags.SAND) || ground.is(ModBlocks.WHITE_SAND.get()) || ground.is(ModBlocks.RAKED_SAND.get());
    }

    /** The sand it swims through flies up beside its head. */
    private void spray() {
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn());
        Vec3 aside = Vec3.directionFromRotation(0.0F, getYRot() + 90.0F).scale(0.6);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(sand, getX() + side * aside.x, getY() + 0.1, getZ() + side * aside.z, side * aside.x * 4.0, 2.5, side * aside.z * 4.0);
            }
        }
    }

    /** The place on the ground so far behind its head, along the way it came. */
    public Vec3 behind(double back, float partialTick) {
        return trail.behind(this, back, partialTick);
    }

    /** In a picture it lies in a ring. */
    @Override
    protected void pose() {
        trail.ring(position(), COIL, LENGTHS * GAP);
    }

    @Override
    public double pictureOffset() {
        return -COIL;
    }

    /** All of it, so that it is drawn while any of it is in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate((LENGTHS + 1) * GAP);
    }

    /** It turns, and does not go backward: its body would come out before its head. */
    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(0.0, 0.0, Math.max(0.0F, rider.zza));
    }

    @Override
    protected float ground() {
        return sandy ? 1.0F : ON_HARD_GROUND;
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        int seat = getPassengers().indexOf(rider);
        if (seat >= 0) {
            Vec3 at = behind(SADDLE + NEXT_SEAT * seat, 1.0F), held = rider.getVehicleAttachmentPoint(this);
            move.accept(rider, at.x - held.x, at.y + kind().seatHigh() - held.y, at.z - held.z);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.SAND_STEP, isVehicle() ? 0.5F : 0.2F, 0.6F);
    }
}
