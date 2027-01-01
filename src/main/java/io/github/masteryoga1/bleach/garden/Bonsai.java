package io.github.masteryoga1.bleach.garden;

import java.util.Locale;

/** The tiny trees in trays. Each is in three shapes, drawn in {@code tools/art/ornaments.py}. */
public enum Bonsai {
    PINE, MAPLE, GINKGO, WISTERIA;

    /** The name of its block. */
    public String block() {
        return name().toLowerCase(Locale.ROOT) + "_bonsai";
    }
}
