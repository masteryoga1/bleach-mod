package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import javax.annotation.Nullable;

/** Which art each spirit's ability is. */
final class SpiritArts {
    private SpiritArts() {
    }

    /** Null for one with none for the key, and for Getsuga Tenshō, whose own way {@link ShikaiEvents} keeps. */
    @Nullable
    static SpiritArt of(ZanpakutoSpirit.Ability ability) {
        return switch (ability) {
            case PETALS -> Petals.ART;
            case NONE, GETSUGA_TENSHO, SEGMENT_LASH -> null;
        };
    }
}
