package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Tenchūren, the Royal Guard's pillar that carries a soul through the sky: it shuts about its one rider, waits until
 * the ground it goes to is loaded, flies there in a high arc and sets the rider down. The server alone moves it. Nobody
 * climbs out on the way. It is made for one journey and never saved.
 */
public class Tenchuren extends Entity {
    /** The ticks it stands shut before it flies, and stands empty before it is gone. */
    public static final int BOARD_TICKS = 16, EMPTY_TICKS = 12;
    /** How long it waits for ground that will not load, over the whole journey, before the rider is set down there at once. */
    private static final int PATIENCE = 200;
    /** How far it flies in a tick, about, and the least ticks a journey takes. */
    private static final double SPEED = 2.6;
    private static final int LEAST_TICKS = 44;

    // Server only.
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double lift;
    private int age, flown, flight, waited, emptyFor;
    @Nullable
    private UUID rider;
    @Nullable
    private Consumer<ServerPlayer> landed;

    // Client only: where the server last said it is, come up to over a few ticks.
    private Vec3 seenAt = Vec3.ZERO;
    private int steps;

    public Tenchuren(EntityType<? extends Tenchuren> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * Shuts one about this soul where it stands and flies it to another place of its world, so many blocks over the line
     * between; what is to be done with it once it is set down there. Null, and nothing done, if the soul cannot be carried.
     */
    @Nullable
    public static Tenchuren launch(ServerPlayer soul, Vec3 from, Vec3 to, double lift, Consumer<ServerPlayer> landed) {
        ServerLevel level = soul.serverLevel();
        // One that is never ticked would hold its rider for ever.
        if (!level.isPositionEntityTicking(BlockPos.containing(from))) {
            return null;
        }
        Tenchuren pillar = new Tenchuren(ModEntities.TENCHUREN.get(), level);
        pillar.setPos(from);
        pillar.from = from;
        pillar.to = to;
        pillar.lift = lift;
        pillar.flight = Math.max(LEAST_TICKS, Mth.ceil(from.distanceTo(to) / SPEED));
        pillar.landed = landed;
        if (!level.addFreshEntity(pillar)) {
            return null;
        }
        soul.stopRiding();
        if (!soul.startRiding(pillar, true)) {
            pillar.discard();
            return null;
        }
        pillar.rider = soul.getUUID();
        pillar.hold(level);
        pillar.playSound(SoundEvents.IRON_DOOR_CLOSE, 1.0F, 0.7F);
        return pillar;
    }

    /** The place one is at so far on its way, from 0 to 1: up, over and down, slow at both ends. */
    public static Vec3 at(Vec3 from, Vec3 to, double lift, double way) {
        double over = way * way * (3.0 - 2.0 * way);
        return from.lerp(to, over).add(0.0, lift * Math.sin(Math.PI * way), 0.0);
    }

    /** Has the ground it goes to loaded for a while. */
    private void hold(ServerLevel level) {
        BlockPos goal = BlockPos.containing(to);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(goal), 3, goal);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            serverTick(level);
        } else if (steps > 0) {
            setPos(position().lerp(seenAt, 1.0 / steps--));
        }
    }

    private void serverTick(ServerLevel level) {
        age++;
        if (emptyFor > 0) {
            if (++emptyFor > EMPTY_TICKS) {
                discard();
            }
            return;
        }
        if (!(getFirstPassenger() instanceof ServerPlayer soul) || !soul.getUUID().equals(rider)) {
            discard();
            return;
        }
        // Vanilla would let one that sneaks out before it moves with the pillar, and here it cannot climb out.
        soul.setShiftKeyDown(false);
        soul.resetFallDistance();
        if (age < BOARD_TICKS) {
            return;
        }
        Vec3 next = at(from, to, lift, (flown + 1.0) / flight);
        // It never flies into a chunk that would not tick it, and never leaves before it can come down.
        if (!level.isPositionEntityTicking(BlockPos.containing(next)) || flown == 0 && !level.isPositionEntityTicking(BlockPos.containing(to))) {
            if (++waited > PATIENCE) {
                setDown(level, soul);
            }
            return;
        }
        if (flown == 0) {
            playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5F, 0.6F);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 40, 1.2, 0.2, 1.2, 0.12);
        } else if (flown % 40 == 0) {
            hold(level);
        }
        setPos(next);
        level.sendParticles(ParticleTypes.END_ROD, next.x, next.y - 0.2, next.z, 2, 0.4, 0.3, 0.4, 0.01);
        if (++flown >= flight) {
            setDown(level, soul);
        }
    }

    private void setDown(ServerLevel level, ServerPlayer soul) {
        rider = null;
        emptyFor = 1;
        setPos(to);
        soul.stopRiding();
        soul.resetFallDistance();
        // So that one that still sneaks is not thrown back at once.
        soul.setPortalCooldown(20);
        playSound(SoundEvents.IRON_DOOR_OPEN, 1.0F, 0.7F);
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + 0.2, to.z, 24, 1.0, 0.1, 1.0, 0.06);
        if (landed != null) {
            landed.accept(soul);
        }
    }

    /** This soul leaves the game: one on its way is set back where the pillar took it up, before it is saved in the sky. */
    public static void onLeave(ServerPlayer soul) {
        if (soul.getVehicle() instanceof Tenchuren pillar && soul.getUUID().equals(pillar.rider)) {
            soul.stopRiding();
            soul.setPos(pillar.from);
            pillar.discard();
        }
    }

    // ---- As a vehicle ----

    /** Its rider stands on its floor, not as deep in it as one sits in a boat. */
    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        callback.accept(passenger, getX(), getY() + 0.05, getZ());
    }

    /** Its rider stands. */
    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return emptyFor > 0 ? to : position();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        seenAt = new Vec3(x, y, z);
        this.steps = 3;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
