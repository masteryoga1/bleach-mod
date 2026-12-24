package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Water of Harribel's: a pool, where a drop of La Gota ended. It is no block, and no creature, which is what every art looks
 * for, so none meets it; it stops, wets and slows nothing, and harms nothing till she has boiled it ({@link HirviendoGoal}).
 * It is only seen, by whoever sees a dart. It goes with its time, her life or her fall, or once she is not in its world, and
 * is never saved.
 */
public class TiburonWater extends Entity {
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.INT);
    /** What it does, told to clients with whose it is: it lies, or it boils. */
    private static final EntityDataAccessor<Byte> DATA_SHAPE =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.BYTE);
    private static final byte LIES = 0, BOILS = 1;
    /**
     * How far from its middle a soul's feet still stand in it, in blocks: across the ground, as wide as it is drawn; and up
     * or down, more than a plain jump rises and less than another's head.
     */
    private static final double WITHIN = 1.5;

    public TiburonWater(EntityType<? extends TiburonWater> type, Level level) {
        super(type, level);
        // Its flat box is no measure of what is drawn.
        noCulling = true;
    }

    /**
     * A drop of hers bursts here, and leaves a pool a hand over the ground, the oldest of 8 making way: none with no ground
     * within 3 blocks, or if its top is not full, as a slab's is not, or it undoes reiryoku. Nothing once she has fallen.
     */
    public static void lie(Harribel her, Vec3 at) {
        if (!(her.level() instanceof ServerLevel server) || !her.isAlive() || her.isBeaten()) {
            return;
        }
        SpiritSenses.particles(server, ParticleTypes.SPLASH, at.x, at.y, at.z, 30, 0.4, 0.2, 0.4, 0.1);
        SpiritClip.Hit under = SpiritClip.clip(server, new ClipContext(at, at.subtract(0.0, 3.0, 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, her));
        BlockPos ground = under.block().getBlockPos();
        // With no ground there it is the open cell the line ends in, whose top is no more full than a slab's.
        if (under.negated() || !server.getBlockState(ground).isFaceSturdy(server, ground, Direction.UP)) {
            return;
        }
        List<TiburonWater> lying = of(her);
        if (lying.size() >= 8) {
            lying.getFirst().discard();
        }
        TiburonWater water = new TiburonWater(ModEntities.TIBURON_WATER.get(), server);
        water.setPos(under.block().getLocation().add(0.0, 0.1, 0.0));
        water.entityData.set(DATA_OWNER, her.getId());
        server.addFreshEntity(water);
    }

    /** Her water within 64 blocks of her, the oldest first. Server side. */
    public static List<TiburonWater> of(Harribel her) {
        return her.level().getEntitiesOfClass(TiburonWater.class, her.getBoundingBox().inflate(64.0),
                water -> water.entityData.get(DATA_OWNER) == her.getId()).stream()
                .sorted(Comparator.comparingInt(Entity::getId)).toList();
    }

    /** Whether it boils, white and steaming, about to burst. Both sides. */
    public boolean boils() {
        return entityData.get(DATA_SHAPE) == BOILS;
    }

    /** Has it boil, for as long as she points her blade down. */
    void boil() {
        entityData.set(DATA_SHAPE, BOILS);
    }

    /** Whether this soul stands in it, by the middle of its feet, whatever holds them up: ground, air, a bed or a mount. */
    boolean holds(LivingEntity soul) {
        Vec3 off = soul.position().subtract(position());
        return off.horizontalDistance() < WITHIN && Math.abs(off.y) < WITHIN;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_SHAPE, LIES);
    }

    /**
     * Only whether it is time it went, or lay still again, and its steam: no fire, water or portal takes it. The steam is
     * puffs that rise, as a cloud's sink to the feet of a player near them.
     */
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (!(server.getEntity(entityData.get(DATA_OWNER)) instanceof Harribel her) || !her.isAlive() || her.isBeaten()
                || tickCount >= BleachConfig.get(BleachConfig.HARRIBEL_WATER_SECONDS) * 20) {
            discard();
        } else if (boils() && her.act() != Harribel.POINT_DOWN) {
            entityData.set(DATA_SHAPE, LIES);
        } else if (boils() && tickCount % 2 == 0) {
            SpiritSenses.particles(server, ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 3, 0.6, 0.4, 0.6, 0.0);
        }
    }

    /** A plate or a tripwire it lies over is not pressed. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
