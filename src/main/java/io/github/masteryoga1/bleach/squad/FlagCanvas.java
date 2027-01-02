package io.github.masteryoga1.bleach.squad;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;

/** A flag while it is painted: what each tool of the paint page does to its dots. Knows nothing of a screen or a player. */
public final class FlagCanvas {
    private static final int WIDE = SquadFlag.WIDE, HIGH = SquadFlag.HIGH;
    /** Colours that stand out on the others, and the others. */
    private static final DyeColor[] LIGHT = {DyeColor.WHITE, DyeColor.YELLOW, DyeColor.LIGHT_BLUE, DyeColor.LIME, DyeColor.PINK, DyeColor.ORANGE},
            DARK = {DyeColor.BLUE, DyeColor.PURPLE, DyeColor.RED, DyeColor.GREEN, DyeColor.BLACK, DyeColor.CYAN, DyeColor.BROWN};

    private byte[] dots;

    public FlagCanvas(SquadFlag flag) {
        dots = flag.dots();
    }

    /** What is painted so far. */
    public SquadFlag flag() {
        return SquadFlag.ofDots(dots);
    }

    public int dye(int x, int y) {
        return dots[y * WIDE + x];
    }

    private void dot(int x, int y, int dye) {
        if (x >= 0 && x < WIDE && y >= 0 && y < HIGH) {
            dots[y * WIDE + x] = (byte) dye;
        }
    }

    /** A dab of a brush this wide, and with the mirror on, its like on the other half. */
    private void dab(int x, int y, int size, int dye, boolean mirror) {
        for (int each = 0; each < size * size; each++) {
            int across = x - (size - 1) / 2 + each % size, down = y - (size - 1) / 2 + each / size;
            dot(across, down, dye);
            if (mirror) {
                dot(WIDE - 1 - across, down, dye);
            }
        }
    }

    /** Paints from one dot to another without a gap, as a hand that moves faster than the page is drawn. */
    public void line(int fromX, int fromY, int toX, int toY, int size, int dye, boolean mirror) {
        int steps = Math.max(1, Math.max(Math.abs(toX - fromX), Math.abs(toY - fromY)));
        for (int step = 0; step <= steps; step++) {
            dab(Math.round(fromX + (toX - fromX) * step / (float) steps), Math.round(fromY + (toY - fromY) * step / (float) steps), size, dye, mirror);
        }
    }

    /** Pours a colour on this dot, which runs over all of the same colour that hang together with it; with the mirror on, on the other half as well. */
    public void fill(int x, int y, int dye, boolean mirror) {
        pour(x, y, dye);
        if (mirror) {
            pour(WIDE - 1 - x, y, dye);
        }
    }

    private void pour(int x, int y, int dye) {
        int from = dye(x, y);
        if (from == dye) {
            return;
        }
        Deque<Integer> next = new ArrayDeque<>();
        next.add(y * WIDE + x);
        while (!next.isEmpty()) {
            int at = next.poll(), across = at % WIDE, down = at / WIDE;
            if (dots[at] != from) {
                continue;
            }
            dots[at] = (byte) dye;
            if (across > 0) {
                next.add(at - 1);
            }
            if (across < WIDE - 1) {
                next.add(at + 1);
            }
            if (down > 0) {
                next.add(at - WIDE);
            }
            if (down < HIGH - 1) {
                next.add(at + WIDE);
            }
        }
    }

    /** The whole flag anew, in two colours. */
    public void pattern(FlagPattern pattern, int ground, int ink) {
        for (int at = 0; at < dots.length; at++) {
            dots[at] = (byte) (pattern.inked(at % WIDE, at / WIDE) ? ink : ground);
        }
    }

    /** Puts a picture on it, its middle on this dot; what of it lies beside the flag is not there. */
    public void stamp(FlagStamp.Shape shape, int x, int y, int dye) {
        int left = x - shape.wide() / 2, top = y - shape.high() / 2;
        for (int down = 0; down < shape.high(); down++) {
            for (int across = 0; across < shape.wide(); across++) {
                if (shape.inked(across, down)) {
                    dot(left + across, top + down, dye);
                }
            }
        }
    }

    /** All of it by chance ({@link SquadFlag#surprise}). */
    public FlagCanvas surprise(RandomSource random) {
        boolean night = random.nextBoolean();
        DyeColor[] grounds = night ? DARK : LIGHT, inks = night ? LIGHT : DARK;
        int ground = random.nextInt(grounds.length), other = (ground + 1 + random.nextInt(grounds.length - 1)) % grounds.length;
        pattern(FlagPattern.values()[random.nextInt(FlagPattern.values().length)], grounds[ground].getId(), grounds[other].getId());
        stamp(FlagStamp.values()[random.nextInt(FlagStamp.values().length)].shape(), WIDE / 2, HIGH / 2, inks[random.nextInt(inks.length)].getId());
        return this;
    }

    /** As it is now, to go back to. */
    public byte[] copy() {
        return dots.clone();
    }

    /** Back to what it was then. */
    public void back(byte[] then) {
        dots = then.clone();
    }
}
