package io.github.masteryoga1.bleach.festival;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/**
 * What a festival's rocket bursts into: balls, falling gold, and pictures drawn in stars, each in two colours. A picture is
 * given as rows from the top, a letter for a star: {@code #} in the first colour, {@code o} in the second. Sent and saved by
 * name, and by its place, so append only.
 */
public enum Firework implements StringRepresentable {
    /** A great round flower whose every star draws a tail of gold behind it. */
    CHRYSANTHEMUM(0xFFC24A, 0xFF6A3C),
    /** A ball in a ball. */
    PEONY(0xFF4A7C, 0x7CE0FF),
    /** Gold that hangs in the air and comes down like a willow's twigs. */
    WILLOW(0xFFD88A, 0xC8782A),
    /** A ball with a ring about it. */
    SATURN(0x8CF0B4, 0xFFE07A),
    /** A few thick arms that bend over. */
    PALM(0xFFB03C, 0x5CE06A),
    /** One after another, a whole meadow of small ones. */
    MEADOW(0xFF8AD0, 0xFFF08A),
    /** Stars that go out with a rattle, in white. */
    CRACKLE(0xFFF4D0, 0xB8D8FF),
    /** A Hollow's mask. */
    HOLLOW_MASK(0xF4F4FF, 0xFF3A30,
            "...#########...",
            "..###########..",
            ".####.....####.",
            ".###..#.#..###.",
            "##...........##",
            "##.ooo...ooo.##",
            "##.ooo...ooo.##",
            "###....#....###",
            ".##...###...##.",
            ".###.......###.",
            "..#.#######.#..",
            "..#.#.#.#.#.#..",
            "..###########..",
            "....#######...."),
    /** A Hell Butterfly. */
    BUTTERFLY(0xC07CFF, 0xFF7AC8,
            ".##.........##.",
            "####..#.#..####",
            "##o##..#..##o##",
            "##oo##.#.##oo##",
            ".##oo##.##oo##.",
            "..###oo#oo###..",
            "....###.###....",
            "...##oo#oo##...",
            "..##oo###oo##..",
            "..##o##.##o##..",
            "...###...###..."),
    HEART(0xFF4A6A, 0xFFB0C0,
            "..###...###..",
            ".##o##.##o##.",
            "##ooo###ooo##",
            "#ooo..o..ooo#",
            "##o.......o##",
            ".##o.....o##.",
            "..##o...o##..",
            "...##o.o##...",
            "....##o##....",
            ".....###.....",
            "......#......"),
    STAR(0xFFE45A, 0xFFA83C,
            ".......#.......",
            "......###......",
            "......#o#......",
            ".....##o##.....",
            "#######o#######",
            ".##ooo.o.ooo##.",
            "..##o.....o##..",
            "...##.....##...",
            "...#o.....o#...",
            "..##o..o..o##..",
            "..#oo#####oo#..",
            ".##o##...##o##.",
            ".###.......###."),
    /** The crescent of a Getsuga Tenshō. */
    CRESCENT(0x5CB8FF, 0xE8F8FF,
            "....####.......",
            "......####.....",
            "........#o##...",
            ".........#o##..",
            "..........#o##.",
            "..........#oo#.",
            "...........#o##",
            "...........#o##",
            "..........#oo#.",
            "..........#o##.",
            ".........#o##..",
            "........#o##...",
            "......####.....",
            "....####......."),
    /** A cat that looks pleased. */
    CAT(0xFFB45A, 0xFF8AB0,
            "##.........##",
            "#o#.......#o#",
            "#oo#######oo#",
            "#...........#",
            "#..##...##..#",
            "#..##...##..#",
            "#...........#",
            "#.....o.....#",
            "#...#.#.#...#",
            ".#...#.#...#.",
            "..#########..");

    public static final Codec<Firework> CODEC = StringRepresentable.fromEnum(Firework::values);
    public static final StreamCodec<ByteBuf, Firework> STREAM_CODEC = ByteBufCodecs.idMapper(Firework::of, Firework::ordinal);

    private final int colour, second;
    private final List<String> picture;

    Firework(int colour, int second, String... picture) {
        this.colour = colour;
        this.second = second;
        this.picture = List.of(picture);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int colour() {
        return colour;
    }

    public int second() {
        return second;
    }

    /** Its rows from the top, or none for one that is no picture. */
    public List<String> picture() {
        return picture;
    }

    /** What it is called. */
    public MutableComponent title() {
        return Component.translatable("firework.bleach." + getSerializedName());
    }

    /** The one of this number, or the nearest to it there is. */
    public static Firework of(int number) {
        return values()[Mth.clamp(number, 0, values().length - 1)];
    }
}
