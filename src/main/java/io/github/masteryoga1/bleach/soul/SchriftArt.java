package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.quincy.Schrift;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** What one letter does as its bearer calls on it. */
interface SchriftArt {
    static SchriftArt of(Schrift letter) {
        return switch (letter) {
            case ANTITHESIS -> Antithesis.ART;
            case WIND -> TheWind.ART;
            case POWER -> ThePower.ART;
            case GLUTTON -> TheGlutton.ART;
            case ZOMBIE -> TheZombie.ART;
            case LOVE -> TheLove.ART;
        };
    }

    /**
     * Its bearer calls on it, past all that {@link SchriftEvents#press} refuses.
     *
     * @param full whether he is in Vollständig, in which each letter comes into its own
     * @return null once it is done, to be paid for; or what he is told instead, and nothing is paid
     */
    @Nullable
    Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now);
}
