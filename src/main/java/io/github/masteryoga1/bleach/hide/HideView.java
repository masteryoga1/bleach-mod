package io.github.masteryoga1.bleach.hide;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.VarLong;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * How a game of hide-and-seek stands for one who is in it, which is all its side is told.
 *
 * @param ends    the game time this part of it ends at
 * @param hidden  how many are still hidden, of so many
 * @param breath  how long one that hides can still hold its power in, in steps up to {@link #BREATH}
 * @param loud    how well one that hides is felt now
 * @param readyAt the game time it can feel for the others again at
 * @param pulseAt the game time at which a seeker feels for all of them, or 0 if none is about to
 * @param heat    what a seeker felt last of how near the nearest is
 */
public record HideView(HidePlace place, Part part, long ends, Role role, int hidden, int hiders, int breath, Loud loud, long readyAt, long pulseAt, Heat heat) {
    /** The parts of a game: who comes may still come, all hide while one counts, that one seeks them, and it is over. */
    public enum Part {
        WAIT, HIDE, SEEK, OVER
    }

    /** What one is in it: one who was found helps to find the others. */
    public enum Role {
        HIDER, SEEKER, HELPER;

        public boolean seeks() {
            return this != HIDER;
        }
    }

    /** How loud the power of one that hides is: held in, at rest, as it walks, and as it runs or is out of breath. */
    public enum Loud {
        HELD, STILL, WALKS, LOUD
    }

    /** How near to one that hides a seeker is. */
    public enum Heat {
        NONE, COLD, WARM, HOT
    }

    /** All the breath there is. */
    public static final int BREATH = 20;

    public static final StreamCodec<ByteBuf, HideView> STREAM_CODEC = StreamCodec.of((buffer, view) -> {
        HidePlace.STREAM_CODEC.encode(buffer, view.place);
        buffer.writeByte(view.part.ordinal());
        VarLong.write(buffer, view.ends);
        buffer.writeByte(view.role.ordinal());
        VarInt.write(buffer, view.hidden);
        VarInt.write(buffer, view.hiders);
        buffer.writeByte(view.breath);
        buffer.writeByte(view.loud.ordinal());
        VarLong.write(buffer, view.readyAt);
        VarLong.write(buffer, view.pulseAt);
        buffer.writeByte(view.heat.ordinal());
    }, buffer -> new HideView(HidePlace.STREAM_CODEC.decode(buffer), one(buffer, Part.values()), VarLong.read(buffer), one(buffer, Role.values()), VarInt.read(buffer), VarInt.read(buffer),
            buffer.readByte(), one(buffer, Loud.values()), VarLong.read(buffer), VarLong.read(buffer), one(buffer, Heat.values())));

    private static <E> E one(ByteBuf buffer, E[] of) {
        return of[Mth.clamp(buffer.readByte(), 0, of.length - 1)];
    }

    /** Whether it is one that hides and has not been found. */
    public boolean hides() {
        return !role.seeks() && (part == Part.HIDE || part == Part.SEEK);
    }

    /** Whether it counts at the den and sees nothing. */
    public boolean counts() {
        return role.seeks() && part == Part.HIDE;
    }
}
