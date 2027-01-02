package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.story.Stories;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** The days on which Karakura Town plays and is left in peace: its festival ({@link Festival}) and a snow day ({@link SnowDay}). Whatever comes by itself asks here. */
public final class TownPeace {
    private TownPeace() {
    }

    /** Whether nothing that fights may come to this soul by itself. */
    public static boolean near(ServerPlayer soul) {
        return Festival.near(soul) || SnowDay.near(soul) || Stories.near(soul);
    }

    /** Whether the living see every soul here, and run from none. */
    public static boolean allAreSeen(Level level) {
        return level instanceof ServerLevel here && (Festival.on(here) || SnowDay.on(here));
    }
}
