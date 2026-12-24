package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.world.EspadaGround;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan Louisenbairn, the Segunda Espada: an old, broad king with white hair swept back and a heavy moustache, an old scar
 * over his shut right eye and a crown of bone on his brow, in a long white coat with a collar of dark fur, a great axe in his
 * hand. He is kept at his post before the throne of a hall with no roof, outside the dome ({@code EspadaKeeper.BARAGGAN}),
 * and an operator's summons may make another.
 * Nothing of his is quick or untold: he walks or, left alone too long, comes by one Sonído, and strikes with his axe alone.
 */
public class Baraggan extends NamedEspada {
    /** What he does, synced so a client may draw him at it: he stands, shows his foe his back, or turns with his axe. */
    public static final byte STANDS = 0, BACK = 1, TURNS = 2;
    public static final int TURN_TICKS = 72;
    private static final EntityDataAccessor<Float> DATA_TURN_FROM =
            SynchedEntityData.defineId(Baraggan.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> DATA_ACT =
            SynchedEntityData.defineId(Baraggan.class, EntityDataSerializers.BYTE);
    public static final ResourceKey<DamageType> AXE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("kings_axe"));
    /** The cut of his uniform, whatever his form. Declared before his row, which reads it. */
    private static final ArmorMaterial.Layer UNIFORM = new ArmorMaterial.Layer(BleachMod.id("baraggan_uniform"));
    /**
     * The second seat, 2,800 maximum reiryoku and 600 health, over every seat's below his. An Adjuchas's origin only because
     * a row needs one: what Hollow he was is told nowhere. Neither hole nor number is drawn on him: his coat hides the one,
     * and where he bears the other is not known. He names no release, so he is one phase, with a Privaron Espada's numbers
     * and no Gran Rey Cero.
     */
    public static final Row ROW = new Row(2, HollowTier.ADJUCHAS, 2_800.0F, BleachConfig.BARAGGAN_HEALTH,
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.PURPLE, EspadaGround.BARAGGAN,
            new Look(-1, null, UNIFORM, UNIFORM, "arrogante", 0x4B3B63, 10, 2), List.of(), 1.0F,
            BleachConfig.ARRANCAR_NPC_PRIVARON, false);

    /** How many ticks of its round his axe is drawn at. Client side. */
    private int turned;
    /** How many ticks he has had a foe and none has come within his axe's reach. Server side; never saved. */
    private int alone;

    public Baraggan(EntityType<? extends Baraggan> type, Level level) {
        super(type, level);
    }

    @Override
    protected Row row() {
        return ROW;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TURN_FROM, 0.0F);
        builder.define(DATA_ACT, STANDS);
    }

    /** His walk before the kind's blade, at its priority, so that the blade never holds him; his axe over both. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new WalkGoal());
        super.registerGoals();
        goalSelector.addGoal(1, new HandOfTheClockGoal(this));
    }

    public byte act() {
        return entityData.get(DATA_ACT);
    }

    /** The yaw his axe points at, as the server strikes and a client draws it: once round, clockwise as seen from above. */
    public float handAt(float ticks) {
        return entityData.get(DATA_TURN_FROM) + 360.0F * Mth.clamp(ticks / TURN_TICKS, 0.0F, 1.0F);
    }

    /** Sets him to this, his axe to turn from this yaw; no clock ends it. Public for the smoke test. */
    public void setAct(byte act, float from) {
        entityData.set(DATA_TURN_FROM, from);
        entityData.set(DATA_ACT, act);
    }

    @Override
    public boolean windingUp() {
        return act() == BACK || act() == TURNS;
    }

    @Override
    protected void endWindUp() {
        entityData.set(DATA_ACT, STANDS);
    }

    /**
     * On a client, his axe held out, he faces the way it points, which vanilla's own turning would trail by up to 75 degrees,
     * and turns his back by an eighth of a turn a tick. The round is counted from when the client learns of it, 2 ticks on:
     * the server sends a change a tick late, and a body is drawn up to a tick behind. It trails by the packet's way alone.
     */
    @Override
    public void tick() {
        super.tick();
        turned = act() == TURNS ? Math.max(turned, 2) + 1 : 0;
        if (level().isClientSide && windingUp()) {
            turnTo(Vec3.directionFromRotation(0.0F, Mth.approachDegrees(yBodyRotO, handAt(turned), 45.0F)));
        }
    }

    /**
     * Sealed, with a foe but none within his axe's reach for {@code baraggan_sonido_seconds}, he is 2.5 off the one he hunts
     * by one Sonído; it is the kind's, over open ground, so he comes on the side he was seen on. Kept from it, or with
     * the one he hunts past its reach and these 2.5, some 18 off, he walks on.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity foe = getTarget();
        alone = foe == null || !foe.isAlive() || foeWithin(HandOfTheClockGoal.REACH) ? 0 : alone + 1;
        int wait = BleachConfig.get(BleachConfig.BARAGGAN_SONIDO_SECONDS) * 20;
        if (wait > 0 && alone >= wait && alone % 10 == 0 && !isReleased() && mayFight()) {
            Vec3 toward = foe.position().subtract(position());
            double step = toward.horizontalDistance() - 2.5;
            super.sonido(toward, step, Math.max(1.0, step - 0.5));
        }
    }

    /** To every other call, no: he steps neither aside from a blow, nor up to his foe, nor away. */
    @Override
    public boolean sonido(Vec3 direction, double distance, double minDistance) {
        return false;
    }

    /** Whether anyone he may strike, the one he hunts or another, is so near him. */
    boolean foeWithin(double reach) {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach),
                each -> distanceTo(each) <= reach && CeroBeam.mayStrike(this, each)).isEmpty();
    }

    @Override
    protected boolean strikesByHand() {
        return false;
    }

    @Override
    public boolean raisesArm(boolean main) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(windingUp() ? HandOfTheClockGoal.REACH : 0.0);
    }

    /** No Cero, in any form: every Cero's goal asks this before it begins one. */
    @Override
    public boolean keepsCharging() {
        return false;
    }

    /** No Bala, in any form: his arts go on to his Sonído as if its wait were not over. */
    @Override
    public boolean fireBala(LivingEntity target) {
        return false;
    }

    /**
     * Holds him while he has a foe, so that he never strolls: he walks to it, 2 blocks a second (a step goes by the square of
     * its speed) whatever a release adds, though not whatever slows him, and stands facing it with any within 6.
     */
    private final class WalkGoal extends Goal {
        WalkGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && mayFight();
        }

        @Override
        public void tick() {
            LivingEntity foe = getTarget();
            if (foe == null || foeWithin(6.0)) {
                getNavigation().stop();
            } else if (tickCount % 10 < 2) {
                getNavigation().moveTo(foe, 0.2152 / Math.max(getAttributeValue(Attributes.MOVEMENT_SPEED),
                        getAttributeBaseValue(Attributes.MOVEMENT_SPEED)));
            }
            if (foe != null) {
                getLookControl().setLookAt(foe, 10.0F, 30.0F);
            }
        }
    }
}
