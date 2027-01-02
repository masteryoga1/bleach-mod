package io.github.masteryoga1.bleach.squad;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.stream.IntStream;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;

/**
 * What is painted on a squad's flag: 32 by 20 dots, each in one of the sixteen dyes' colours. It never changes; who paints does so on a
 * {@link FlagCanvas}. Kept and sent as 320 bytes, two dots in each, and any bytes at all make a flag, so that whatever a player's game sends may be shown.
 */
public final class SquadFlag {
    public static final int WIDE = 32, HIGH = 20, DOTS = WIDE * HIGH, BYTES = DOTS / 2;
    /** White cloth, for what has no flag of its own (any more). */
    public static final SquadFlag PLAIN = new SquadFlag(new byte[BYTES]);

    public static final Codec<SquadFlag> CODEC = Codec.BYTE_BUFFER.xmap(read -> {
        byte[] bytes = new byte[read.remaining()];
        read.slice().get(bytes);
        return of(bytes);
    }, flag -> ByteBuffer.wrap(flag.bytes.clone()));
    public static final StreamCodec<ByteBuf, SquadFlag> STREAM_CODEC = StreamCodec.of((buffer, flag) -> buffer.writeBytes(flag.bytes), buffer -> {
        byte[] bytes = new byte[BYTES];
        buffer.readBytes(bytes);
        return new SquadFlag(bytes);
    });

    private final byte[] bytes;

    private SquadFlag(byte[] bytes) {
        this.bytes = bytes;
    }

    /** The flag these bytes are; white where there are too few of them. */
    public static SquadFlag of(byte[] bytes) {
        return new SquadFlag(Arrays.copyOf(bytes, BYTES));
    }

    /** One made by chance: two colours that go together in some pattern, and on it a picture that stands out from both. */
    public static SquadFlag surprise(RandomSource random) {
        return new FlagCanvas(PLAIN).surprise(random).flag();
    }

    /** Which dye this dot has, from the left and from the top. */
    public int dye(int x, int y) {
        int at = y * WIDE + x;
        return bytes[at / 2] >> (at % 2 * 4) & 15;
    }

    /** The colour of this dot, without its opacity. */
    public int colour(int x, int y) {
        return colour(dye(x, y));
    }

    /** The colour of this dye, without its opacity. */
    public static int colour(int dye) {
        return DyeColor.byId(dye).getTextureDiffuseColor() & 0xFFFFFF;
    }

    /** The colours most of it has, the most of all first, no more than this many: for what flies about when its squad cheers. */
    public int[] colours(int most) {
        int[] count = new int[16];
        for (int at = 0; at < DOTS; at++) {
            count[dye(at % WIDE, at / WIDE)]++;
        }
        return IntStream.range(0, 16).filter(dye -> count[dye] > 0).boxed().sorted((one, other) -> count[other] - count[one]).limit(most)
                .mapToInt(SquadFlag::colour).toArray();
    }

    /** All its dots, one to a byte. */
    byte[] dots() {
        byte[] dots = new byte[DOTS];
        for (int at = 0; at < DOTS; at++) {
            dots[at] = (byte) dye(at % WIDE, at / WIDE);
        }
        return dots;
    }

    /** The flag of these dots, one to a byte. */
    static SquadFlag ofDots(byte[] dots) {
        byte[] bytes = new byte[BYTES];
        for (int at = 0; at < DOTS; at++) {
            bytes[at / 2] |= (byte) ((dots[at] & 15) << at % 2 * 4);
        }
        return new SquadFlag(bytes);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SquadFlag flag && Arrays.equals(bytes, flag.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "SquadFlag[" + Integer.toHexString(hashCode()) + "]";
    }
}
