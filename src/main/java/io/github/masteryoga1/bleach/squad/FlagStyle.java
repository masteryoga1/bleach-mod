package io.github.masteryoga1.bleach.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * What a squad has chosen of the pretty things it won for its flag ({@link SquadPrize}).
 *
 * @param cut   how its free end is cut
 * @param top   what is on top of the pole
 * @param gold  whether it has a gold edge
 * @param glows whether it shines in the dark
 */
public record FlagStyle(Cut cut, Top top, boolean gold, boolean glows) {
    /** How the end of the cloth is cut. */
    public enum Cut implements StringRepresentable {
        STRAIGHT("straight", null), TAIL("tail", SquadPrize.TAIL), TEETH("teeth", SquadPrize.TEETH);

        static final Codec<Cut> CODEC = StringRepresentable.fromEnum(Cut::values);
        static final StreamCodec<ByteBuf, Cut> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Cut::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Cut::ordinal);
        private final String name;
        @Nullable
        private final SquadPrize prize;

        Cut(String name, @Nullable SquadPrize prize) {
            this.name = name;
            this.prize = prize;
        }

        /** Whether this dot of the flag is there. */
        public boolean has(int x, int y) {
            if (x < 0 || x >= SquadFlag.WIDE || y < 0 || y >= SquadFlag.HIGH) {
                return false;
            }
            return switch (this) {
                case STRAIGHT -> true;
                // A notch, deepest in the middle.
                case TAIL -> x < SquadFlag.WIDE - 10 + Math.abs(2 * y - SquadFlag.HIGH + 1) / 2;
                // Five points of four dots each.
                case TEETH -> x < SquadFlag.WIDE - 4 + new int[] {1, 3, 3, 1}[y % 4] + (y % 4 == 1 || y % 4 == 2 ? 1 : 0);
            };
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** What is on top of the pole. */
    public enum Top implements StringRepresentable {
        BALL("ball", null), STAR("star", SquadPrize.STAR, "...#...", "..###..", "#######", ".#####.", "..###..", ".##.##.", ".#...#."),
        MOON("moon", SquadPrize.MOON, "..###.", ".##...", "##....", "##....", "##....", ".##...", "..###."), CROWN("crown", SquadPrize.CROWN, "#..#..#", "##.#.##", "#######", "#######", ".#####.");

        static final Codec<Top> CODEC = StringRepresentable.fromEnum(Top::values);
        static final StreamCodec<ByteBuf, Top> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Top::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Top::ordinal);
        private final String name;
        @Nullable
        private final SquadPrize prize;
        private final String[] rows;

        Top(String name, @Nullable SquadPrize prize, String... rows) {
            this.name = name;
            this.prize = prize;
            this.rows = rows;
        }

        /** Its rows from above, a # for each dot of gold; none for the plain ball. */
        public String[] rows() {
            return rows;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final FlagStyle PLAIN = new FlagStyle(Cut.STRAIGHT, Top.BALL, false, false);
    public static final Codec<FlagStyle> CODEC = RecordCodecBuilder.create(instance -> instance.group(Cut.CODEC.lenientOptionalFieldOf("cut", Cut.STRAIGHT).forGetter(FlagStyle::cut),
            Top.CODEC.lenientOptionalFieldOf("top", Top.BALL).forGetter(FlagStyle::top), Codec.BOOL.lenientOptionalFieldOf("gold", false).forGetter(FlagStyle::gold),
            Codec.BOOL.lenientOptionalFieldOf("glows", false).forGetter(FlagStyle::glows)).apply(instance, FlagStyle::new));
    public static final StreamCodec<ByteBuf, FlagStyle> STREAM_CODEC = StreamCodec.composite(Cut.STREAM_CODEC, FlagStyle::cut, Top.STREAM_CODEC, FlagStyle::top, ByteBufCodecs.BOOL, FlagStyle::gold,
            ByteBufCodecs.BOOL, FlagStyle::glows, FlagStyle::new);

    /** Whether this is on the flag. (The cape is none of its things: each of the squad puts that on for itself.) */
    public boolean has(SquadPrize prize) {
        return switch (prize) {
            case GOLD -> gold;
            case GLOW -> glows;
            case CAPE -> false;
            default -> cut.prize == prize || top.prize == prize;
        };
    }

    /** The same with this put on, or taken off if it was on. */
    public FlagStyle with(SquadPrize prize) {
        boolean on = has(prize);
        return switch (prize) {
            case TAIL -> new FlagStyle(on ? Cut.STRAIGHT : Cut.TAIL, top, gold, glows);
            case TEETH -> new FlagStyle(on ? Cut.STRAIGHT : Cut.TEETH, top, gold, glows);
            case STAR -> new FlagStyle(cut, on ? Top.BALL : Top.STAR, gold, glows);
            case MOON -> new FlagStyle(cut, on ? Top.BALL : Top.MOON, gold, glows);
            case CROWN -> new FlagStyle(cut, on ? Top.BALL : Top.CROWN, gold, glows);
            case GOLD -> new FlagStyle(cut, top, !gold, glows);
            case GLOW -> new FlagStyle(cut, top, gold, !glows);
            case CAPE -> this;
        };
    }

    /** What of it a squad with so many stars may have. */
    public FlagStyle allowed(int stars) {
        return new FlagStyle(cut.prize == null || cut.prize.isOpen(stars) ? cut : Cut.STRAIGHT, top.prize == null || top.prize.isOpen(stars) ? top : Top.BALL, gold && SquadPrize.GOLD.isOpen(stars),
                glows && SquadPrize.GLOW.isOpen(stars));
    }
}
