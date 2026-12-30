package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Ryumon;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The great axe of Ryūmon Hōzukimaru, on the chain between its other two blades, for show, as {@link LongBlade} is: whom it
 * strikes is {@link Ryumon}'s. It hangs at its wielder's back, or stands where he has swung it to, and clients learn from it
 * how much of its dragon is red.
 */
public class RyumonAxe extends LongBlade {
    private static final EntityDataAccessor<Boolean> DATA_SWUNG =
            SynchedEntityData.defineId(RyumonAxe.class, EntityDataSerializers.BOOLEAN);
    /** How much of the crest is red, in hundredths. */
    private static final EntityDataAccessor<Integer> DATA_CREST =
            SynchedEntityData.defineId(RyumonAxe.class, EntityDataSerializers.INT);

    public RyumonAxe(EntityType<? extends RyumonAxe> type, Level level) {
        super(type, level);
    }

    /** One at this wielder's back, added to the level. */
    public static RyumonAxe out(ServerLevel level, Player wielder) {
        RyumonAxe axe = new RyumonAxe(ModEntities.RYUMON_AXE.get(), level);
        axe.leave(wielder, wielder.position().add(0.0, 1.0, 0.0));
        level.addFreshEntity(axe);
        return axe;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SWUNG, false);
        builder.define(DATA_CREST, 0);
    }

    @Override
    protected boolean held(Player wielder) {
        return Ryumon.has(wielder, this);
    }

    /** What clients are to see of it: whether it is off his back, and how much of its crest is red, from 0 to 1. */
    public void show(boolean swung, float crest) {
        entityData.set(DATA_SWUNG, swung);
        entityData.set(DATA_CREST, (int) (100.0F * crest));
    }

    public boolean isSwung() {
        return entityData.get(DATA_SWUNG);
    }

    public float crest() {
        return entityData.get(DATA_CREST) / 100.0F;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.0);
    }
}
