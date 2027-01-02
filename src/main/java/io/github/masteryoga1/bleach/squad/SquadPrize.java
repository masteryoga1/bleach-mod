package io.github.masteryoga1.bleach.squad;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What a squad's stars open, one after the other: pretty things for its flag, and a cape for all of it. */
public enum SquadPrize {
    TAIL(3), STAR(6), GOLD(10), CAPE(15), TEETH(22), MOON(30), GLOW(40), CROWN(55);

    private final int stars;

    SquadPrize(int stars) {
        this.stars = stars;
    }

    /** How many stars it takes. */
    public int stars() {
        return stars;
    }

    public boolean isOpen(int had) {
        return had >= stars;
    }

    public MutableComponent title() {
        return Component.translatable("screen.bleach.style." + name().toLowerCase(Locale.ROOT));
    }

    /** The next one for a squad with so many stars, or null when it has them all. */
    @Nullable
    public static SquadPrize next(int had) {
        for (SquadPrize prize : values()) {
            if (!prize.isOpen(had)) {
                return prize;
            }
        }
        return null;
    }
}
