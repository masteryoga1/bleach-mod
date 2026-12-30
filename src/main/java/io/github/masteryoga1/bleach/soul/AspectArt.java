package io.github.masteryoga1.bleach.soul;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** What an aspect of death does as its bearer calls on it ({@link AspectEvents#press}). */
interface AspectArt {
    /**
     * Does it, or, changing nothing, says why it cannot.
     *
     * @param full whether its bearer is in the second release, where every aspect has its full form
     * @return what the bearer is told instead, or null when it is done
     */
    @Nullable
    Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now);

    static AspectArt of(DeathAspect aspect) {
        return switch (aspect) {
            case SOLITUDE -> Solitude.ART;
            case OLD_AGE -> OldAge.ART;
            case SACRIFICE -> Sacrifice.ART;
            case EMPTINESS -> Emptiness.ART;
            case DESPAIR -> Despair.ART;
            case DESTRUCTION -> Destruction.ART;
            case INTOXICATION -> Intoxication.ART;
            case MADNESS -> Madness.ART;
            case GREED -> Greed.ART;
            case RAGE -> Rage.ART;
        };
    }

    /** An art that takes a while, one a soul ({@link AspectEvents#tick}). It ends with the release. */
    interface Going {
        /** One tick of it. False when it is over. */
        boolean tick(ServerLevel level, Player bearer, SoulData data, long now);

        /** Whether bound arms end it. */
        default boolean needsArms() {
            return true;
        }

        /** It is over, by itself or cut short. */
        default void ended(Player bearer) {
        }
    }
}
