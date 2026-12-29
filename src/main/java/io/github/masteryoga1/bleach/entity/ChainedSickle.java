package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Kazeshini;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of Kazeshini's sickles out on its chain, for show, as {@link LongBlade} is: what it cuts is {@link Kazeshini}'s. It is
 * drawn as the blade its wielder holds, whose other hand is empty the while.
 */
public class ChainedSickle extends LongBlade {
    public ChainedSickle(EntityType<? extends ChainedSickle> type, Level level) {
        super(type, level);
    }

    /** One of this wielder's, here, added to the level. */
    public static ChainedSickle out(ServerLevel level, Player wielder, Vec3 at) {
        ChainedSickle sickle = new ChainedSickle(ModEntities.CHAINED_SICKLE.get(), level);
        sickle.leave(wielder, at);
        level.addFreshEntity(sickle);
        return sickle;
    }

    @Override
    protected boolean held(Player wielder) {
        return Kazeshini.holds(wielder, this);
    }
}
