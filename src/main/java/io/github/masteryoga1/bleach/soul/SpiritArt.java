package io.github.masteryoga1.bleach.soul;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** What the Technique key does with a spirit's released blade, past all that {@link ShikaiEvents#gather} refuses. */
interface SpiritArt {
    boolean affords(SoulData data);

    /** Game time from which this press is answered: an art that does another thing for one who sneaks has a wait for each. */
    default long readyAt(Player wielder, SoulData data) {
        return data.artReadyAt;
    }

    /** The key goes down: what the soul has out from now on, if anything, is its {@link SoulData#cast}. */
    default void press(Player wielder, SoulData data, long now) {
    }

    /** The key comes up with nothing out, held for this much of a full charge, or as much as the soul can pay for. */
    default void loose(Player wielder, SoulData data, float charge, long now) {
    }

    /** What an art has out in the world, one a soul, never saved nor sent, until {@link Cloud#end}. */
    interface Cast {
        void tick(ServerLevel level, Player wielder, SoulData data, long now);

        /** The box a blast must pass through to scatter it ({@link Cloud#blownBy}). */
        AABB box(Player wielder);

        /** What its wielder is told when one does. */
        default String scattered() {
            return "message.bleach.art.scattered";
        }

        /** Whether the key rests for a while after it, however it ended: not if this art's wait ran from the press. */
        default boolean rests() {
            return true;
        }
    }
}
