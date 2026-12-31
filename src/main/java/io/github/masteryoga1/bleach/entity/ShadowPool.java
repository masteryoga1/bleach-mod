package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SchattenTravel;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A pool of shadow on the ground, the way the Wandenreich comes and goes: a soul that sees spirits and sneaks in it a
 * moment sinks into the Schatten Bereich, or out of it from one opened there, or on to Wahrwelt from one before its throne ({@link SchattenTravel#sink}). It lies open
 * for a time, by the world's own clock, and is never saved.
 */
public class ShadowPool extends Entity {
    /** How far it reaches, and the ticks it takes to spread and to close. */
    public static final float RADIUS = 1.7F;
    public static final int SPREAD_TICKS = 12;
    /** How long a soul sneaks in it before it sinks, and how long after a refusal it may be refused again. */
    public static final int SINK_TICKS = 12, REFUSED_TICKS = 30;
    /** How near an open one another is not opened. */
    private static final double CROWDED = 8.0;

    private static final EntityDataAccessor<Long> DATA_BORN_AT =
            SynchedEntityData.defineId(ShadowPool.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DATA_STAY =
            SynchedEntityData.defineId(ShadowPool.class, EntityDataSerializers.INT);

    /** The ticks each soul has sunk, below 0 after a refusal, and those told how. Server only. */
    private final Map<UUID, Integer> sinking = new HashMap<>();
    private final Set<UUID> told = new HashSet<>();

    /** Whether it leads not out of the Schatten Bereich but on, after the emperor. Server only. */
    private boolean onward;

    public ShadowPool(EntityType<? extends ShadowPool> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Opens one on the ground here for this many ticks; null if the level refuses it. */
    @Nullable
    public static ShadowPool open(ServerLevel level, Vec3 at, int stay) {
        ShadowPool pool = new ShadowPool(ModEntities.SHADOW_POOL.get(), level);
        pool.setPos(at);
        pool.entityData.set(DATA_BORN_AT, level.getGameTime());
        pool.entityData.set(DATA_STAY, stay);
        if (!level.addFreshEntity(pool)) {
            return null;
        }
        pool.playSound(SoundEvents.SCULK_CATALYST_BLOOM, 2.0F, 0.6F);
        SchattenTravel.makeAhead(level, at, false);
        return pool;
    }

    /** Opens one before the emperor's empty throne in Silbern that leads after him; null if the level refuses it. */
    @Nullable
    public static ShadowPool openOnward(ServerLevel level, Vec3 at, int stay) {
        ShadowPool pool = open(level, at, stay);
        if (pool != null) {
            pool.onward = true;
            SchattenTravel.makeAhead(level, at, true);
        }
        return pool;
    }

    /** Whether one lies open near this place now. */
    public static boolean near(ServerLevel level, Vec3 place) {
        return !level.getEntitiesOfClass(ShadowPool.class, new AABB(place, place).inflate(CROWDED)).isEmpty();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BORN_AT, 0L);
        builder.define(DATA_STAY, 0);
    }

    /** Ticks since it opened. Both sides. */
    public long age() {
        return level().getGameTime() - entityData.get(DATA_BORN_AT);
    }

    /** How far it reaches now, from 0 as it spreads, to 0 as it closes. Both sides. */
    public float radius(float partialTick) {
        float age = age() + partialTick;
        return RADIUS * Mth.clamp(Math.min(age, entityData.get(DATA_STAY) - age) / SPREAD_TICKS, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        float radius = radius(0.0F);
        if (age() % 4 == 0 && radius > 0.0F) {
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.1, getZ(), 3, radius * 0.5, 0.05, radius * 0.5, 0.01);
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.1, getZ(), 1, radius * 0.6, 0.02, radius * 0.6, 0.005);
        }
        for (ServerPlayer soul : List.copyOf(server.players())) {
            step(server, soul, radius);
        }
        if (age() >= entityData.get(DATA_STAY)) {
            discard();
        }
    }

    private void step(ServerLevel server, ServerPlayer soul, float radius) {
        UUID id = soul.getUUID();
        int sunk = sinking.getOrDefault(id, 0);
        if (!soul.isAlive() || soul.isSpectator() || !holds(soul.position(), radius)) {
            sinking.remove(id);
        } else if (sunk < 0) {
            sinking.put(id, sunk + 1);
        } else if (!soul.isShiftKeyDown()) {
            sinking.remove(id);
            if (SoulLogic.seesSpirits(soul) && told.add(id)) {
                SchattenTravel.tell(soul, "sneak");
            }
        } else if (sunk + 1 < SINK_TICKS) {
            if (sunk == 0) {
                // Again: it may have lain open for longer than the land is kept.
                SchattenTravel.makeAhead(server, position(), onward);
            }
            sinking.put(id, sunk + 1);
            server.sendParticles(ParticleTypes.SQUID_INK, soul.getX(), getY() + 0.1, soul.getZ(), 2, 0.3, 0.05, 0.3, 0.01);
        } else {
            sinking.put(id, -REFUSED_TICKS);
            if (SchattenTravel.sink(soul, onward)) {
                server.playSound(null, getX(), getY(), getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2.0F, 0.6F);
            }
        }
    }

    /** Whether someone who stands here stands in it, so wide. */
    private boolean holds(Vec3 feet, float radius) {
        return Math.abs(feet.y - getY()) <= 0.75 && feet.subtract(position()).horizontalDistanceSqr() <= radius * radius;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
