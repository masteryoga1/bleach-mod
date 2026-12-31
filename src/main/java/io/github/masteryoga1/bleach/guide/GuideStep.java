package io.github.masteryoga1.bleach.guide;

import java.util.function.Function;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/**
 * One thing the guide tells a player to do. Its title is {@code guide.bleach.<chapter>.<id>} and how to do it the same with
 * {@code .how}, which takes {@code words}.
 *
 * @param done     whether this player has done it
 * @param words    what the text about how to do it takes: keys, numbers
 * @param progress how far it is and how far it must come, or null for a thing done all at once
 * @param way      where to go for it from here, or null
 * @param strength the maximum reiryoku it is fair to try it with, or 0
 * @param extra    whether it may be left out: the guide never calls it the next thing to do
 * @param growing  whether it asks for nothing but more reiryoku, so that it tells where to find that fastest
 */
record GuideStep(String id, Predicate<GuideView> done, Function<GuideView, Object[]> words,
                 @Nullable Function<GuideView, int[]> progress,
                 @Nullable Function<GuideView, Component> way, int strength, boolean extra, boolean growing) {
    static GuideStep of(String id, Predicate<GuideView> done, Object... words) {
        return new GuideStep(id, done, view -> words, null, null, 0, false, false);
    }

    GuideStep words(Function<GuideView, Object[]> words) {
        return new GuideStep(id, done, words, progress, way, strength, extra, growing);
    }

    GuideStep progress(Function<GuideView, Integer> have, int need) {
        return new GuideStep(id, done, words, view -> new int[] {have.apply(view), need}, way, strength, extra, growing);
    }

    GuideStep way(Function<GuideView, Component> way) {
        return new GuideStep(id, done, words, progress, way, strength, extra, growing);
    }

    GuideStep strength(int strength) {
        return new GuideStep(id, done, words, progress, way, strength, extra, growing);
    }

    GuideStep asExtra() {
        return new GuideStep(id, done, words, progress, way, strength, true, growing);
    }

    GuideStep ofGrowing() {
        return new GuideStep(id, done, words, progress, way, strength, extra, true);
    }
}
