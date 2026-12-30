package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A lump of the ground that one with The Power has torn out and throws. It comes up from the ground to over his head, hangs
 * there a moment, and then flies the way he looks, falling a little, until it meets a block, a wall of Kidō or a creature he
 * may strike; what it does there is its thrower's art's. It is the ground's picture only: the ground itself stays as it was.
 * It goes with its thrower, and is never saved.
 */
public class Boulder extends Entity {
    /** The ticks it takes to come up, and those it flies at most. */
    public static final int RISES = 9;
    private static final int FLIES = 60;
    private static final double SPEED = 1.35, FALLS = 0.035, SEEN_FROM = 96.0;
    private static final EntityDataAccessor<BlockState> DATA_GROUND = SynchedEntityData.defineId(Boulder.class,
            EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(Boulder.class, EntityDataSerializers.FLOAT);

    /** What its thrower's art does where it lands. */
    public interface Landing {
        void at(ServerLevel level, Vec3 at);
    }

    /** Server side: whose it is, where it was torn out, how far to the side of him it hangs, how far aside it flies, and its end. */
    @Nullable
    private Player thrower;
    private Vec3 torn = Vec3.ZERO;
    private float aside;
    private Landing landing = (level, at) -> { };
    /** Client side: where the server last put it, or null before it moved. */
    @Nullable
    private Vec3 sent;

    public Boulder(EntityType<? extends Boulder> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /**
     * Tears one out of the ground here, to be thrown by itself.
     *
     * @param size  how wide it is
     * @param aside how many degrees to the right of where he looks it flies; it hangs on that side of him too
     */
    public static Boulder tear(ServerLevel level, Player thrower, Vec3 torn, BlockState ground, float size, float aside, Landing landing) {
        Boulder boulder = new Boulder(ModEntities.BOULDER.get(), level);
        boulder.thrower = thrower;
        boulder.torn = torn;
        boulder.aside = aside;
        boulder.landing = landing;
        boulder.entityData.set(DATA_GROUND, ground);
        boulder.entityData.set(DATA_SIZE, size);
        boulder.setPos(torn);
        level.addFreshEntity(boulder);
        boulder.crumble(level, torn, 30);
        return boulder;
    }

    /** What it is made of, and how wide it is. */
    public BlockState ground() {
        return entityData.get(DATA_GROUND);
    }

    public float size() {
        return entityData.get(DATA_SIZE);
    }

    /** Where it hangs before it is thrown: over his head, or beside that, but on his side of any roof or wall. Its place is its middle. */
    private Vec3 raised(Player by) {
        Vec3 right = Vec3.directionFromRotation(0.0F, by.getYRot() + 90.0F), eyes = by.getEyePosition();
        Vec3 there = by.position().add(0.0, by.getBbHeight() + 0.4 + size() / 2.0, 0.0).add(right.scale(Math.signum(aside) * size() * 1.1));
        HitResult roof = SpiritClip.clip(level(), new ClipContext(eyes, there, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
        return roof.getType() == HitResult.Type.MISS ? there : roof.getLocation().add(eyes.subtract(there).normalize().scale(0.25));
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            setPos(sent != null ? sent : position());
            return;
        }
        if (thrower == null || !thrower.isAlive() || thrower.level() != level || tickCount > RISES + FLIES) {
            crumble(level, position(), 20);
            discard();
        } else if (tickCount < RISES) {
            double far = tickCount / (double) RISES;
            setPos(torn.lerp(raised(thrower), 1.0 - (1.0 - far) * (1.0 - far)));
        } else {
            if (tickCount == RISES) {
                setPos(raised(thrower));
                setDeltaMovement(Vec3.directionFromRotation(thrower.getXRot(), thrower.getYRot() + aside).scale(SPEED));
            }
            fly(level, thrower);
        }
    }

    /** One tick of its way, or the end of it. */
    private void fly(ServerLevel level, Player by) {
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (!level.isLoaded(BlockPos.containing(to))) {
            discard();
            return;
        }
        HitResult wall = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        DankuWall.Meeting ward = DankuWall.meet(level, from, end, by, DankuWall.Art.GETSUGA);
        boolean stopped = ward != null || wall.getType() != HitResult.Type.MISS;
        if (ward != null) {
            // Short of it, or it would land on the far side.
            end = from;
        }
        double nearest = Double.MAX_VALUE;
        Vec3 met = null;
        double half = size() * 0.45;
        List<LivingEntity> near = SpiritProjectiles.creaturesIn(level, new AABB(from, end).inflate(half), each -> CeroBeam.mayStrike(by, each));
        for (LivingEntity each : near) {
            AABB box = each.getBoundingBox().inflate(half);
            Vec3 at = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (at != null && at.distanceToSqr(from) < nearest && CeroBeam.inTheOpen(level, at, each.getBoundingBox())) {
                nearest = at.distanceToSqr(from);
                met = at;
            }
        }
        if (met != null || stopped) {
            Vec3 way = getDeltaMovement().normalize(), at = met != null ? met : end.subtract(way.scale(Math.min(0.3, end.distanceTo(from))));
            setPos(at);
            crumble(level, at, 90);
            landing.at(level, at);
            discard();
        } else {
            setPos(to);
            setDeltaMovement(getDeltaMovement().subtract(0.0, FALLS, 0.0));
        }
    }

    /** Bits of it fly off about here. */
    private void crumble(ServerLevel level, Vec3 at, int bits) {
        double spread = size() * 0.35;
        SpiritSenses.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, ground()), at.x, at.y, at.z, bits, spread, spread, spread, 0.2);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        sent = new Vec3(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GROUND, Blocks.STONE.defaultBlockState());
        builder.define(DATA_SIZE, 1.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position(), size() * 1.8, size() * 1.8, size() * 1.8);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN_FROM * SEEN_FROM;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }
}
