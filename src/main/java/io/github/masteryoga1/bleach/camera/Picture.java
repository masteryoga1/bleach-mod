package io.github.masteryoga1.bleach.camera;

/**
 * A picture as it is looked at: lying or standing, and its points, each 0xRRGGBB, row by row from the top. All are of one size, so that a picture's file, and
 * what one takes on a screen, can't grow.
 */
public record Picture(boolean tall, int[] points) {
    /** The longer and the shorter side, in points. */
    public static final int LONG = 320, SHORT = 240;

    public Picture {
        if (points.length != LONG * SHORT) {
            throw new IllegalArgumentException("A picture of " + points.length + " points");
        }
    }

    public static int width(boolean tall) {
        return tall ? SHORT : LONG;
    }

    public static int height(boolean tall) {
        return tall ? LONG : SHORT;
    }

    public int width() {
        return width(tall);
    }

    public int height() {
        return height(tall);
    }
}
