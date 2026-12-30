package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Tenken;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The giant that Tenken calls, for show, as {@link LongBlade} is: whom it strikes is {@link Tenken}'s. In Shikai there is
 * only an arm of it, over its wielder's own; it stands where he stands and faces as he does.
 */
public class Myoo extends LongBlade {
    /** The ticks one blow takes, and after how many it lands. */
    public static final int BLOW = 12, LANDS = 6;
    /** Its blows so far, twice over, and one more if the last was the fist's: a client sees each begin. */
    private static final EntityDataAccessor<Integer> DATA_BLOWS =
            SynchedEntityData.defineId(Myoo.class, EntityDataSerializers.INT);
    /** How far it follows a look up or down. */
    private static final float NODS = 40.0F;
    /** Client side: its age as the last blow began. */
    private int blowAt = -BLOW;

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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BLOWS, 0);
    }

    @Override
    protected boolean held(Player wielder) {
        return Tenken.holds(wielder, this);
    }

    /** It is where he is, and turned as he is. */
    public void follow(Player wielder) {
        setPos(wielder.position());
        setYRot(wielder.getYRot());
        setXRot(Mth.clamp(wielder.getXRot(), -NODS, NODS));
    }

    /** It begins a blow, of the fist or the sword. */
    public void strike(boolean fist) {
        entityData.set(DATA_BLOWS, (entityData.get(DATA_BLOWS) / 2 + 1) * 2 + (fist ? 1 : 0));
    }

    // ---- What a client sees ----

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_BLOWS.equals(key) && entityData.get(DATA_BLOWS) > 0) {
            blowAt = tickCount;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        super.lerpTo(x, y, z, yRot, xRot, steps);
        setRot(yRot, xRot);
    }

    /** Whether its last blow was the fist's. */
    public boolean isFist() {
        return entityData.get(DATA_BLOWS) % 2 == 1;
    }

    /** How far into its last blow it is, from 0 to 1, when that is over. */
    public float blow(float partialTick) {
        return Mth.clamp((tickCount + partialTick - blowAt) / BLOW, 0.0F, 1.0F);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(14.0);
    }
}
