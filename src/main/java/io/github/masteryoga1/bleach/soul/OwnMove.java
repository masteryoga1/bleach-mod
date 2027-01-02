package io.github.masteryoga1.bleach.soul;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** A move that takes a while, of something a soul made up itself and holds: its bow or its Fullbring. It ends as that is let go of. */
public interface OwnMove extends AspectArt.Going {
    /** Whether what does it is at hand still, and does as its bearer wants. */
    boolean holds(Player bearer, SoulData data);

    /** Whether one goes on. */
    static boolean goesOn(SoulData data) {
        return data.going instanceof OwnMove;
    }

    /** One tick of whichever goes on, of any player's. */
    static void tick(Player player, SoulData data, long now) {
        if (data.going instanceof OwnMove move && (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()
                || !move.holds(player, data) || move.needsArms() && AspectEvents.armsShut(player) || !move.tick(level, player, data, now))) {
            AspectEvents.stop(player, data);
        }
    }

    /** Ends what goes on, if it is one of these. */
    static void end(Player player, SoulData data) {
        if (goesOn(data)) {
            AspectEvents.stop(player, data);
        }
    }
}
