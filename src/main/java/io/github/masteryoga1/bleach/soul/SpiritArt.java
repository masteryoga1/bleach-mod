package io.github.masteryoga1.bleach.soul;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** What the Technique key does with a spirit's released blade, past all that {@link ShikaiEvents#gather} refuses. */
interface SpiritArt {
    /** Whether the soul can pay for this press, or, asked again as the key comes up, for what it let go. */
    boolean affords(Player wielder, SoulData data);

    /** Game time from which this press is answered. An art whose two presses wait apart gives the wait of the one asked. */
    default long readyAt(Player wielder, SoulData data) {
        return data.artReadyAt;
    }

    /** The word that refuses this press while its wait runs or the soul has an art out, or null when it is answered. */
    @Nullable
    default ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        return data.cast != null || now < readyAt(wielder, data) ? ShikaiEvents.GatherResult.COOLDOWN : null;
    }

    /** Whether there is ground for it where he looks, if it asks for any. Asked last, and nothing is paid without. */
    default boolean hasGround(Player wielder, SoulData data) {
        return true;
    }

    /** The key goes down: what the soul has out from now on, if anything, is its {@link SoulData#cast}. */
    default void press(Player wielder, SoulData data, long now) {
    }

    /** The key comes up with nothing out, held for this much of a full charge, or as much as the soul can pay for. */
    default void loose(Player wielder, SoulData data, float charge, long now) {
    }

    /** What an art has out in the world, one a soul, never saved nor sent, until {@link Cloud#end}. */
    interface Cast {
        void tick(ServerLevel level, Player wielder, SoulData data, long now);

        /** The key comes up with it out, the blade still able: for an art that is held first and let go then. */
        default void loose(Player wielder, SoulData data, long now) {
        }

        /** Whether it is only being gathered yet, and goes out, if at all, as the key comes up. */
        default boolean gathers() {
            return false;
        }

        /**
         * What a blast leaves of it, null for nothing: itself, unless the blast met ({@link Cloud#blownBy}) the box that
         * it must pass through to scatter this, or, of an art in two places, one of theirs.
         */
        @Nullable
        default Cast blown(Player wielder, Predicate<AABB> met) {
            return this;
        }

        /** The release key goes down in Bankai with it out: true if that did something with it. */
        default boolean again(ServerLevel level, Player wielder, SoulData data, long now) {
            return false;
        }

        /** What its wielder is told when one does. */
        default String scattered() {
            return "message.bleach.art.scattered";
        }

        /** It is over, by itself or cut short: what stands in the world only for it goes. */
        default void ended() {
        }

        /** Whether the key rests for a while after it, however it ended: not if this art's wait ran from the press. */
        default boolean rests() {
            return true;
        }
    }
}
