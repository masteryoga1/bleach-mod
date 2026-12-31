package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ReiokyuTravel;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Tenchūren, the Royal Guard's pillar that carries a soul through the sky: it shuts about its one rider, waits until
 * the ground it goes to is loaded, flies there in a high arc and sets the rider down. The server alone moves it. Nobody
 * climbs out on the way. One that is sent for comes down out of the sky and stands open a while for a soul to step in, and
 * goes back up with it. It is made for one journey and never saved.
 */
public class Tenchuren extends Entity {
    /** The ticks it stands shut before it flies, and stands empty before it is gone. */
    public static final int BOARD_TICKS = 16, EMPTY_TICKS = 12;
    /** How long it waits for ground that will not load, over the whole journey, before the rider is set down there at once. */
    private static final int PATIENCE = 200;
    /** How far it flies in a tick, about, and the least ticks a journey takes. */
    private static final double SPEED = 2.6;
    private static final int LEAST_TICKS = 44;
    /** How high over the ground one comes down from and is gone up to, and how long either takes. */
    public static final double SKY = 60.0;
    public static final int SKY_TICKS = 50;
    /** Whether it stands open for a soul to step in. */
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Tenchuren.class, EntityDataSerializers.BOOLEAN);

    // Server only.
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double lift;
    private int age, flown, flight, waited, emptyFor, stay;
    /** Its rider; and the one soul it came down for, if it is not for whoever comes. */
    @Nullable
    private UUID rider, meant;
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

    /**
     * Has one come down out of the sky to this place, and stand open there for so many ticks, for whoever steps in or for one
     * soul alone; null if it cannot.
     */
    @Nullable
    public static Tenchuren come(ServerLevel level, Vec3 ground, int stay, @Nullable UUID meant) {
        Tenchuren pillar = new Tenchuren(ModEntities.TENCHUREN.get(), level);
        pillar.from = ground.add(0.0, SKY, 0.0);
        pillar.to = ground;
        pillar.flight = SKY_TICKS;
        pillar.stay = stay;
        pillar.meant = meant;
        pillar.setPos(pillar.from);
        return level.isPositionEntityTicking(BlockPos.containing(ground)) && level.addFreshEntity(pillar) ? pillar : null;
    }

    /** Comes down, and waits for a soul that sneaks at its side. */
    private void await(ServerLevel level) {
        if (flown < flight) {
            setPos(at(from, to, 0.0, (double) ++flown / flight));
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() - 0.2, getZ(), 2, 0.4, 0.3, 0.4, 0.01);
            if (flown == flight) {
                entityData.set(OPEN, true);
                playSound(SoundEvents.IRON_DOOR_OPEN, 1.5F, 0.6F);
                level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + 0.2, to.z, 40, 1.2, 0.2, 1.2, 0.12);
            }
            return;
        }
        for (ServerPlayer soul : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(1.0), Entity::isAlive)) {
            if (soul.isShiftKeyDown() && takeUp(soul)) {
                return;
            }
            if (tickCount % 20 == 0) {
                ReiokyuTravel.tell(soul, Component.translatable("message.bleach.reiokyu.step_in"));
            }
        }
        if (--stay <= 0) {
            entityData.set(OPEN, false);
            emptyFor = 1;
        }
    }

    /** This soul steps in, if it may, and is carried up; whether it did. */
    private boolean takeUp(ServerPlayer soul) {
        if (stay <= 0 || flown < flight || !ReiokyuTravel.mayRise(soul)) {
            return false;
        }
        if (meant != null && !meant.equals(soul.getUUID())) {
            ReiokyuTravel.tell(soul, Component.translatable("message.bleach.reiokyu.meant"));
            return false;
        }
        soul.stopRiding();
        if (!soul.startRiding(this, true)) {
            return false;
        }
        // It is ticked as a rider yet this tick, and one that sneaks would climb out.
        soul.setShiftKeyDown(false);
        rider = soul.getUUID();
        entityData.set(OPEN, false);
        Vec3 ground = to;
        from = ground;
        to = ground.add(0.0, SKY, 0.0);
        landed = there -> ReiokyuTravel.risen(there, ground);
        TravelEvents.makeAhead(BleachWorlds.level(soul.server, BleachWorlds.REIOKYU), ReiokyuPlan.LANDING);
        age = flown = stay = 0;
        playSound(SoundEvents.IRON_DOOR_CLOSE, 1.0F, 0.7F);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!entityData.get(OPEN)) {
            return InteractionResult.PASS;
        }
        return player instanceof ServerPlayer soul && !takeUp(soul) ? InteractionResult.FAIL : InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** It can be pointed at only while a soul may step in. */
    @Override
    public boolean isPickable() {
        return entityData.get(OPEN);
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
        if (stay > 0) {
            await(level);
            return;
        }
        if (!(getFirstPassenger() instanceof ServerPlayer soul) || !soul.getUUID().equals(rider)) {
            discard();
            return;
        }
        // Vanilla would let one that sneaks out before it moves with the pillar, and here it cannot climb out.
        soul.setShiftKeyDown(false);
        soul.resetFallDistance();
        if (age == 3) {
            // Over vanilla's line about how to climb out, which nobody can.
            ReiokyuTravel.tell(soul, Component.translatable("message.bleach.reiokyu.shuts"));
        }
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
        builder.define(OPEN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
