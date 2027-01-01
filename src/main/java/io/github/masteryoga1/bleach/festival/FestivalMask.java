package io.github.masteryoga1.bleach.festival;

import java.util.Locale;

/** The masks one can win at the festival, of painted paper and worn over the face. Their models are in {@code tools/art/festival.py}, which names the same ones. */
public enum FestivalMask {
    FOX, HOLLOW, CAT, RABBIT;

    /** The name of its item. */
    public String item() {
        return name().toLowerCase(Locale.ROOT) + "_festival_mask";
    }
}
