package io.github.masteryoga1.bleach.soul;

import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** An art that a soul calls out of a Bankai it has fought in for long enough ({@link BankaiArts}). */
interface BankaiArt {
    /** Its name in the language file, and in the call: {@code bankai_art.bleach.<id>}. */
    String id();

    /** What it costs, of maximum reiryoku. */
    double cost();

    /** Seconds from one call of it to the next, however the first ended. */
    int waitSeconds();

    /** The word that refuses it where he stands and looks now, before anything is paid, or null. */
    @Nullable
    default ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return null;
    }

    /** It is called and paid for: what the soul has out from now on, if anything, is its {@link SoulData#cast}. */
    void begin(ServerLevel level, Player wielder, SoulData data, long now);

    default Component title() {
        return Component.translatable("bankai_art.bleach." + id());
    }
}
