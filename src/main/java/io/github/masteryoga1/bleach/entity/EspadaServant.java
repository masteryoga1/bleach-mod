package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of Szayelaporro's two servants, small, round and near enough twins: Lumina, with two tails of hair, and Verona, with
 * one short one. They keep at his heel, and have no goal and no target, so they never strike anyone. He may draw one in to
 * mend himself ({@link Szayelaporro.MendGoal}): a small light then, which any soul's blow makes a body again, unharmed.
 */
public class EspadaServant extends EspadaCreature {
    private static final EntityDataAccessor<Boolean> VERONA =
            SynchedEntityData.defineId(EspadaServant.class, EntityDataSerializers.BOOLEAN);
    /** Whether he is drawing it in, a light on its way to his hand: a client draws no body then. */
    private static final EntityDataAccessor<Boolean> LIGHT =
            SynchedEntityData.defineId(EspadaServant.class, EntityDataSerializers.BOOLEAN);
    /** How far from him they stop, and how far he may go from one before it comes after him, in blocks. */
    private static final double HEEL = 2.0, FAR = 4.0;
    /** The steps a light has still to take to his hand. */
    private int steps;

    public EspadaServant(EntityType<? extends EspadaServant> type, Level level) {
        super(type, level);
    }

    /** Sets it here as his, whole: Verona, or Lumina. */
    void setUp(NamedEspada owner, Vec3 at, boolean verona) {
        setUp(owner, at, BleachConfig.SZAYELAPORRO_SERVANT_HEALTH);
        entityData.set(VERONA, verona);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VERONA, false);
        builder.define(LIGHT, false);
    }

    public boolean isVerona() {
        return entityData.get(VERONA);
    }

    public boolean isLight() {
        return entityData.get(LIGHT);
    }

    /** Makes it a light that reaches his hand in this many steps ({@link #cross}). The next blow lands, whatever the last. */
    void drawIn(int steps) {
        this.steps = steps;
        invulnerableTime = 0;
        getNavigation().stop();
        setNoGravity(true);
        entityData.set(LIGHT, true);
    }

    /** One step of a light's way, straight to where his hand is now, through whatever stands between. */
    void cross(Vec3 hand) {
        setDeltaMovement(Vec3.ZERO);
        setPos(position().add(hand.subtract(getBoundingBox().getCenter()).scale(1.0 / steps--)));
    }

    /** Lets a light go: it is a body again where it is, or beside him if that is in a wall. */
    void letGo() {
        if (isLight()) {
            entityData.set(LIGHT, false);
            setNoGravity(false);
            if (owner() != null && !level().noCollision(this)) {
                setPos(owner().position());
            }
        }
    }

    /** A blow that would harm a light frees it instead. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (isLight() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            letGo();
        } else {
            super.actuallyHurt(source, amount);
        }
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(isVerona() ? "entity.bleach.verona" : "entity.bleach.lumina");
    }

    /**
     * It looks up at him, and may set out for a place at his heel: on his far side from whoever struck it in the last 5
     * seconds, the nearest when he is far, or now and then any, underfoot too; never one off his ground, up his stair.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        NamedEspada his = owner();
        if (his == null || isLight()) {
            return;
        }
        getLookControl().setLookAt(his, 30.0F, 60.0F);
        LivingEntity striker = getLastHurtByMob();
        boolean far = distanceToSqr(his) > FAR * FAR;
        if (tickCount % 10 == 0 && (striker != null || far || random.nextInt(8) == 0)) {
            Vec3 way = striker != null ? his.position().subtract(striker.position())
                    : far ? position().subtract(his.position()) : new Vec3(random.nextGaussian(), 0.0, random.nextGaussian());
            Vec3 place = his.position().add(way.multiply(1.0, 0.0, 1.0).normalize().scale(HEEL));
            BlockPos cell = BlockPos.containing(place);
            // Not for a cell in a tank or a wall either: its way there would end on the halls' floor above, up his stair.
            if (his.isWithinRestriction(cell) && level().getBlockState(cell).getCollisionShape(level(), cell).isEmpty()) {
                getNavigation().moveTo(place.x, place.y, place.z, 1.0);
            }
        }
    }
}
