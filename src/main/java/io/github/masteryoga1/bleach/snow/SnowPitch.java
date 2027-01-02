package io.github.masteryoga1.bleach.snow;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;

/**
 * Where snowballs are thrown, in the town's own terms: the football pitch by the river, with a fort of snow before each goal and low walls
 * between them. It looks the same from both sides, as either half is the other turned about its middle.
 */
public final class SnowPitch {
    /** The height one stands on, and how high the walls are: nobody jumps over one, whoever stands sees over it, and whoever crouches is hidden. */
    public static final double GRASS = -4.0, HIGH = 1.3;
    /** Its sides, a few steps behind the goals. */
    public static final double WEST = 16.3, EAST = 28.0, NORTH = 20.0, SOUTH = 48.0;
    /** Its middle. */
    public static final double X = 22.0, Z = 34.0;
    /** The front of the fort in the north, and of its walls. */
    private static final List<AABB> HALF = List.of(
            new AABB(19.0, GRASS, 27.0, 25.0, GRASS + HIGH, 27.9), new AABB(19.0, GRASS, 26.4, 19.8, GRASS + HIGH, 27.0), new AABB(24.2, GRASS, 26.4, 25.0, GRASS + HIGH, 27.0),
            new AABB(17.2, GRASS, 31.4, 19.4, GRASS + HIGH, 32.2), new AABB(24.9, GRASS, 29.9, 27.1, GRASS + HIGH, 30.7));
    /** All walls: those of the north and as many of the south, in the same order. */
    public static final List<AABB> WALLS = IntStream.range(0, HALF.size() * 2).mapToObj(wall -> wall < HALF.size() ? HALF.get(wall) : turned(HALF.get(wall - HALF.size()))).toList();
    public static final AABB ALL = new AABB(WEST, GRASS, 26.4, EAST, GRASS + HIGH, 2.0 * Z - 26.4);
    /** The posts of the goals, which are the town's. */
    private static final List<AABB> POSTS = List.of(new AABB(20.0, GRASS, 24.0, 21.0, GRASS + 3.0, 25.0), new AABB(24.0, GRASS, 24.0, 25.0, GRASS + 3.0, 25.0), new AABB(20.0, GRASS, 44.0, 21.0, GRASS + 3.0, 45.0),
            new AABB(24.0, GRASS, 44.0, 25.0, GRASS + 3.0, 45.0));

    /** A place on it where somebody of the computer's stands or passes. */
    public record Spot(double x, double z, boolean hidden) {
        /** The same on the other side. */
        private Spot turned() {
            return new Spot(2.0 * X - x, 2.0 * Z - z, hidden);
        }
    }

    /** The spots of the north, those behind a wall first. */
    private static final List<Spot> NORTHERN = List.of(new Spot(20.6, 26.2, true), new Spot(22.0, 26.2, true), new Spot(23.4, 26.2, true), new Spot(18.3, 30.6, true), new Spot(26.0, 29.1, true),
            new Spot(18.3, 25.5, false), new Spot(25.8, 25.5, false), new Spot(20.3, 29.6, false), new Spot(23.6, 29.0, false), new Spot(20.6, 32.6, false), new Spot(23.6, 31.8, false));
    /** All of them: as many in the south, in the same order. */
    public static final List<Spot> SPOTS = IntStream.range(0, NORTHERN.size() * 2).mapToObj(spot -> spot < NORTHERN.size() ? NORTHERN.get(spot) : NORTHERN.get(spot - NORTHERN.size()).turned()).toList();
    /** How much room somebody needs who walks past a wall. */
    private static final double ROOM = 0.36;
    private static final boolean[][] WAYS = ways();

    private SnowPitch() {
    }

    private static AABB turned(AABB wall) {
        return new AABB(2.0 * X - wall.maxX, wall.minY, 2.0 * Z - wall.maxZ, 2.0 * X - wall.minX, wall.maxY, 2.0 * Z - wall.minZ);
    }

    /** The spots of this half. */
    public static List<Integer> spots(boolean north) {
        return IntStream.range(north ? 0 : NORTHERN.size(), north ? NORTHERN.size() : SPOTS.size()).boxed().toList();
    }

    /** How far this place is out of it. */
    public static double out(double x, double z) {
        return Math.max(0.0, Math.max(Math.max(WEST - x, x - EAST), Math.max(NORTH - z, z - SOUTH)));
    }

    /** Whether one can walk straight from here to there. */
    public static boolean clear(double x0, double z0, double x1, double z1) {
        for (List<AABB> things : List.of(WALLS, POSTS)) {
            for (AABB thing : things) {
                if (meets(thing.minX - ROOM, thing.minZ - ROOM, thing.maxX + ROOM, thing.maxZ + ROOM, x0, z0, x1, z1)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether this line goes through this rectangle. */
    private static boolean meets(double west, double north, double east, double south, double x0, double z0, double x1, double z1) {
        double from = 0.0, to = 1.0, dx = x1 - x0, dz = z1 - z0;
        for (double[] side : new double[][] {{-dx, x0 - west}, {dx, east - x0}, {-dz, z0 - north}, {dz, south - z0}}) {
            if (side[0] == 0.0) {
                if (side[1] <= 0.0) {
                    return false;
                }
            } else if (side[0] < 0.0) {
                from = Math.max(from, side[1] / side[0]);
            } else {
                to = Math.min(to, side[1] / side[0]);
            }
        }
        return from < to;
    }

    private static boolean[][] ways() {
        boolean[][] ways = new boolean[SPOTS.size()][SPOTS.size()];
        for (int one = 0; one < ways.length; one++) {
            for (int other = 0; other < ways.length; other++) {
                ways[one][other] = one != other && clear(SPOTS.get(one).x(), SPOTS.get(one).z(), SPOTS.get(other).x(), SPOTS.get(other).z());
            }
        }
        return ways;
    }

    /** The way from a place to this spot past all walls, spot by spot; empty if there is none. */
    public static List<Vec2> way(double x, double z, int to) {
        int[] before = new int[SPOTS.size()];
        Arrays.fill(before, -2);
        Deque<Integer> next = new ArrayDeque<>();
        // The nearest first, so that it does not set out the wrong way.
        IntStream.range(0, before.length).filter(spot -> clear(x, z, SPOTS.get(spot).x(), SPOTS.get(spot).z())).boxed()
                .sorted((one, other) -> Double.compare(far(one, x, z) + far(one, SPOTS.get(to).x(), SPOTS.get(to).z()), far(other, x, z) + far(other, SPOTS.get(to).x(), SPOTS.get(to).z()))).forEach(spot -> {
                    before[spot] = -1;
                    next.add(spot);
                });
        while (!next.isEmpty() && before[to] == -2) {
            int spot = next.poll();
            for (int other = 0; other < before.length; other++) {
                if (WAYS[spot][other] && before[other] == -2) {
                    before[other] = spot;
                    next.add(other);
                }
            }
        }
        List<Vec2> way = new ArrayList<>();
        for (int spot = before[to] == -2 ? -1 : to; spot >= 0; spot = before[spot]) {
            way.add(new Vec2((float) SPOTS.get(spot).x(), (float) SPOTS.get(spot).z()));
        }
        Collections.reverse(way);
        return way;
    }

    private static double far(int spot, double x, double z) {
        return Math.hypot(SPOTS.get(spot).x() - x, SPOTS.get(spot).z() - z);
    }
}
