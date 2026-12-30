package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Komamura's own giant in a fight in the training hall: the same as any wielder's to a client, but it is his on the server. In
 * Shikai there is an arm of it for as long as one blow takes, and in his Bankai it stands whole behind him, and what wounds it
 * wounds him.
 */
final class HallGiant extends Myoo {
    private final Captain captain;
    /** When the lone arm is gone again. */
    private long until;

    private HallGiant(ServerLevel level, Captain captain, boolean whole) {
        super(ModEntities.MYOO.get(), level);
        this.captain = captain;
        leave(captain, captain.position());
        if (whole) {
            wear(false);
        }
        follow(captain);
    }

    /** One of his, an arm of it or the whole, added to the level. */
    static HallGiant of(ServerLevel level, Captain captain, boolean whole) {
        HallGiant giant = new HallGiant(level, captain, whole);
        giant.mind();
        level.addFreshEntity(giant);
        return giant;
    }

    /** It begins a blow, and lands it with his art, so many ticks from now. */
    void strikesWith(Blow way) {
        until = level().getGameTime() + blowTicks() + 4;
        strike(way);
    }

    @Override
    protected void mind() {
        if (captain.isRemoved() || captain.level() != level() || !captain.fights(captain.foe()) || captain.beaten()
                || form() == Form.ARM && until != 0L && level().getGameTime() > until) {
            discard();
        } else if (form() == Form.ARM) {
            follow(captain);
        } else {
            stand(captain);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !level().isClientSide() && form() != Form.ARM && captain.fights(source.getEntity()) && captain.hurt(source, amount);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
