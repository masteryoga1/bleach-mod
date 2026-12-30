package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ShareEvents;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of the invaders of Yukio's game ({@link InvadersMustDie}): it goes from side to side with its row, and at each end a
 * step nearer. Any blow of a player's has it gone; one that comes to touch the soul it is sent at bursts on it. It is never
 * saved, and gone as soon as its game is. Those a player calls with a share of Yukio's power go round that player instead
 * ({@link #guard}), and nothing strikes them.
 */
public final class Invader extends Mob {
    /** Which row it is of, for its colour. */
    private static final EntityDataAccessor<Byte> ROW = SynchedEntityData.defineId(Invader.class, EntityDataSerializers.BYTE);
    /** The ticks from one step to the next, the steps to a side, and how far one goes; to the side, and nearer. */
    private static final int STEP_TICKS = 4, STEPS = 5;
    private static final double STEP = 0.6, NEARER = 1.8;
    private static final int LASTS = 800;
    /** What it does as it bursts, of a blow of Yukio's. */
    private static final double HARM = 0.6;

    /** The row of the first of those that guard a player. */
    private static final int GUARDS = 9;
    /** How far from the player those go, and how far round in a tick, in radians. */
    private static final double ROUND = 1.7, TURNS = 0.09;

    @Nullable
    private XcutionMember yukio;
    @Nullable
    private Player keeper;
    /** Its place among those that guard, as a part of the round. */
    private double place;
    private Vec3 way = Vec3.ZERO, side = Vec3.ZERO;
    private int steps;

    public Invader(EntityType<? extends Invader> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** One of this row sets out from here, this way; null if the level would not have it. */
    @Nullable
    static Invader send(ServerLevel level, XcutionMember yukio, Vec3 at, Vec3 way, Vec3 side, int row) {
        Invader invader = new Invader(ModEntities.INVADER.get(), level);
        invader.yukio = yukio;
        invader.way = way;
        invader.side = side;
        invader.entityData.set(ROW, (byte) row);
        invader.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 0.0F);
        return level.addFreshEntity(invader) ? invader : null;
    }

    /** One of so many that go round this player, for as long as it has them ({@link ShareEvents#guards}). */
    @Nullable
    public static Invader guard(ServerLevel level, Player keeper, int number, int of) {
        Invader invader = new Invader(ModEntities.INVADER.get(), level);
        invader.keeper = keeper;
        invader.place = 2.0 * Math.PI * number / of;
        invader.entityData.set(ROW, (byte) (GUARDS + number));
        invader.goRound(keeper);
        return level.addFreshEntity(invader) ? invader : null;
    }

    private void goRound(Player keeper) {
        double turn = place + TURNS * tickCount;
        moveTo(keeper.getX() + Math.cos(turn) * ROUND, keeper.getY() + 0.5, keeper.getZ() + Math.sin(turn) * ROUND,
                (float) Math.toDegrees(turn) - 90.0F, 0.0F);
    }

    /** Whether it goes round a player, on both sides. */
    boolean guards() {
        return row() >= GUARDS;
    }

    @Override
    public boolean isPickable() {
        return !guards() && super.isPickable();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROW, (byte) 0);
    }

    public int row() {
        return entityData.get(ROW);
    }

    /** It thinks nothing: what it does is all in here. */
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (keeper != null) {
            if (keeper.isRemoved() || !keeper.isAlive() || keeper.level() != level || !ShareEvents.guards(keeper, this)) {
                discard();
            } else {
                goRound(keeper);
            }
            return;
        }
        Player foe = yukio == null || yukio.isRemoved() ? null : yukio.foe();
        if (foe == null || !yukio.fights(foe) || tickCount > LASTS) {
            discard();
            return;
        }
        if (tickCount % STEP_TICKS == 0) {
            // From the middle to one side, over to the other, and so on; at each end a step nearer instead.
            int turn = (steps + STEPS) / (2 * STEPS + 1), at = (steps + STEPS) % (2 * STEPS + 1);
            boolean nearer = at == 2 * STEPS;
            Vec3 to = position().add(nearer ? way.scale(NEARER) : side.scale(turn % 2 == 0 ? STEP : -STEP));
            steps++;
            // A wall beside it stops it, and one before it is the end of it.
            if (yukio.stage() == null || yukio.stage().room().contains(to)) {
                setPos(to);
            } else if (nearer) {
                burst(level);
                return;
            }
        }
        setDeltaMovement(Vec3.ZERO);
        if (getBoundingBox().inflate(0.15).intersects(foe.getBoundingBox())) {
            foe.hurt(BoutArts.source(yukio), (float) (yukio.getAttributeValue(Attributes.ATTACK_DAMAGE) * HARM));
            burst(level);
        }
    }

    /** It is gone, in sparks. */
    public void burst(ServerLevel level) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.5, getZ(), 30, 0.3, 0.3, 0.3, 0.4);
        playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 1.5F, 0.6F + 0.2F * (row() % 3));
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel level && !isRemoved() && !guards() && source.getEntity() instanceof Player) {
            burst(level);
            return true;
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return false;
    }
}
