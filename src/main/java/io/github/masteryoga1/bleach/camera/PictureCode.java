package io.github.masteryoga1.bleach.camera;

import java.util.Arrays;
import java.util.Optional;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A {@link Picture} as few bytes, as it is sent and kept. It is done as a photograph's file does it: brightness and, at half the size, two colours, in squares
 * of eight by eight points, each told as waves, and the finer the wave the more roughly. Written here rather than left to a library, as what is read comes from other
 * players: whatever the bytes, this gives a picture of the one size there is, or none, and nothing of it runs outside Java.
 *
 * <p>The bytes: the version, whether it stands, how roughly it is told, and then, packed, one byte for each wave of each square.
 */
public final class PictureCode {
    /** No picture is longer, so that it goes to the server in one piece, and so much is the most one takes up of a world. */
    public static final int MOST_BYTES = 24_000;
    private static final int VERSION = 1, HEAD = 3, SIDE = 8, SQUARE = SIDE * SIDE;
    /** All waves: as many as points for the brightness, and a quarter of that for each of the two colours. */
    private static final int WAVES = Picture.LONG * Picture.SHORT * 3 / 2;
    /** How roughly a picture is told at first, as its table times this over {@link #WHOLE}; and at most. */
    private static final int FINE = 8, WHOLE = 16, ROUGHEST = 127;
    /** A wave is at least told this roughly, and the square's own brightness, or a byte would not hold it. */
    private static final int LEAST = 8, LEAST_FLAT = 16;
    /** How roughly each wave is told of the brightness, and of the colours: the tables all photographs started with. */
    private static final int[] LIGHT = {
            16, 11, 10, 16, 24, 40, 51, 61, 12, 12, 14, 19, 26, 58, 60, 55, 14, 13, 16, 24, 40, 57, 69, 56, 14, 17, 22, 29, 51, 87, 80, 62,
            18, 22, 37, 56, 68, 109, 103, 77, 24, 35, 55, 64, 81, 104, 113, 92, 49, 64, 78, 87, 103, 121, 120, 101, 72, 92, 95, 98, 112, 100, 103, 99};
    private static final int[] COLOUR = new int[SQUARE];
    /** The places in a square from the longest waves to the shortest, so that the many that are nothing stand together. */
    private static final int[] ORDER = new int[SQUARE];
    /** WAVE[k][n]: how high the wave k stands at the point n. */
    private static final float[][] WAVE = new float[SIDE][SIDE];

    static {
        Arrays.fill(COLOUR, 99);
        int[][] corner = {{17, 18, 24, 47}, {18, 21, 26, 66}, {24, 26, 56, 99}, {47, 66, 99, 99}};
        for (int row = 0; row < corner.length; row++) {
            System.arraycopy(corner[row], 0, COLOUR, row * SIDE, corner[row].length);
        }
        int next = 0;
        for (int sum = 0; sum < 2 * SIDE - 1; sum++) {
            for (int step = Math.max(0, sum - SIDE + 1); step <= Math.min(sum, SIDE - 1); step++) {
                int row = sum % 2 == 0 ? sum - step : step;
                ORDER[next++] = row * SIDE + sum - row;
            }
        }
        for (int k = 0; k < SIDE; k++) {
            for (int n = 0; n < SIDE; n++) {
                WAVE[k][n] = (float) (Math.sqrt((k == 0 ? 1.0 : 2.0) / SIDE) * Math.cos((2 * n + 1) * k * Math.PI / (2 * SIDE)));
            }
        }
    }

    private PictureCode() {
    }

    /** The picture in no more than {@link #MOST_BYTES}: told as roughly as that takes. */
    public static byte[] write(Picture picture) {
        float[][] planes = planes(picture);
        for (int rough = FINE; ; rough = Math.min(ROUGHEST, rough + rough / 4)) {
            byte[] packed = pack(waves(planes, picture, rough));
            if (HEAD + packed.length <= MOST_BYTES || rough == ROUGHEST) {
                byte[] all = new byte[HEAD + packed.length];
                all[0] = VERSION;
                all[1] = (byte) (picture.tall() ? 1 : 0);
                all[2] = (byte) rough;
                System.arraycopy(packed, 0, all, HEAD, packed.length);
                return all;
            }
        }
    }

    /** Whether these bytes are a picture; asked of whatever a player sends before it is kept. */
    public static boolean isPicture(byte[] bytes) {
        return unpack(bytes).isPresent();
    }

    /** Whether these bytes, which are a picture, are one that stands. */
    public static boolean isTall(byte[] bytes) {
        return bytes[1] == 1;
    }

    /** The picture these bytes tell of, or none if they are no picture. */
    public static Optional<Picture> read(byte[] bytes) {
        return unpack(bytes).map(waves -> {
            boolean tall = isTall(bytes);
            int wide = Picture.width(tall), high = Picture.height(tall), light = wide * high, colour = light / 4;
            float[] bright = plane(waves, 0, wide, high, LIGHT, bytes[2]), blue = plane(waves, light, wide / 2, high / 2, COLOUR, bytes[2]),
                    red = plane(waves, light + colour, wide / 2, high / 2, COLOUR, bytes[2]);
            int[] points = new int[light];
            for (int y = 0; y < high; y++) {
                for (int x = 0; x < wide; x++) {
                    float l = bright[y * wide + x] + 128.0F, b = between(blue, wide / 2, high / 2, x, y), r = between(red, wide / 2, high / 2, x, y);
                    points[y * wide + x] = part(l + 1.402F * r) << 16 | part(l - 0.344136F * b - 0.714136F * r) << 8 | part(l + 1.772F * b);
                }
            }
            return new Picture(tall, points);
        });
    }

    private static int part(float value) {
        return Math.clamp(Math.round(value), 0, 255);
    }

    /** What a plane of half the size is at this point of the whole, going over smoothly from one of its points to the next. */
    private static float between(float[] plane, int wide, int high, int x, int y) {
        int left = Math.max(0, (x - 1) / 2), top = Math.max(0, (y - 1) / 2), right = Math.min(wide - 1, (x + 1) / 2), bottom = Math.min(high - 1, (y + 1) / 2);
        return (9.0F * plane[y / 2 * wide + x / 2] + 3.0F * plane[y / 2 * wide + (x % 2 == 0 ? left : right)] + 3.0F * plane[(y % 2 == 0 ? top : bottom) * wide + x / 2]
                + plane[(y % 2 == 0 ? top : bottom) * wide + (x % 2 == 0 ? left : right)]) / 16.0F;
    }

    /** Brightness about 0, and blue and red at half the size. */
    private static float[][] planes(Picture picture) {
        int wide = picture.width(), high = picture.height();
        float[] light = new float[wide * high], blue = new float[light.length / 4], red = new float[light.length / 4];
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                int point = picture.points()[y * wide + x], r = point >> 16 & 0xFF, g = point >> 8 & 0xFF, b = point & 0xFF, half = y / 2 * (wide / 2) + x / 2;
                light[y * wide + x] = 0.299F * r + 0.587F * g + 0.114F * b - 128.0F;
                blue[half] += (-0.168736F * r - 0.331264F * g + 0.5F * b) / 4.0F;
                red[half] += (0.5F * r - 0.418688F * g - 0.081312F * b) / 4.0F;
            }
        }
        return new float[][] {light, blue, red};
    }

    private static int step(int[] table, int place, int rough) {
        return Math.max(place == 0 ? LEAST_FLAT : LEAST, table[place] * rough / WHOLE);
    }

    private static byte[] waves(float[][] planes, Picture picture, int rough) {
        byte[] waves = new byte[WAVES];
        int at = 0;
        for (int which = 0; which < planes.length; which++) {
            int wide = which == 0 ? picture.width() : picture.width() / 2, high = which == 0 ? picture.height() : picture.height() / 2, last = 0;
            int[] table = which == 0 ? LIGHT : COLOUR;
            float[] square = new float[SQUARE];
            for (int top = 0; top < high; top += SIDE) {
                for (int left = 0; left < wide; left += SIDE) {
                    for (int row = 0; row < SIDE; row++) {
                        System.arraycopy(planes[which], (top + row) * wide + left, square, row * SIDE, SIDE);
                    }
                    turn(square, true);
                    for (int i = 0; i < SQUARE; i++) {
                        int place = ORDER[i], told = Math.round(square[place] / step(table, place, rough));
                        if (i == 0) {
                            // A square is mostly as bright as the one before.
                            int apart = Math.clamp(told - last, -127, 127);
                            last += apart;
                            told = apart;
                        }
                        waves[at++] = (byte) Math.clamp(told, -127, 127);
                    }
                }
            }
        }
        return waves;
    }

    private static float[] plane(byte[] waves, int from, int wide, int high, int[] table, int rough) {
        float[] plane = new float[wide * high], square = new float[SQUARE];
        int at = from, flat = 0;
        for (int top = 0; top < high; top += SIDE) {
            for (int left = 0; left < wide; left += SIDE) {
                for (int i = 0; i < SQUARE; i++) {
                    int told = waves[at++];
                    if (i == 0) {
                        // Honest ones stay within this; from others it must not run away.
                        flat = Math.clamp(flat + told, -128, 128);
                        told = flat;
                    }
                    square[ORDER[i]] = told * step(table, ORDER[i], rough);
                }
                turn(square, false);
                for (int row = 0; row < SIDE; row++) {
                    System.arraycopy(square, row * SIDE, plane, (top + row) * wide + left, SIDE);
                }
            }
        }
        return plane;
    }

    /** Points into waves, or back: along the rows, and then down the columns. */
    private static void turn(float[] square, boolean intoWaves) {
        float[] half = new float[SQUARE];
        for (int row = 0; row < SIDE; row++) {
            for (int to = 0; to < SIDE; to++) {
                float sum = 0.0F;
                for (int from = 0; from < SIDE; from++) {
                    sum += square[row * SIDE + from] * (intoWaves ? WAVE[to][from] : WAVE[from][to]);
                }
                half[row * SIDE + to] = sum;
            }
        }
        for (int column = 0; column < SIDE; column++) {
            for (int to = 0; to < SIDE; to++) {
                float sum = 0.0F;
                for (int from = 0; from < SIDE; from++) {
                    sum += half[from * SIDE + column] * (intoWaves ? WAVE[to][from] : WAVE[from][to]);
                }
                square[to * SIDE + column] = sum;
            }
        }
    }

    private static byte[] pack(byte[] waves) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        try {
            deflater.setInput(waves);
            deflater.finish();
            // What can't be made smaller grows by a little.
            byte[] packed = new byte[waves.length + waves.length / 100 + 64];
            return Arrays.copyOf(packed, deflater.deflate(packed));
        } finally {
            deflater.end();
        }
    }

    /** All the waves, if the bytes begin as they should and hold just as many as a picture has; no more than that is ever unpacked. */
    private static Optional<byte[]> unpack(byte[] bytes) {
        if (bytes.length <= HEAD || bytes.length > MOST_BYTES || bytes[0] != VERSION || bytes[1] < 0 || bytes[1] > 1 || bytes[2] < FINE) {
            return Optional.empty();
        }
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(bytes, HEAD, bytes.length - HEAD);
            byte[] waves = new byte[WAVES];
            int had = 0;
            while (had < WAVES) {
                int more = inflater.inflate(waves, had, WAVES - had);
                if (more == 0) {
                    return Optional.empty();
                }
                had += more;
            }
            // One more would be one too many; and nothing may hide behind the picture.
            boolean ends = inflater.inflate(new byte[1]) == 0 && inflater.finished() && inflater.getRemaining() == 0;
            return ends ? Optional.of(waves) : Optional.empty();
        } catch (DataFormatException broken) {
            return Optional.empty();
        } finally {
            inflater.end();
        }
    }
}
