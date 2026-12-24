package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of Szayelaporro's two servants, small, round and near enough twins: Lumina, with two tails of hair, and Verona, with
 * one short one. They keep at his heel, and have no goal and no target, so they never strike anyone.
 */
public class EspadaServant extends EspadaCreature {
    private static final EntityDataAccessor<Boolean> VERONA =
            SynchedEntityData.defineId(EspadaServant.class, EntityDataSerializers.BOOLEAN);
    /** How far from him they stop, and how far he may go from one before it comes after him, in blocks. */
    private static final double HEEL = 2.0, FAR = 4.0;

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
    }

    public boolean isVerona() {
        return entityData.get(VERONA);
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
        if (his == null) {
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
