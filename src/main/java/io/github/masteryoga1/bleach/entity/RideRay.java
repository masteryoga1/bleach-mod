package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.Rides;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The body of a sky ray, which flies with its friend on its back: no higher over the land than {@link #CEILING}, and low over
 * it in a fight, which frightens it. By itself it glides over the ground. In the air nobody gets off it: sneaking takes it down.
 */
public class RideRay extends RideBeast {
    /** How high over what is below it flies, and in a fight. */
    public static final int CEILING = 24, LOW = 3;
    /** How long a fight frightens it. */
    private static final int FRIGHT_TICKS = 100;
    /** How near the ground its riders can get off. */
    private static final double STEPS_OFF = 1.6;
    /** How high it keeps off the ground while it is ridden. */
    private static final double HOVER = 0.5;
    /** Blocks a tick up and down, and down from too high up. */
    private static final double RISE = 0.34, SINK = 0.25, FALL = 0.14;
    /** How close over water it dives into it, and how steeply its friend looks down then. */
    private static final double SKIMS = 1.5;
    private static final float DIVES_FROM = 25.0F;
    private static final float UNDER_WATER = 0.65F, BACKWARD = 0.3F;
    /** How much of the way it wants to go it takes up each tick. */
    private static final double EAGER = 0.2;
    private static final int SOFT_FALL_TICKS = 200, FLAP_TICKS = 24;
    /** How high it keeps over lava. */
    private static final double SHUNS = 2.5;
    /** From where on its back to where its riders' heads end, and how far to each side of its middle. */
    private static final double BACK = 0.9, HEADS = 1.05, SHOULDERS = 0.35;

    /** What is under it, and how much air is between: {@link Double#NaN} over nothing at all. */
    private record Under(double air, FluidState fluid) {
        boolean water() {
            return fluid.is(FluidTags.WATER);
        }

        boolean lava() {
            return fluid.is(FluidTags.LAVA);
        }
    }

    private int fright;

    public RideRay(EntityType<? extends RideBeast> type, Level level, RideKind kind) {
        super(type, level, kind);
    }

    // ---- How it flies ----

    /**
     * What ground, water or lava is under it, looked for as far as a little over its ceiling: that much air if it is further
     * down, and {@link Double#NaN} if there is nothing at all.
     */
    private Under under() {
        int far = CEILING + 4, floor = level().getMinBuildHeight();
        BlockPos.MutableBlockPos at = blockPosition().mutable();
        for (int down = 0; at.getY() >= floor; down++) {
            if (down > far) {
                int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ());
                // With land over it too, as under an island of the End, only a look all the way down tells.
                if (top <= at.getY()) {
                    return new Under(top > floor ? far : Double.NaN, Fluids.EMPTY.defaultFluidState());
                }
            }
            BlockState block = level().getBlockState(at);
            VoxelShape shape = block.getCollisionShape(level(), at);
            double top = !block.getFluidState().isEmpty() ? 1.0 : shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y);
            if (top > 0.0 && at.getY() + top <= getY() + 0.01) {
                return new Under(Mth.clamp(getY() - at.getY() - top, 0.0, far), block.getFluidState());
            }
            at.move(0, -1, 0);
        }
        return new Under(Double.NaN, Fluids.EMPTY.defaultFluidState());
    }

    /** Whether who leaves it here has a fall before it, or lava. */
    private boolean isHigh() {
        if (onGround() || isInWater()) {
            return false;
        }
        Under under = under();
        return under.lava() || !(under.air() <= STEPS_OFF);
    }

    /** Whether it holds on to its riders, who would fall from here. */
    public boolean holdsOn() {
        return isVehicle() && !isWild() && isHigh();
    }

    /** Whether a fight has frightened it. */
    public boolean fliesLow() {
        return flag(FLIES_LOW);
    }

    @Override
    public void travel(Vec3 input) {
        if (getControllingPassenger() instanceof Player rider) {
            if (isControlledByLocalInstance()) {
                fly(rider);
            }
            return;
        }
        super.travel(input);
        // It lets itself down like a leaf.
        if (!onGround() && !isInWater() && getDeltaMovement().y < -FALL) {
            setDeltaMovement(getDeltaMovement().x, -FALL, getDeltaMovement().z);
        }
    }

    private void fly(Player rider) {
        boolean sinks = rider.isShiftKeyDown();
        Under under = under();
        // Close over water, one that looks down into it dives.
        boolean wet = isInWater() || under.water() && under.air() < SKIMS && rider.zza > 0.0F && rider.getXRot() > DIVES_FROM;
        double over = wet ? 1.0 : under.air(), ceiling = fliesLow() ? LOW : CEILING;
        double up = ((LivingEntityAccessor) rider).bleach$wantsToJump() ? RISE : sinks ? -RISE : 0.0;
        if (wet) {
            // Under water it goes where its friend looks.
            up = Math.max(up, 0.0) - (rider.zza > 0.0F ? Mth.sin(rider.getXRot() * Mth.DEG_TO_RAD) * RISE : 0.0);
        } else if (Double.isNaN(over)) {
            // Over nothing at all it keeps its height.
            up = 0.0;
        } else if (under.lava() && over < SHUNS) {
            up = 0.1;
        } else if (over > ceiling) {
            up = Math.min(up, -Math.min(SINK, (over - ceiling) * 0.2));
        } else if (up > 0.0) {
            up *= Math.min(1.0, (ceiling - over) * 0.5);
        } else if (!sinks && over < HOVER) {
            up = 0.1;
        }
        if (horizontalCollision && rider.zza > 0.0F && (wet || over < ceiling)) {
            up = Math.max(up, RISE);
        }
        double speed = getSpeed() * PACE / 20.0;
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot()), aside = Vec3.directionFromRotation(0.0F, getYRot() - 90.0F);
        Vec3 way = ahead.scale(rider.zza > 0.0F ? speed : rider.zza * BACKWARD * speed).add(aside.scale(rider.xxa * BACKWARD * speed)).add(0.0, up, 0.0);
        // Its riders stop at a ceiling as it does.
        AABB heads = new AABB(getX() - SHOULDERS, getY() + BACK, getZ() - SHOULDERS, getX() + SHOULDERS, getY() + BACK + HEADS, getZ() + SHOULDERS);
        setDeltaMovement(collideBoundingBox(this, getDeltaMovement().lerp(way, EAGER), heads, level(), List.of()));
        move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    @Override
    protected void steer(Player rider, boolean jumps) {
        // All of it is in how it travels.
    }

    @Override
    protected float ground() {
        return isInWater() ? UNDER_WATER : 1.0F;
    }

    /** It is no beast for a charge. */
    @Override
    protected boolean rams() {
        return false;
    }

    @Override
    protected double hop() {
        return 0.75;
    }

    @Override
    protected MutableComponent steering() {
        return Rides.words("fly", Component.keybind("key.jump"), Component.keybind("key.sneak"));
    }

    /** Its friend strikes or is struck: for a while it keeps low. */
    public void frighten() {
        if (fright == 0 && getControllingPassenger() instanceof ServerPlayer friend) {
            Rides.say(friend, Rides.words("low", getName()));
        }
        fright = FRIGHT_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            fright = Math.max(0, fright - 1);
            flag(FLIES_LOW, fright > 0);
            // One that is steered is held up by its wings, and a server throws out nobody for that.
            setNoGravity(getControllingPassenger() != null);
            if (tickCount % FLAP_TICKS == 0 && !onGround() && isVehicle()) {
                playSound(ModSounds.RAY_FLAPS.get(), 0.35F, 0.8F);
            }
        }
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide) {
            setNoGravity(getControllingPassenger() != null);
        }
    }

    /** However one comes off it in the air, as it goes home or its friend is taken elsewhere: that one sails down. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && !isWild() && passenger instanceof LivingEntity rider && rider.isAlive() && isHigh()) {
            rider.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_FALL_TICKS, 0, false, false, true));
        }
    }

    /** With its wings. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.0, 1.0, 2.0);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        // It has no feet.
    }
}
