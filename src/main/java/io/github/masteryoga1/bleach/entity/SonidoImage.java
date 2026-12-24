package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.Sonido;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An image a named Espada leaves where he stood as his Sonído takes him from there, drawn as him. It is no creature, so
 * nothing hunts, binds, senses or devours it, and nobody gains by it. A blow by hand bursts it, as does an arrow, a trident
 * or what else hurts whatever it hits; the arts look for a creature, and pass through it. It goes out in Sonído's dust, with
 * its time, his fall or his release, when he is no longer in its world, or as he winds up. One of a ring he stands about a
 * foe ({@link #RING}) is the other way about: it is at a place he was never at, and lasts while he winds up.
 */
public class SonidoImage extends Entity {
    /** The entity id of whose image it is, for its renderer too. */
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(SonidoImage.class, EntityDataSerializers.INT);
    /**
     * The life of one of a ring ({@link GemelosGoal}): as long as he winds up, whatever ends that. Any other goes as he
     * begins to, so there are never more than five of him.
     */
    static final int RING = 0;
    /** How many ticks it stands, or {@link #RING}. Server side only. */
    private int life;

    public SonidoImage(EntityType<? extends SonidoImage> type, Level level) {
        super(type, level);
    }

    /** Leaves an image of him here, turned this way, for this many ticks. Server side. */
    public static SonidoImage leave(NamedEspada his, Vec3 at, float yaw, int ticks) {
        SonidoImage image = new SonidoImage(ModEntities.SONIDO_IMAGE.get(), his.level());
        image.moveTo(at, yaw, 0.0F);
        image.entityData.set(DATA_OWNER, his.getId());
        image.life = ticks;
        his.level().addFreshEntity(image);
        return image;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
    }

    /** Whose image it is, while he stands in its world, unreleased and, on the server, unbeaten; or null. Both sides. */
    @Nullable
    public NamedEspada owner() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof NamedEspada his && his.isAlive() && !his.isBeaten()
                && !his.isReleased() ? his : null;
    }

    @Override
    public void tick() {
        super.tick();
        NamedEspada his = owner();
        if (level() instanceof ServerLevel server && !isRemoved() && (his == null || his.windingUp() != (life == RING)
                || life != RING && tickCount >= life)) {
            goOut(server);
        }
    }

    private void goOut(ServerLevel server) {
        Sonido.dust(server, position());
        discard();
    }

    /** A blow or a shot bursts it, unless its striker could not touch him either ({@link SpiritEvents#cannotTouch}). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        NamedEspada his = owner();
        if (!(level() instanceof ServerLevel server) || isRemoved() || his == null
                || !BakudoEffect.ownBlow(source) && !(source.getDirectEntity() instanceof Projectile)
                || source.getEntity() instanceof LivingEntity striker && SpiritEvents.cannotTouch(striker, his)) {
            return false;
        }
        goOut(server);
        return true;
    }

    /** So that a hand can aim at it, and an arrow meets it. */
    @Override
    public boolean isPickable() {
        return true;
    }

    /** Never saved (see the type's noSave). */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
