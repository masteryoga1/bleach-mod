package io.github.masteryoga1.bleach.squad;

/** Ways to divide a flag between two colours, to begin it with. */
public enum FlagPattern {
    PLAIN((x, y) -> false),
    HALVES((x, y) -> y >= 10),
    SIDES((x, y) -> x >= 16),
    SLANT((x, y) -> x * 20 + y * 32 >= 640),
    BANDS((x, y) -> y / 4 % 2 == 1),
    PILLARS((x, y) -> x / 4 % 2 == 1),
    MIDDLE((x, y) -> x >= 8 && x < 24),
    CROSS((x, y) -> x >= 14 && x < 18 || y >= 8 && y < 12),
    CHECKS((x, y) -> (x / 4 + y / 4) % 2 == 1),
    FRAME((x, y) -> x < 2 || x >= 30 || y < 2 || y >= 18),
    SUN((x, y) -> round(x, y) < 8.6),
    RING((x, y) -> round(x, y) > 9.4),
    DIAMOND((x, y) -> Math.abs(2 * x - 31) * 20 + Math.abs(2 * y - 19) * 32 < 620),
    RAYS((x, y) -> Math.floorMod((int) Math.floor(Math.atan2(y - 9.5, x - 15.5) * 8.0 / Math.PI), 2) == 1),
    WAVES((x, y) -> Math.floorMod(y + (int) Math.round(1.6 * Math.sin(x * Math.PI / 8.0)), 8) >= 4),
    SPOTS((x, y) -> Math.pow(x % 8 - 3.5, 2.0) + Math.pow((y + 20 - x / 8 % 2 * 5) % 10 - 4.5, 2.0) < 5.0);

    private interface Ink {
        boolean at(int x, int y);
    }

    private final Ink ink;

    FlagPattern(Ink ink) {
        this.ink = ink;
    }

    /** Whether this dot of a flag has the second colour. */
    public boolean inked(int x, int y) {
        return ink.at(x, y);
    }

    /** How far this dot is from the flag's middle. */
    private static double round(int x, int y) {
        return Math.hypot(x - 15.5, y - 9.5);
    }
}
