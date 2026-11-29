package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * One of Grimmjow's forearm blades shot as a dart, in his Garra de la Pantera. It flies straight at {@link #SPEED}
 * blocks a tick, no gravity bending it, for {@link #LIFE_TICKS} ticks, and strikes the first creature in its path that
 * its owner's Cero would strike ({@link CeroBeam#mayStrike}), once, passing every other, and ends there. It stops at
 * the first solid block, breaking none, comes undone at one that undoes reiryoku ({@link SpiritClip}), and a Dankū
 * weighs it as a Bala. The dart is the blow's direct cause, so a shield takes it as it takes an arrow; its damage type
 * passes the hurt cooldown, so every dart of a volley lands. The server decides all it does; a client slides it along.
 * It goes when its owner does, and is never saved.
 */
public class PanteraDart extends Projectile {
    public static final ResourceKey<DamageType> DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("garra_de_la_pantera"));
    /** Blocks a tick: a Getsuga Tenshō's pace. */
    public static final float SPEED = 1.6F;
    /** How long it flies: 24 blocks at its pace. */
    public static final int LIFE_TICKS = 15;
    /** How far either side of its line it meets a creature's box: half a blade's width and a little. */
    public static final double HALF_WIDTH = 0.15;
    /** Drawn out to the distance it is tracked at: four chunks. */
    private static final double RENDER_DISTANCE = 64.0;

    /** The damage it deals, as it was loosed. A client is never sent it. */
    private float damage;

    public PanteraDart(EntityType<? extends PanteraDart> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /**
     * Looses a dart from {@code from} along {@code direction}, owned by {@code owner}, dealing {@code damage}, turned
     * as vanilla turns a projectile by its motion, and adds it to the level. Returns it, or null if the level refuses
     * it.
     */
    @Nullable
    public static PanteraDart launch(Level level, LivingEntity owner, Vec3 from, Vec3 direction, float damage) {
        PanteraDart dart = new PanteraDart(ModEntities.PANTERA_DART.get(), level);
        dart.setOwner(owner);
        Vec3 motion = direction.normalize().scale(SPEED);
        dart.moveTo(from.x, from.y, from.z, (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG),
                (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
        dart.setDeltaMovement(motion);
        dart.damage = damage;
        return level.addFreshEntity(dart) ? dart : null;
    }

    /** The damage it deals, as it was loosed. Server side; for the tests. */
    public float damage() {
        return damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    /**
     * Server side, each tick: it goes once its owner is gone or in another level, its time is up or its path runs into
     * unloaded ground. Otherwise its path this tick runs to the first block in it, and to a Dankū that holds it short
     * of that; the nearest creature it may strike on that path is struck and the dart ends; else the wall or the block
     * ends it, a block that undoes reiryoku in a fizzle; else it moves on.
     */
    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (level().isClientSide()) {
            setPos(to);
            return;
        }
        if (!(getOwner() instanceof LivingEntity shooter) || shooter.level() != level() || tickCount > LIFE_TICKS
                || !level().isLoaded(BlockPos.containing(to))) {
            discard();
            return;
        }
        SpiritClip.Hit wall = SpiritClip.clip(level(), new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        boolean blocked = wall.block().getType() != HitResult.Type.MISS;
        Vec3 end = blocked ? wall.block().getLocation() : to;
        DankuWall.Along wards = DankuWall.along(level(), from, end);
        double reach = Math.min(wards.holdsAt(shooter, DankuWall.Art.BALA), from.distanceTo(end));
        LivingEntity first = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity target : SpiritProjectiles.creaturesIn(level(), new AABB(from, end).inflate(HALF_WIDTH),
                target -> CeroBeam.mayStrike(shooter, target))) {
            double along = along(target, from, end);
            if (along < reach && along < nearest) {
                first = target;
                nearest = along;
            }
        }
        if (first != null) {
            // The walls it outweighed on the way to this creature shatter; none beyond it does.
            wards.upTo(nearest, shooter, DankuWall.Art.BALA);
            first.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(DAMAGE_TYPE), this, shooter), damage);
            discard();
        } else if (wards.upTo(reach, shooter, DankuWall.Art.BALA) != null || blocked) {
            if (blocked && wall.negated() && reach >= from.distanceTo(end)) {
                SpiritClip.fizzle((ServerLevel) level(), end, shooter.getSoundSource());
            }
            discard();
        } else {
            setPos(to);
        }
    }

    /**
     * How far along the line from {@code from} to {@code to} it first meets this creature's box or one of its parts',
     * each widened by {@link #HALF_WIDTH}: 0 when it starts inside one, {@link Double#MAX_VALUE} when it meets none.
     */
    private static double along(LivingEntity target, Vec3 from, Vec3 to) {
        double nearest = Double.MAX_VALUE;
        PartEntity<?>[] parts = target.isMultipartEntity() ? target.getParts() : null;
        for (int i = -1; i < (parts == null ? 0 : parts.length); i++) {
            AABB box = (i < 0 ? target.getBoundingBox() : parts[i].getBoundingBox()).inflate(HALF_WIDTH);
            if (box.contains(from)) {
                return 0.0;
            }
            nearest = Math.min(nearest, box.clip(from, to).map(met -> met.distanceTo(from)).orElse(Double.MAX_VALUE));
        }
        return nearest;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    /** Neither water nor a blast turns it. */
    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }
}
