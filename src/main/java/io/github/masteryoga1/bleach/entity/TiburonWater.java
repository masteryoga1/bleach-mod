package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.Arrays;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Water of Harribel's: a pool, where a drop of La Gota ended. It is no block, and no creature, which is what every art looks
 * for, so none meets it; it stops, wets and slows nothing, and harms nothing till she has boiled it ({@link HirviendoGoal}).
 * It is only seen, by whoever sees a dart. It goes with its time, her life or her fall, or once she is not in its world, and
 * is never saved.
 *
 * <p>Or it is Cascada's ({@link CascadaGoal}): a column that climbs over her, then a wall that goes out from there, gone with
 * her pose. An Arrancar player that has her aspect pours the like. What it strikes and what is drawn both ask {@link #open}, so that who stands on the ground in a gap is safe.
 */
public class TiburonWater extends Entity {
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.INT);
    /** What it does, told to clients with whose it is: it lies, it boils, or it is Cascada's. */
    private static final EntityDataAccessor<Byte> DATA_SHAPE =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.BYTE);
    public static final byte LIES = 0, BOILS = 1, FALLS = 2;
    /** All that Cascada's is drawn from: the way it faces, in degrees, and the game time it falls. */
    private static final EntityDataAccessor<Float> DATA_WAY =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> DATA_FALLS_AT =
            SynchedEntityData.defineId(TiburonWater.class, EntityDataSerializers.LONG);
    /** Cascada's arc, in degrees, and the ticks its wall goes out for; from how far out to how far, in blocks. */
    public static final int ARC = 110, FALL_TICKS = 36;
    private static final double NEAR = 2.5, FAR = 22.0;
    /**
     * How far from its middle a soul's feet still stand in it, in blocks: across the ground, as wide as it is drawn; and up
     * or down, more than a plain jump rises and less than another's head.
     */
    private static final double WITHIN = 1.5;

    /** The ids of those further out than its front a tick ago, and of those it has struck. Server side. */
    private IntOpenHashSet ahead = new IntOpenHashSet();
    private final IntOpenHashSet struck = new IntOpenHashSet();
    /** How far it comes on each line a degree apart, from the left edge of its arc to the right. Client side. */
    public final double[] shore = new double[ARC + 1];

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
        pour(her, under.block().getLocation().add(0.0, 0.1, 0.0), LIES, 0.0F, 0);
    }

    /** Adds water of hers here, in this shape: Cascada's to fall this way in so many ticks. Public for the smoke. */
    public static TiburonWater pour(LivingEntity her, Vec3 at, byte shape, float yaw, int ticks) {
        TiburonWater water = new TiburonWater(ModEntities.TIBURON_WATER.get(), her.level());
        water.setPos(at);
        water.entityData.set(DATA_OWNER, her.getId());
        water.entityData.set(DATA_SHAPE, shape);
        water.entityData.set(DATA_WAY, yaw);
        water.entityData.set(DATA_FALLS_AT, her.level().getGameTime() + ticks);
        her.level().addFreshEntity(water);
        return water;
    }

    /** Her pools within 64 blocks of her, the oldest first: not Cascada's water, which never boils. Server side. */
    public static List<TiburonWater> of(Harribel her) {
        return her.level().getEntitiesOfClass(TiburonWater.class, her.getBoundingBox().inflate(64.0),
                water -> water.entityData.get(DATA_OWNER) == her.getId() && !water.falls()).stream()
                .sorted(Comparator.comparingInt(Entity::getId)).toList();
    }

    /** Whether it is Cascada's, climbing or falling; and how many ticks ago it fell, less than 0 while it climbs. */
    public boolean falls() {
        return entityData.get(DATA_SHAPE) == FALLS;
    }

    public float fallen(float partialTick) {
        return level().getGameTime() - entityData.get(DATA_FALLS_AT) + partialTick;
    }

    /** The level way this many degrees to the right of the way it faces. */
    public Vec3 way(float right) {
        return Vec3.directionFromRotation(0.0F, entityData.get(DATA_WAY) + right);
    }

    /** How far out its front stands so many ticks after it fell; and how high the wall is this far out. */
    public static double front(double ticks) {
        return Math.min(FAR, NEAR + 0.55 * ticks);
    }

    public static double height(double out) {
        return 4.0 - 2.0 * (out - NEAR) / (FAR - NEAR);
    }

    /**
     * How far it comes on the line to this spot from where her chest was as she began, before stone or a Dankū stops it as
     * they do a Hadō's gust ({@link CeroBeam#inCone}), or {@link Double#MAX_VALUE}. Both sides.
     */
    double open(Vec3 to) {
        Vec3 chest = position().add(0.0, 1.1, 0.0);
        HitResult stone = SpiritClip.clip(level(), new ClipContext(chest, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).block();
        return Math.min(stone.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : stone.getLocation().distanceTo(chest),
                DankuWall.along(level(), chest, to).holdsAt(null, DankuWall.Art.HADO));
    }

    /**
     * Whom she may strike that its front, so many ticks on, has just passed, and strikes for the first time: by the middle of
     * its body, further out a tick ago, or within it as it falls; in the arc, not over the wall there, its line open now. One
     * that stone hid is spared, unless it runs out ahead of the front again. Server side.
     */
    public List<LivingEntity> passes(LivingEntity her, int ticks) {
        IntOpenHashSet before = ahead;
        ahead = new IntOpenHashSet();
        return SpiritProjectiles.creaturesIn(level(), getBoundingBox().inflate(FAR + 3.0, 8.0, FAR + 3.0), soul -> {
            Vec3 middle = soul.getBoundingBox().getCenter(), off = middle.subtract(position());
            double out = off.horizontalDistance();
            if (out > front(ticks)) {
                ahead.add(soul.getId());
                return false;
            }
            return (ticks == 0 || before.contains(soul.getId()))
                    && off.dot(way(0.0F)) >= out * Mth.cos(ARC / 2 * Mth.DEG_TO_RAD) && soul.getY() < getY() + height(out)
                    && soul.getY(1.0) > getY() && CeroBeam.mayStrike(her, soul) && open(middle) == Double.MAX_VALUE
                    && struck.add(soul.getId());
        });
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
        builder.define(DATA_WAY, 0.0F);
        builder.define(DATA_FALLS_AT, 0L);
    }

    /**
     * Only whether it is time it went, or lay still again, and its steam: no fire, water or portal takes it. The steam is
     * puffs that rise, as a cloud's sink to the feet of a player near them.
     */
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel server)) {
            if (falls()) { // As high at its far end as the middle of a body there.
                Arrays.setAll(shore, i -> open(position().add(way(i - ARC / 2).scale(FAR)).add(0.0, 0.9, 0.0)));
            }
            return;
        }
        Entity owner = server.getEntity(entityData.get(DATA_OWNER));
        if (owner instanceof Player bearer) { // The wave of one that has her aspect, its art's to end before its time.
            if (!bearer.isAlive() || fallen(0.0F) >= FALL_TICKS) {
                discard();
            }
            return;
        }
        if (!(owner instanceof Harribel her) || !her.isAlive() || her.isBeaten()
                || (falls() ? her.act() != Harribel.OVERHEAD && her.act() != Harribel.FALLING
                : tickCount >= BleachConfig.get(BleachConfig.HARRIBEL_WATER_SECONDS) * 20)) {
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
