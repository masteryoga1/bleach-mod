package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Enma;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Enma Kōrogi's black dome, for show, as {@link ZabimaruLash} is: what is lost in it is {@link Enma}'s. This stands in the
 * middle of it, on the ground where it was called.
 */
public class KorogiDome extends ZabimaruLash {
    /** The ticks it takes to come up. */
    public static final int RISES = 14;
    private static final EntityDataAccessor<Float> DATA_RADIUS =
            SynchedEntityData.defineId(KorogiDome.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_HUMS =
            SynchedEntityData.defineId(KorogiDome.class, EntityDataSerializers.BOOLEAN);
    private static final double SEEN_FROM = 160.0;

    public KorogiDome(EntityType<? extends KorogiDome> type, Level level) {
        super(type, level);
    }

    /** One this wide to every side of this wielder, added to the level. */
    public static KorogiDome over(ServerLevel level, Player wielder, float radius) {
        KorogiDome dome = new KorogiDome(ModEntities.KOROGI_DOME.get(), level);
        dome.leave(wielder, wielder.position());
        dome.entityData.set(DATA_RADIUS, radius);
        level.addFreshEntity(dome);
        return dome;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RADIUS, 1.0F);
        builder.define(DATA_HUMS, false);
    }

    @Override
    public int lifeTicks() {
        return Integer.MAX_VALUE;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && !isRemoved() && !(owner() instanceof Player wielder && wielder.isAlive()
                && Enma.stands(wielder, this))) {
            discard();
        }
    }

    public float radius() {
        return entityData.get(DATA_RADIUS);
    }

    /** How far out it is by now, on its way up. */
    public float grown(float partialTick) {
        float part = Mth.clamp((age() + partialTick) / RISES, 0.0F, 1.0F);
        return radius() * part * (2.0F - part);
    }

    public void hum(boolean hums) {
        entityData.set(DATA_HUMS, hums);
    }

    public boolean hums() {
        return entityData.get(DATA_HUMS);
    }

    /** Whether this creature stands in it. */
    public boolean covers(Entity body) {
        return covers(body.position());
    }

    public boolean covers(Vec3 place) {
        return position().distanceToSqr(place) <= radius() * radius();
    }

    /** The box about it. */
    public AABB reach() {
        return new AABB(position(), position()).inflate(radius());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return reach().inflate(1.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN_FROM * SEEN_FROM;
    }
}
