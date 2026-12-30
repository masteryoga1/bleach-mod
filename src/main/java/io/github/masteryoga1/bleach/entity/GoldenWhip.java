package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Kinshara;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Kinshara out at its length, for show, as {@link LongBlade} is: drawn from its wielder's hand to the flower at its tip, which
 * is where this stands. What the flower takes hold of, and what comes out of it, is {@link Kinshara}'s.
 */
public class GoldenWhip extends LongBlade {
    private static final EntityDataAccessor<Float> DATA_TUNED =
            SynchedEntityData.defineId(GoldenWhip.class, EntityDataSerializers.FLOAT);

    public GoldenWhip(EntityType<? extends GoldenWhip> type, Level level) {
        super(type, level);
    }

    /** One in this wielder's hand, its flower here, added to the level. */
    public static GoldenWhip out(ServerLevel level, Player wielder, Vec3 at) {
        GoldenWhip whip = new GoldenWhip(ModEntities.GOLDEN_WHIP.get(), level);
        whip.leave(wielder, at);
        level.addFreshEntity(whip);
        return whip;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TUNED, 0.0F);
    }

    @Override
    protected boolean held(Player wielder) {
        return Kinshara.holds(wielder, this);
    }

    /** How far the string is tuned, from 0 to 1: it trembles the more, and shines. */
    public void tune(float tuned) {
        entityData.set(DATA_TUNED, tuned);
    }

    public float tuned() {
        return entityData.get(DATA_TUNED);
    }
}
