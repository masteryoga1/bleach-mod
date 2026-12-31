package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.AspectEvents;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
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
 * A wolf of Starrk's pack ({@link PackGoal}), or of a {@link PackMaster} like him: light of his power and no creature, so what looks for creatures passes it by.
 * It runs to a place of its own in a ring round its soul and from there at that soul, so the pack comes from every side; it
 * crouches near it, springs at where it then stood and bursts there, hit or miss. It finds no path: stone in its way, or the
 * edge of his ground, it feels its way along ({@link #runs}). A blow or a shot sends it home; so do 6 seconds along stone,
 * its soul no more one he fights, or the end of his call; those sent from one hand have 10 seconds, cut short as he is bound
 * or held ({@link Starrk#hasPack}). Its tick and its steps are its own: no water, wind, flame or portal takes it.
 */
public final class PackWolf extends Entity {
    /** What it does. One sent at nobody, the smoke's, stands still as long as he is there. */
    public static final byte RUNS = 0, CROUCHES = 1, SPRINGS = 2, STANDS = 3;
    public static final ResourceKey<DamageType> BURST =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("wolf_burst"));
    /** In ticks: how long it crouches, and its spring lasts. */
    static final int CROUCH = 12, LEAP = 8;
    /** In blocks: its pace in a tick, 6 in a second; from how near it springs; how far it falls in a tick; how far its burst
     * reaches: one who has stepped 2 aside is clear of it; and how far off its soul the ring is. */
    private static final double PACE = 0.3, NEAR = 4.5, FALL = 0.5, BURSTS = 1.6, RING = 6.0;
    /** In ticks with stone at its flank, all told: till it tries the other way round, and till it goes home. */
    private static final int TURNS = 60, GIVES_UP = 120;
    /** Whose it is, and whom it hunts, by their ids. */
    private static final EntityDataAccessor<Integer> DATA_HIS =
            SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.INT),
            DATA_SOUL = SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_STATE =
            SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.BYTE);

    /** On the server: where it is to land; on which side of its soul its place is, as a yaw; whether it is done with that. */
    private Vec3 mark = Vec3.ZERO;
    private float side;
    private boolean placed;
    /** Along stone: the yaw it goes by, a square one; on which flank the stone is, 1 or -1, or 0 for none; and how long. */
    private float along;
    private int flank, felt, ticks;
    /** On a client: the yaw it is drawn by, and was a tick ago. */
    private float turned, turnedO;

    public PackWolf(EntityType<? extends PackWolf> type, Level level) {
        super(type, level);
    }

    /** Sends one out this far from him, if it can go there, at the soul of this id, or -1. Public for the smoke. */
    public static PackWolf send(PackMaster his, int soul, Vec3 beside) {
        LivingEntity body = his.body();
        PackWolf wolf = new PackWolf(ModEntities.PACK_WOLF.get(), body.level());
        wolf.entityData.set(DATA_HIS, body.getId());
        wolf.entityData.set(DATA_SOUL, soul);
        wolf.entityData.set(DATA_STATE, soul < 0 ? STANDS : RUNS);
        wolf.setPos(body.position());
        wolf.goes(his, beside);
        body.level().addFreshEntity(wolf);
        return wolf;
    }

    /** Has its place on this side of its soul, a yaw. */
    public PackWolf from(float side) {
        this.side = side;
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_HIS, -1).define(DATA_SOUL, -1).define(DATA_STATE, RUNS);
    }

    public byte state() {
        return entityData.get(DATA_STATE);
    }

    public int soul() {
        return entityData.get(DATA_SOUL);
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel server)) {
            glides();
            return;
        }
        PackMaster his = his(server);
        if (his == null || state() != STANDS && !goesOn(server, his)) {
            goesHome(server);
        } else if (state() == CROUCHES && ticks++ == CROUCH) {
            entityData.set(DATA_STATE, SPRINGS);
            ticks = 0;
        } else if (state() == SPRINGS) {
            springs(server, his);
        }
    }

    /** Whose it is, he being there yet. */
    @Nullable
    private PackMaster his(ServerLevel server) {
        Entity his = server.getEntity(entityData.get(DATA_HIS));
        return his instanceof PackMaster master ? master : his instanceof Player bearer ? AspectEvents.pack(bearer) : null;
    }

    /** Whether it does not go home yet: its soul gone, it may be sent at another. */
    private boolean goesOn(ServerLevel server, PackMaster his) {
        if (!his.hasPack()) {
            return false;
        }
        if (server.getEntity(soul()) instanceof LivingEntity soul && his.canAttack(soul)) {
            return state() != RUNS || his.mayLand(server, position()) && hunts(his, soul);
        }
        LivingEntity next = his.another(this);
        if (next == null) {
            return false;
        }
        entityData.set(DATA_SOUL, next.getId());
        entityData.set(DATA_STATE, RUNS);
        placed = false;
        ticks = 0;
        return true;
    }

    /**
     * On a client: half of what is left to where it was last sent, so that a tick with no word of it, or two, does not show;
     * its turn, which at a corner is a square one at once; and how far it has run, which its legs go by.
     */
    private void glides() {
        Vec3 from = position();
        setPos(from.lerp(getPositionCodec().getBase(), 0.5));
        walkDistO = walkDist;
        walkDist += (float) position().subtract(from).horizontalDistance();
        turnedO = tickCount < 2 ? getYRot() : turned;
        turned = Mth.approachDegrees(turnedO, getYRot(), 30.0F);
    }

    /** The yaw it is drawn by, on a client. */
    public float turned(float partialTick) {
        return Mth.lerp(partialTick, turnedO, turned);
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Runs on; or, its soul near and the way there open for all its breadth, crouches with a growl, or, its place behind it,
     * waits its turn: whether it does not give up. */
    private boolean hunts(PackMaster his, LivingEntity soul) {
        Vec3 to = soul.position().subtract(position()), half = Vec3.directionFromRotation(0.0F, yaw(to) + 90.0F).scale(0.29);
        boolean near = to.length() <= NEAR && Stream.of(Vec3.ZERO, half, half.reverse())
                .allMatch(by -> clear(soul.getEyePosition().add(by), getEyePosition().add(by)));
        if (near && his.crouchAt(soul)) {
            entityData.set(DATA_STATE, CROUCHES);
            mark = soul.position();
            SpiritSenses.play(this, SoundEvents.WOLF_GROWL, getSoundSource(), 1.0F, 0.8F, false);
        }
        if (near && (placed || state() == CROUCHES)) {
            setYRot(yaw(to));
            goes(his, Vec3.ZERO);
            return true;
        }
        return runs(his, (placed ? to : round(his, soul)).multiply(1.0, 0.0, 1.0));
    }

    /**
     * Its way to its place, round the ring and never through it. A place is on his ground, in its soul's sight and over a
     * floor near that soul's height: where its own is not, it takes the next that is, by turns to either side; and where
     * none is, as round one shut in, it goes straight at its soul.
     */
    private Vec3 round(PackMaster his, LivingEntity soul) {
        for (int turn = 0; turn < 12; turn++) {
            float want = side + (turn % 2 == 0 ? 15.0F : -15.0F) * turn;
            Vec3 place = soul.position().add(Vec3.directionFromRotation(0.0F, want).scale(RING));
            Vec3 over = place.add(0.0, 1.5, 0.0);
            if (his.mayLand((ServerLevel) level(), place) && clear(soul.getEyePosition(), over)
                    && !clear(over, place.add(0.0, -1.6, 0.0))) {
                placed = place.subtract(position()).horizontalDistance() < 1.0;
                return soul.position().add(Vec3.directionFromRotation(0.0F, Mth.approachDegrees(
                        yaw(position().subtract(soul.position())), want, 40.0F)).scale(RING)).subtract(position());
            }
        }
        placed = true;
        return soul.position().subtract(position());
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return SpiritClip.clip(level(), new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .block().getType() == HitResult.Type.MISS;
    }

    /**
     * A step this way, or, stone in it, along that stone, which it keeps on one flank round every corner; it leaves it only
     * where its way is free again and does not turn it back, or it would run in and out of one corner for ever. It turns
     * about only with stone at its flank, for with none it would circle in the open: whether it has not felt long enough.
     */
    private boolean runs(PackMaster his, Vec3 way) {
        float yaw = yaw(way);
        if ((flank == 0 || Mth.degreesDifferenceAbs(yaw, along) < 90.0F)
                && goes(his, way.length() <= PACE ? way : way.normalize().scale(PACE))) {
            flank = 0;
            return true;
        }
        if (flank == 0) {
            along = Mth.floor(yaw / 90.0F) * 90.0F;
            flank = heads(his, along) ? -1 : 1;
            if (flank < 0) {
                return true;
            }
            along += 90.0F;
        }
        for (int turn = -1; turn < 3; turn++) {
            if (heads(his, along + 90.0F * flank * turn)) {
                along += 90.0F * flank * turn;
                break;
            }
            if (turn < 0 && ++felt % TURNS == 0) {
                flank = -flank;
                along += 180.0F;
            }
        }
        return felt < GIVES_UP;
    }

    private boolean heads(PackMaster his, float yaw) {
        return goes(his, Vec3.directionFromRotation(0.0F, yaw).scale(PACE));
    }

    /** Takes this level step over the floor, up a block or down, and faces that way; or none of it, if stone or the edge of
     * his ground is in it: whether it did. */
    private boolean goes(PackMaster his, Vec3 step) {
        AABB box = getBoundingBox();
        Vec3 up = collideBoundingBox(this, new Vec3(0.0, 1.0, 0.0), box, level(), List.of());
        Vec3 on = up.add(collideBoundingBox(this, step, box.move(up), level(), List.of()));
        Vec3 at = position().add(on).add(collideBoundingBox(this, new Vec3(0.0, -up.y - FALL, 0.0), box.move(on), level(),
                List.of()));
        if (on.subtract(up).distanceToSqr(step) > 1.0E-6 || !his.mayLand((ServerLevel) level(), at)) {
            return false;
        }
        setPos(at);
        setYRot(step.equals(Vec3.ZERO) ? getYRot() : yaw(step));
        return true;
    }

    /** A tick of its spring, up and over: it bursts as it touches stone or one he may strike, else where its soul stood. */
    private void springs(ServerLevel server, PackMaster his) {
        Vec3 way = mark.subtract(position()).scale(1.0 / (LEAP - ticks)).add(0.0, 0.05 * (LEAP - ++ticks), 0.0);
        Vec3 on = collideBoundingBox(this, way, getBoundingBox(), level(), List.of());
        setPos(position().add(on));
        if (ticks == LEAP || on.distanceToSqr(way) > 1.0E-6 || !SpiritProjectiles.creaturesIn(server, getBoundingBox(),
                body -> CeroBeam.mayStrike(his.body(), body)).isEmpty()) {
            Vec3 at = getBoundingBox().getCenter();
            CeroBeam.blastAt(server, his.body(), this, at, (float) BURSTS, his.wolfHarm(), new CeroBeam.Kind(BURST, true, 1));
            his.motes(server, at, 40, 0.5);
            SpiritSenses.play(this, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 0.6F, 1.5F, false);
            discard();
        }
    }

    /** To motes where it is, he being there yet. */
    private void goesHome(ServerLevel server) {
        PackMaster his = his(server);
        if (his != null) {
            his.motes(server, getBoundingBox().getCenter(), 30, 0.3);
        }
        SpiritSenses.play(this, SoundEvents.WOLF_WHINE, getSoundSource(), 0.7F, 1.2F, false);
        discard();
    }

    /** Any that takes something, a blast's too, sends it home, but for its master's own and a friend's. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean goes = !level().isClientSide && !isRemoved() && amount > 0.0F && source.getEntity() != null
                && source.getEntity().getId() != entityData.get(DATA_HIS)
                && !Friends.spares(level().getEntity(entityData.get(DATA_HIS)), source.getEntity())
                && SpiritSenses.bodiesTouch(this, source.getEntity());
        if (goes) {
            goesHome((ServerLevel) level());
        }
        return goes;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        setYRot(yaw);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
