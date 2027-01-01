package io.github.masteryoga1.bleach.garden;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.util.RandomSource;

/** What a koi looks like. Four are common; the other four come of two that differ, or by luck. Their pictures are in {@code tools/art/pond.py}. */
public enum KoiColour {
    /** White with red. */
    KOHAKU(5),
    /** Black with red and white. */
    SHOWA(4),
    /** White all over, and it shines. */
    PLATINUM(4),
    /** A little orange one, as in a bowl. */
    GOLDFISH(3),
    /** White with red and black. */
    SANKE(1),
    /** Blue as slate, with a red belly. */
    ASAGI(1),
    /** White, with one red spot on its head. */
    TANCHO(1),
    /** Gold all over. */
    OGON(1);

    /** Of two common ones that differ, every other young one is the kind named here; else it is like one of the two, or, one time in eight, whatever luck brings. */
    private static final List<Pair> PAIRS = List.of(new Pair(Set.of(KOHAKU, SHOWA), SANKE), new Pair(Set.of(KOHAKU, PLATINUM), TANCHO), new Pair(Set.of(SHOWA, PLATINUM), ASAGI), new Pair(Set.of(GOLDFISH, PLATINUM), OGON),
            new Pair(Set.of(GOLDFISH, KOHAKU), TANCHO), new Pair(Set.of(GOLDFISH, SHOWA), SANKE));
    private static final int LUCK = 8;
    private static final int ALL = Arrays.stream(values()).mapToInt(colour -> colour.share).sum();

    private final int share;

    KoiColour(int share) {
        this.share = share;
    }

    private record Pair(Set<KoiColour> of, KoiColour young) {
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What it is called in a player's record of its garden. */
    public String noted() {
        return "koi_" + key();
    }

    /** The colour of this name; a white and red one if there is none. */
    public static KoiColour of(String key) {
        return Arrays.stream(values()).filter(colour -> colour.key().equals(key)).findFirst().orElse(KOHAKU);
    }

    public static KoiColour of(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : KOHAKU;
    }

    /** Any of them, the common ones more often. */
    public static KoiColour any(RandomSource random) {
        int left = random.nextInt(ALL);
        for (KoiColour colour : values()) {
            left -= colour.share;
            if (left < 0) {
                return colour;
            }
        }
        return KOHAKU;
    }

    /** What the young one of these two looks like. */
    public static KoiColour young(KoiColour one, KoiColour other, RandomSource random) {
        for (Pair pair : PAIRS) {
            if (one != other && pair.of.contains(one) && pair.of.contains(other) && random.nextBoolean()) {
                return pair.young;
            }
        }
        return random.nextInt(LUCK) == 0 ? any(random) : random.nextBoolean() ? one : other;
    }
}
