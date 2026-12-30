package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Fusagari;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The golden flower of Sakashima Yokoshima Happō Fusagari, for show, as {@link ZabimaruLash} is: what its mist does is
 * {@link Fusagari}'s. This stands on the ground where it opened.
 */
public class TreasureFlower extends ZabimaruLash {
    /** The ticks it takes to open, and how far it goes from its middle to every side, and up. */
    public static final int OPENS = 16;
    public static final double WIDE = 3.5, HIGH = 3.0;
    /** How far below its foot one may stand and still be in it. */
    private static final double BELOW = 1.0;
    /** How far below him the ground may be that it stands on, as he may be in the middle of a jump; else it stands at his feet. */
    private static final double FALLS = 2.5;
    private static final EntityDataAccessor<Float> DATA_RADIUS =
            SynchedEntityData.defineId(TreasureFlower.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_SHAKES =
            SynchedEntityData.defineId(TreasureFlower.class, EntityDataSerializers.BOOLEAN);

    public TreasureFlower(EntityType<? extends TreasureFlower> type, Level level) {
        super(type, level);
    }

    /** One about this wielder whose mist goes this far to every side, added to the level. */
    public static TreasureFlower about(ServerLevel level, Player wielder, float radius) {
        TreasureFlower flower = new TreasureFlower(ModEntities.TREASURE_FLOWER.get(), level);
        Vec3 at = wielder.position();
        BlockHitResult ground = SpiritClip.clip(level, new ClipContext(at.add(0.0, 0.1, 0.0), at.subtract(0.0, FALLS, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder)).block();
        flower.leave(wielder, ground.getType() == HitResult.Type.MISS ? at : ground.getLocation());
        flower.entityData.set(DATA_RADIUS, radius);
        level.addFreshEntity(flower);
        return flower;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RADIUS, 1.0F);
        builder.define(DATA_SHAKES, false);
    }

    @Override
    public int lifeTicks() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && !isRemoved() && !(owner() instanceof Player wielder && wielder.isAlive()
                && Fusagari.stands(wielder, this))) {
            discard();
        }
    }

    /** How far its mist goes. */
    public float radius() {
        return entityData.get(DATA_RADIUS);
    }

    /** How far open it is by now, from 0 to 1. */
    public float open(float partialTick) {
        float part = Mth.clamp((age() + partialTick) / OPENS, 0.0F, 1.0F);
        return part * (2.0F - part);
    }

    public void shake(boolean shakes) {
        entityData.set(DATA_SHAKES, shakes);
    }

    public boolean shakes() {
        return entityData.get(DATA_SHAKES);
    }

    /** Whether this creature is in its mist. */
    public boolean covers(Entity body) {
        return distanceToSqr(body) <= radius() * radius();
    }

    /** Whether this body stands in the flower itself. */
    public boolean shelters(Entity body) {
        double x = body.getX() - getX(), y = body.getY() - getY(), z = body.getZ() - getZ();
        return x * x + z * z <= WIDE * WIDE && y >= -BELOW && y <= HIGH;
    }

    /** The box about its mist. */
    public AABB reach() {
        return new AABB(position(), position()).inflate(radius());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), position()).inflate(WIDE + 1.0);
    }
}
