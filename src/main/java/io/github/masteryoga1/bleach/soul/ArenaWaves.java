package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HollowKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What comes in each wave of the Hollow arena ({@link WaveArena}), and what having beaten it is worth. The waves are the same
 * for every soul, so that a wave's number says how strong one has become: small, weak Hollows at first, more of them and
 * stronger ones each time, and a great one in every fifth. These read only their arguments and the config.
 */
public final class ArenaWaves {
    /** Every so many waves a great one comes, and from the wave after it, once beaten, a game may begin, every other time. */
    public static final int GREAT_EVERY = 5, STEP = 10;
    /** The wave in which a common Hollow, an Adjuchas and a Vasto Lorde are as strong as any other of their kind. */
    private static final int COMMON_WAVE = 6, ADJUCHAS_WAVE = 15, VASTO_WAVE = 20;
    /**
     * How much more health, harm and reiatsu each wave after that one brings, and how much less each before it. All grow
     * slowly: with much more health a late wave is won by patience alone, with much more harm the six of the thirtieth fell a
     * strong soul in the best armour before it can turn round, and a Hollow's reiatsu that is more than three times a soul's
     * own takes little harm from it, while a Vasto Lorde's weighs on it besides.
     */
    private static final double BODY_MORE = 1.07, HARM_MORE = 1.05, REIATSU_MORE = 1.1, YOUNG_LESS = 0.1;
    /** How much more a wave is worth than the one before it, as if its Hollows' reiatsu grew so. */
    private static final double WORTH_MORE = 1.21;
    /** How many are in a wave at most, for one soul, and how many of them stand in the arena at once. */
    private static final int MOST = 18, AT_ONCE = 6, AT_ONCE_MOST = 14;
    /** How many more come for each soul that fights beside the first, and how much more a great one of them bears. */
    private static final double MORE_EACH = 0.6;
    private static final List<HollowKind> FIRST = List.of(HollowKind.SPIDER, HollowKind.HEXAPODUS, HollowKind.HOUND),
            LATER = List.of(HollowKind.SPIDER, HollowKind.HEXAPODUS, HollowKind.HOUND, HollowKind.SERPENT, HollowKind.BAT, HollowKind.BRUTE, HollowKind.SCORPION),
            GREAT = List.of(HollowKind.SERPENT, HollowKind.BRUTE, HollowKind.SCORPION);
    /** The reiatsu of a common one in the wave it is itself in, all kinds together. */
    private static final float COMMON_REIATSU = 60.0F;
    /** What a wave may always be worth, however small the soul. */
    private static final double GROWTH_FREE = 6.0;
    /** What a wave is worth at least before the share is taken, however strong the soul: with the share as it comes, one. */
    private static final double GROWTH_LEAST = 1.25;

    /**
     * One that comes.
     *
     * @param size    how large it is, 1 being its kind's own
     * @param body    what its health is multiplied by, on top of its size
     * @param harm    what every blow and Cero of its own is multiplied by
     * @param reiatsu its reiatsu
     * @param great   whether it is the great one of its wave
     */
    public record Foe(HollowKind kind, float size, float body, float harm, float reiatsu, boolean great) {
    }

    private ArenaWaves() {
    }

    /** Whether a great one comes in this wave. */
    public static boolean isGreat(int wave) {
        return wave % GREAT_EVERY == 0;
    }

    /** How many stand in the arena at once, at most, against so many souls. */
    public static int atOnce(int souls) {
        return Math.min(AT_ONCE_MOST, AT_ONCE + 2 * (souls - 1));
    }

    /** How many come in this wave in all, for so many souls, beside the great ones. */
    public static int many(int wave, int souls) {
        int one = Math.min(MOST, isGreat(wave) ? 1 + wave / 5 : wave);
        return Mth.ceil(one * (1.0 + MORE_EACH * (souls - 1)));
    }

    /** All that come in this wave for so many souls, in order: the great ones first. */
    public static List<Foe> wave(int wave, int souls, RandomSource random) {
        List<Foe> foes = new ArrayList<>();
        if (isGreat(wave)) {
            // They are not more for more souls, but bear more.
            greatOnes(wave, random).forEach(foe -> foes.add(new Foe(foe.kind, foe.size, (float) (foe.body * (1.0 + MORE_EACH * (souls - 1))), foe.harm, foe.reiatsu, true)));
        }
        int many = many(wave, souls), adjuchas = wave <= ADJUCHAS_WAVE || isGreat(wave) ? 0 : Math.min(many / 3, 1 + (wave - ADJUCHAS_WAVE) / 3);
        for (int each = 0; each < many; each++) {
            List<HollowKind> kinds = wave < 4 ? FIRST : LATER;
            foes.add(each < adjuchas ? foe(HollowKind.ADJUCHAS, wave, ADJUCHAS_WAVE) : foe(kinds.get(random.nextInt(kinds.size())), wave, COMMON_WAVE));
        }
        return foes;
    }

    /** One of these, a giant of its kind, up to the tenth wave; Adjuchas in the fifteenth, a Vasto Lorde in the twentieth, and by turns from there. */
    private static List<Foe> greatOnes(int wave, RandomSource random) {
        int round = wave / STEP;
        if (wave < ADJUCHAS_WAVE) {
            Foe one = foe(GREAT.get(random.nextInt(GREAT.size())), wave, COMMON_WAVE);
            return List.of(new Foe(one.kind, 1.5F, one.body * 2.0F, one.harm * 1.25F, one.reiatsu * 1.5F, true));
        }
        List<Foe> great = new ArrayList<>();
        boolean vasto = wave % STEP == 0;
        for (int each = 0; each < Math.min(3, vasto ? round - 1 : round + 1); each++) {
            great.add(vasto ? foe(HollowKind.VASTO_LORDE, wave, VASTO_WAVE) : foe(HollowKind.ADJUCHAS, wave, ADJUCHAS_WAVE));
        }
        return great;
    }

    /** One that flies, for who stays out of the others' reach in this wave. */
    static Foe flier(int wave) {
        return foe(HollowKind.BAT, wave, COMMON_WAVE);
    }

    /** One of this kind in this wave, which is as any other of its kind in the wave {@code own}. */
    private static Foe foe(HollowKind kind, int wave, int own) {
        int after = Math.max(0, wave - own);
        float young = (float) Math.max(0.5, 1.0 - YOUNG_LESS * Math.max(0, own - wave));
        return new Foe(kind, young, (float) (young * Math.pow(BODY_MORE, after) * BleachConfig.get(BleachConfig.ARENA_BODY)),
                (float) (young * Math.pow(HARM_MORE, after) * BleachConfig.get(BleachConfig.ARENA_HARM)),
                (float) (kind.reiatsu * young * Math.pow(REIATSU_MORE, after)), false);
    }

    // ---- What it is worth ----

    /**
     * What a soul of this maximum reiryoku grows by for having beaten this wave: a share of what as many Hollows, stronger
     * with each wave, would have brought it one by one ({@link HollowLogic#killGrowth}), as nothing can be lost there. A great one
     * counts as four. Never more than a small share of what it has, or a strong soul would double itself in a few games.
     */
    public static double worth(int wave, float reiryoku) {
        int after = Math.max(0, wave - COMMON_WAVE);
        float reiatsu = (float) (COMMON_REIATSU * Math.max(0.5, 1.0 - YOUNG_LESS * Math.max(0, COMMON_WAVE - wave)) * Math.pow(WORTH_MORE, after));
        double hunted = Math.max(GROWTH_LEAST, (many(wave, 1) + (isGreat(wave) ? 4 : 0)) * HollowLogic.killGrowth(reiatsu, reiryoku, false));
        return Math.min(hunted * BleachConfig.get(BleachConfig.ARENA_GROWTH), Math.max(GROWTH_FREE, reiryoku * BleachConfig.get(BleachConfig.ARENA_GROWTH_MOST)));
    }

    /** The experience points it is worth. */
    static int experience(int wave) {
        return 5 + 2 * Math.min(wave, 50);
    }

    /** What lies ready for a soul that beats this wave for the first time: something in every fifth. */
    public static List<ItemStack> treasure(int wave) {
        if (!isGreat(wave)) {
            return List.of();
        }
        return switch (wave) {
            case 5 -> List.of(new ItemStack(Items.GOLDEN_APPLE, 3));
            case 10 -> List.of(new ItemStack(Items.DIAMOND, 4));
            case 15 -> List.of(new ItemStack(Items.GOLDEN_APPLE, 8), new ItemStack(Items.DIAMOND, 6));
            case 20 -> List.of(new ItemStack(Items.NETHERITE_INGOT, 2));
            case 25 -> List.of(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2));
            default -> List.of(new ItemStack(Items.NETHERITE_INGOT, 2), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1));
        };
    }

    /** The waves a soul that has beaten this many may begin with: the first, and the one after every tenth it has beaten. */
    public static List<Integer> beginnings(int best) {
        List<Integer> from = new ArrayList<>();
        for (int wave = 1; wave - 1 <= best; wave += STEP) {
            from.add(wave);
        }
        return from;
    }
}
