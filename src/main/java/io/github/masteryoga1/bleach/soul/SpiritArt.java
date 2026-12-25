package io.github.masteryoga1.bleach.soul;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** What the Technique key does with a spirit's released blade, past all that {@link ShikaiEvents#gather} refuses. */
interface SpiritArt {
    boolean affords(SoulData data);

    /** The key goes down: what the soul has out from now on is its {@link SoulData#cast}. */
    void press(Player wielder, SoulData data, long now);

    /** What an art has out in the world, one a soul, never saved nor sent, until {@link Cloud#end}. */
    interface Cast {
        void tick(ServerLevel level, Player wielder, SoulData data, long now);

        /** The box a blast must pass through to scatter it ({@link Cloud#blownBy}). */
        AABB box(Player wielder);
    }
}
