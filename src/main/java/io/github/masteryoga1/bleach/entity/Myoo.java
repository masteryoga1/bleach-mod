package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Tengen;
import io.github.masteryoga1.bleach.soul.Tenken;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The giant that Tenken calls, for show, as {@link LongBlade} is: whom it strikes is {@link Tenken}'s, or {@link Tengen}'s. In
 * Shikai there is only an arm of it, over its wielder's own; it stands where he stands and faces as he does. In Bankai it
 * stands whole behind him, and can be struck itself.
 */
public class Myoo extends LongBlade {
    /** The ways it strikes: its sword down before it, its fist straight out, its sword all across, and its hand, to hold. */
    public enum Blow {
        SWORD, FIST, SWEEP, GRIP
    }

    /** What there is of it. */
    public enum Form {
        ARM, WHOLE, BARE
    }

    /** The ticks one blow of its lone arm takes, and after how many it lands: half of them, as of every blow but the grip. */
    public static final int BLOW = 12, LANDS = 6;
    private static final int WHOLE_BLOW = 18, BARE_BLOW = 10, GRIP = 36;
    /** Its blows so far, four times over, and the way of the last: a client sees each begin. */
    private static final EntityDataAccessor<Integer> DATA_BLOWS =
            SynchedEntityData.defineId(Myoo.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FORM =
            SynchedEntityData.defineId(Myoo.class, EntityDataSerializers.INT);
    /** Whole: how much room it takes up, how far behind him it stands, and how fast it turns, in degrees a tick. */
    private static final EntityDimensions STANDS = EntityDimensions.scalable(4.0F, 12.0F);
    private static final double BEHIND = 4.0;
    private static final float TURNS = 14.0F;
    /** How far it follows a look up or down. */
    private static final float NODS = 40.0F;
    /** Client side: its age as the last blow began, and the way the server last had it face. */
    private int blowAt = -GRIP;
    private float heardYRot;

    public Myoo(EntityType<? extends Myoo> type, Level level) {
        super(type, level);
    }

    /** One arm over this wielder's, added to the level. */
    public static Myoo arm(ServerLevel level, Player wielder) {
        Myoo giant = new Myoo(ModEntities.MYOO.get(), level);
        giant.leave(wielder, wielder.position());
        giant.follow(wielder);
        level.addFreshEntity(giant);
        return giant;
    }

    /** All of it, behind this wielder, added to the level. */
    public static Myoo whole(ServerLevel level, Player wielder) {
        Myoo giant = new Myoo(ModEntities.MYOO.get(), level);
        giant.leave(wielder, wielder.position());
        giant.wear(false);
        giant.follow(wielder);
        giant.stand(wielder);
        level.addFreshEntity(giant);
        return giant;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BLOWS, 0);
        builder.define(DATA_FORM, 0);
    }

    @Override
    protected boolean held(Player wielder) {
        return form() == Form.ARM ? Tenken.holds(wielder, this) : Tengen.has(wielder, this);
    }

    /** It is where he is, and turned as he is. */
    public void follow(LivingEntity wielder) {
        setPos(wielder.position());
        setYRot(wielder.getYRot());
        setXRot(Mth.clamp(wielder.getXRot(), -NODS, NODS));
    }

    /** It is behind him, turning as he turns, but not so fast; on the ground he last stood on, unless he is far off it. */
    public void stand(LivingEntity wielder) {
        setYRot(Mth.approachDegrees(getYRot(), wielder.getYRot(), TURNS));
        setXRot(Mth.clamp(wielder.getXRot(), -NODS, NODS));
        Vec3 at = wielder.position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(BEHIND));
        setPos(at.x, wielder.onGround() || Math.abs(at.y - getY()) > 2.0 ? at.y : getY(), at.z);
    }

    /** It is whole, in its armour or bare. */
    public void wear(boolean bare) {
        int form = (bare ? Form.BARE : Form.WHOLE).ordinal();
        if (entityData.get(DATA_FORM) != form) {
            entityData.set(DATA_FORM, form);
            refreshDimensions();
        }
    }

    public Form form() {
        return Form.values()[entityData.get(DATA_FORM)];
    }

    /** It begins a blow. */
    public void strike(Blow way) {
        entityData.set(DATA_BLOWS, (entityData.get(DATA_BLOWS) / 4 + 1) * 4 + way.ordinal());
    }

    /** The way of its last blow. */
    public Blow way() {
        return Blow.values()[entityData.get(DATA_BLOWS) % 4];
    }

    /** The ticks its last blow takes, and after how many it lands. */
    public int blowTicks() {
        return way() == Blow.GRIP ? GRIP : switch (form()) {
            case ARM -> BLOW;
            case WHOLE -> WHOLE_BLOW;
            case BARE -> BARE_BLOW;
        };
    }

    public int lands() {
        return blowTicks() / 2;
    }

    // ---- What strikes it ----

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return form() == Form.ARM ? super.getDimensions(pose) : STANDS;
    }

    /** Whole it is in the way of a blow or a shot, but not of its own wielder's crosshair. */
    @Override
    public boolean isPickable() {
        return form() != Form.ARM && !(level().isClientSide() && owner() instanceof Player wielder && wielder.isLocalPlayer());
    }

    @Override
    public boolean isAttackable() {
        return isPickable();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !level().isClientSide() && form() != Form.ARM && owner() instanceof Player wielder
                && Tengen.shares(wielder, source, amount);
    }

    // ---- What a client sees ----

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BLOWS.equals(key) && entityData.get(DATA_BLOWS) > 0) {
            blowAt = tickCount;
        } else if (DATA_FORM.equals(key)) {
            refreshDimensions();
        }
    }

    /** It faces as it did when the server first told of it, for as long as nothing more is heard. */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        heardYRot = packet.getYRot();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            setYRot(heardYRot);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        super.lerpTo(x, y, z, yRot, xRot, steps);
        heardYRot = yRot;
        setXRot(xRot);
    }

    /** How far into its last blow it is, from 0 to 1, when that is over. */
    public float blow(float partialTick) {
        return Mth.clamp((tickCount + partialTick - blowAt) / blowTicks(), 0.0F, 1.0F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(14.0);
    }
}
