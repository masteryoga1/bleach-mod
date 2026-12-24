package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * A creature a named Espada made, his alone: once he is beaten, dead, gone or in another world, it is gone on its next
 * tick. It knows him by his entity id, as each body kept at his post has the last one's UUID and must not take on the last
 * one's creatures. Its type is never saved and is in {@code #bleach:spirits}, and it is a {@link Mob} and no
 * {@code Enemy}, so that cutting one down grows no soul; it leaves no loot or experience either, and nothing carries it off.
 */
public abstract class EspadaCreature extends Mob {
    private int ownerId = -1;

    protected EspadaCreature(EntityType<? extends EspadaCreature> type, Level level) {
        super(type, level);
    }

    /** Makes it this Espada's, before it joins his world. */
    public void setOwner(NamedEspada owner) {
        ownerId = owner.getId();
    }

    /** Its Espada while he stands in its world, unbeaten, or null. Server side only. */
    @Nullable
    public NamedEspada owner() {
        return level().getEntity(ownerId) instanceof NamedEspada his && his.isAlive() && !his.isBeaten() ? his : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel && !isRemoved() && owner() == null) {
            discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** No boat, Negación or Caja takes it, forced or not. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** Every sound goes only to those who hear spirits. Nothing is played on the client. */
    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        if (!isSilent() && !level().isClientSide()) {
            SpiritSenses.play(this, sound, getSoundSource(), volume, pitch, false);
        }
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }
}
