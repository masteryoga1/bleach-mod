package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The mouth of one with The Glutton, stretched far out of his face: open, it runs the way he looked until it meets whoever
 * he may strike, snaps shut on them, and runs back to him. A great one goes on to its end and bites all it passes. It stops
 * at a block and at a wall of Kidō. What a bite does is its owner's art's. It stands where its jaws are.
 */
public class Maw extends ZabimaruLash {
    /** Blocks it runs in a tick, out and back, and the ticks it stays shut on what it bit. */
    private static final double OUT = 2.2, BACK = 2.8;
    private static final int CHEWS = 4;
    private static final EntityDataAccessor<Boolean> DATA_SHUT = SynchedEntityData.defineId(Maw.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(Maw.class, EntityDataSerializers.FLOAT);

    /** What the owner's art does to one it bites. */
    public interface Bite {
        void of(ServerLevel level, LivingEntity bitten);
    }

    /** Server side: the way it runs, how far it still may, whether it goes on past the first, and whom it bit. */
    private Vec3 way = Vec3.ZERO;
    private double left;
    private boolean all;
    private int chewed;
    private Bite bite = (level, bitten) -> { };
    private final List<LivingEntity> bitten = new ArrayList<>();
    /** Client side: where the server last had it, or null before it moved. */
    @Nullable
    private Vec3 heard;

    public Maw(EntityType<? extends Maw> type, Level level) {
        super(type, level);
    }

    /** One out of this soul's mouth, the way it looks, so far, as wide as this; {@code all} bites whoever it passes, not only the first. */
    public static Maw open(ServerLevel level, Player owner, double reach, float size, boolean all, Bite bite) {
        Maw maw = new Maw(ModEntities.MAW.get(), level);
        maw.way = owner.getLookAngle();
        maw.leave(owner, mouth(owner));
        maw.left = reach;
        maw.all = all;
        maw.bite = bite;
        maw.entityData.set(DATA_SIZE, size);
        level.addFreshEntity(maw);
        return maw;
    }

    /** Where a soul's mouth is. */
    public static Vec3 mouth(Entity owner) {
        return owner.getEyePosition().add(0.0, -0.2, 0.0).add(owner.getLookAngle().scale(0.25));
    }

    public boolean isShut() {
        return entityData.get(DATA_SHUT);
    }

    /** How wide its jaws are, in blocks. */
    public float size() {
        return entityData.get(DATA_SIZE);
    }

    @Override
    public int lifeTicks() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHUT, false);
        builder.define(DATA_SIZE, 1.0F);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        heard = new Vec3(x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (heard != null) {
                setPos(heard);
            }
            return;
        }
        if (!(owner() instanceof Player owner) || owner.level() != level || !owner.isAlive()) {
            discard();
        } else if (left > 0.0) {
            run(level, owner);
        } else if (chewed++ >= CHEWS) {
            Vec3 home = mouth(owner).subtract(position());
            if (home.length() <= BACK) {
                discard();
            } else {
                setPos(position().add(home.normalize().scale(BACK)));
            }
        }
    }

    /** One tick of its way out. */
    private void run(ServerLevel level, Player owner) {
        Vec3 from = position(), to = from.add(way.scale(Math.min(OUT, left)));
        HitResult wall = SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).block();
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation().subtract(way.scale(0.1));
        boolean stopped = !level.isLoaded(BlockPos.containing(to)) || wall.getType() != HitResult.Type.MISS;
        if (DankuWall.meet(level, from, end, owner, DankuWall.Art.GETSUGA) != null) {
            end = from;
            stopped = true;
        }
        for (LivingEntity each : SpiritProjectiles.metBetween(level, from, end, size() * 0.5, each -> CeroBeam.mayStrike(owner, each) && !bitten.contains(each))) {
            bitten.add(each);
            bite.of(level, each);
            if (!all) {
                Vec3 at = each.getBoundingBox().getCenter();
                // It closes on them, no further than they are.
                end = from.add(way.scale(Math.clamp(at.subtract(from).dot(way), 0.0, end.distanceTo(from))));
                stopped = true;
                break;
            }
        }
        setPos(end);
        left = stopped ? 0.0 : left - OUT;
        if (left <= 0.0) {
            entityData.set(DATA_SHUT, true);
        }
    }

    /** The neck is as thick as the jaws. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(size());
    }
}
