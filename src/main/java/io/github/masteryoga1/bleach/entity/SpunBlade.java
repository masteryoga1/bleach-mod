package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Sakanade;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Sakanade as it spins by its ring in its wielder's hand, for show, as {@link ZabimaruLash} is: what its scent does is
 * {@link Sakanade}'s. It goes where he goes, and is gone as soon as the blade does not spin any more. The hand holds only the
 * ring the while.
 */
public class SpunBlade extends ZabimaruLash {
    public SpunBlade(EntityType<? extends SpunBlade> type, Level level) {
        super(type, level);
    }

    /** One in this wielder's hand, added to the level. */
    public static SpunBlade by(ServerLevel level, Player wielder) {
        SpunBlade blade = new SpunBlade(ModEntities.SPUN_BLADE.get(), level);
        blade.leave(wielder, wielder.position());
        level.addFreshEntity(blade);
        return blade;
    }

    @Override
    public int lifeTicks() {
        return Sakanade.SPINS + 2;
    }

    @Override
    public void tick() {
        super.tick();
        Entity owner = owner();
        if (owner != null && !isRemoved()) {
            setPos(owner.position());
        }
        if (!level().isClientSide() && !(owner instanceof Player wielder && Sakanade.spins(wielder, this))) {
            discard();
        }
    }
}
