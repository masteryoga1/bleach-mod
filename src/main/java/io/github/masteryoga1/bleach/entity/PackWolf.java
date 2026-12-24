package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A wolf of Starrk's pack ({@link PackGoal}): light of his power and no creature, so what looks for creatures passes it by.
 * It runs straight at its soul, crouches near it, springs at where that soul then stood and bursts there, hit or miss. A blow
 * or a shot sends it home; so does stone in its way, the edge of his ground, its soul no more one he fights, or his call's
 * end. Its tick and its steps are its own: no water, wind, flame or portal takes it.
 */
public final class PackWolf extends Entity {
    /** What it does. One sent at nobody, the smoke's, stands still as long as he is there. */
    public static final byte RUNS = 0, CROUCHES = 1, SPRINGS = 2, STANDS = 3;
    public static final ResourceKey<DamageType> BURST =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("wolf_burst"));
    /** In ticks: how long it crouches, and its spring lasts. */
    static final int CROUCH = 12, LEAP = 8;
    /** In blocks: its pace in a tick, 6 in a second; from how near it springs; how far it falls in a tick; and how far its
     * burst reaches: one who has stepped 2 aside is clear of it. */
    private static final double PACE = 0.3, NEAR = 4.5, FALL = 0.5, BURSTS = 1.6;
    /** Whose it is, and whom it hunts, by their ids. */
    private static final EntityDataAccessor<Integer> DATA_HIS =
            SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.INT),
            DATA_SOUL = SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_STATE =
            SynchedEntityData.defineId(PackWolf.class, EntityDataSerializers.BYTE);

    /** On the server: how far aside of its soul it runs, that no two run in one another; and where it is to land. */
    private Vec3 beside = Vec3.ZERO, mark = Vec3.ZERO;
    private int ticks;

    public PackWolf(EntityType<? extends PackWolf> type, Level level) {
        super(type, level);
    }

    /** Sends one out this far from him, or as far as it can go, at the soul of this id, or -1. Public for the smoke. */
    public static PackWolf send(Starrk his, int soul, Vec3 beside) {
        PackWolf wolf = new PackWolf(ModEntities.PACK_WOLF.get(), his.level());
        wolf.entityData.set(DATA_HIS, his.getId());
        wolf.entityData.set(DATA_SOUL, soul);
        wolf.entityData.set(DATA_STATE, soul < 0 ? STANDS : RUNS);
        wolf.beside = beside;
        wolf.setPos(his.position());
        wolf.goes(his, beside);
        his.level().addFreshEntity(wolf);
        return wolf;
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

    /** On a client it only goes where it was last sent, a tick at a time, and so is drawn gliding. */
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel server)) {
            setPos(getPositionCodec().getBase());
        } else if (!(server.getEntity(entityData.get(DATA_HIS)) instanceof Starrk his) || state() != STANDS
                && !(his.calling() && server.getEntity(soul()) instanceof LivingEntity soul && his.canAttack(soul)
                && (state() != RUNS || hunts(his, soul)))) {
            goesHome(server);
        } else if (state() == CROUCHES && ticks++ == CROUCH) {
            entityData.set(DATA_STATE, SPRINGS);
            ticks = 0;
        } else if (state() == SPRINGS) {
            springs(server, his);
        }
    }

    /** Runs on, or, its soul near and in the open, waits its turn and crouches with a growl: whether nothing stopped it. */
    private boolean hunts(Starrk his, LivingEntity soul) {
        Vec3 to = soul.position().subtract(position()), way = to.add(beside).multiply(1.0, 0.0, 1.0);
        setYRot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F);
        boolean near = to.length() <= NEAR && soul.hasLineOfSight(this);
        if (near && his.crouchAt(soul)) {
            entityData.set(DATA_STATE, CROUCHES);
            mark = soul.position();
            SpiritSenses.play(this, SoundEvents.WOLF_GROWL, getSoundSource(), 1.0F, 0.8F, false);
        }
        return goes(his, near ? Vec3.ZERO : way.length() <= PACE ? way : way.normalize().scale(PACE));
    }

    /** Takes this level step over the floor, up a block or down: whether no stone or edge of his ground was in its way. */
    private boolean goes(Starrk his, Vec3 step) {
        AABB box = getBoundingBox();
        Vec3 up = collideBoundingBox(this, new Vec3(0.0, 1.0, 0.0), box, level(), List.of());
        Vec3 on = up.add(collideBoundingBox(this, step, box.move(up), level(), List.of()));
        Vec3 at = position().add(on).add(collideBoundingBox(this, new Vec3(0.0, -up.y - FALL, 0.0), box.move(on), level(),
                List.of()));
        boolean held = his.mayLand((ServerLevel) level(), at);
        setPos(held ? at : position());
        return held && on.subtract(up).distanceToSqr(step) < 1.0E-6;
    }

    /** A tick of its spring, up and over: it bursts as it touches stone or one he may strike, else where its soul stood. */
    private void springs(ServerLevel server, Starrk his) {
        Vec3 way = mark.subtract(position()).scale(1.0 / (LEAP - ticks)).add(0.0, 0.05 * (LEAP - ++ticks), 0.0);
        Vec3 on = collideBoundingBox(this, way, getBoundingBox(), level(), List.of());
        setPos(position().add(on));
        if (ticks == LEAP || on.distanceToSqr(way) > 1.0E-6 || !SpiritProjectiles.creaturesIn(server, getBoundingBox(),
                body -> CeroBeam.mayStrike(his, body)).isEmpty()) {
            Vec3 at = getBoundingBox().getCenter();
            CeroBeam.blastAt(server, his, this, at, (float) BURSTS, (float) (BleachConfig.get(BleachConfig.STARRK_WOLF_DAMAGE)
                    * BleachConfig.get(BleachConfig.ARRANCAR_NPC_DAMAGE_MULTIPLIER)), new CeroBeam.Kind(BURST, true, 1));
            his.motes(server, at, 40, 0.5);
            SpiritSenses.play(this, SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 0.6F, 1.5F, false);
            discard();
        }
    }

    /** To motes where it is, he being there yet. */
    private void goesHome(ServerLevel server) {
        if (server.getEntity(entityData.get(DATA_HIS)) instanceof Starrk his) {
            his.motes(server, getBoundingBox().getCenter(), 30, 0.3);
        }
        SpiritSenses.play(this, SoundEvents.WOLF_WHINE, getSoundSource(), 0.7F, 1.2F, false);
        discard();
    }

    /** Any that takes something, a blast's too, sends it home. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean goes = !level().isClientSide && !isRemoved() && amount > 0.0F && source.getEntity() != null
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
