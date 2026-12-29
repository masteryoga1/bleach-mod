package io.github.masteryoga1.bleach.world;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

/**
 * The Schatten Bereich's plan: the hidden city of the Quincy in Seireitei's shadow, a round of streets on a grid within a
 * wall, ringed by mountains of ice, with four avenues from the four Gates of the Sun to the precinct of the palace in its
 * middle. It is the same in every world. x and z are blocks from the centre column, north is -z, and a height is the y a
 * soul stands at, one above the top block.
 */
public final class SchattenPlan {
    /** The city's level ground. */
    public static final int GROUND_Y = 72;
    /** The wall's inner face, as a radius, how thick it is, and the y of the walk on its top. */
    public static final int RADIUS = 384, WALL_THICKNESS = 8, WALL_OUTER_RADIUS = RADIUS + WALL_THICKNESS, WALL_TOP_Y = 98;
    /** The wall's round towers, evenly set so that none stands on an avenue, each with this radius. */
    public static final int WALL_TOWERS = 24, WALL_TOWER_RADIUS = 7;
    /** A plot's side, streets and all, two chunks; how many of its columns at each edge are street; and what is left. */
    public static final int PLOT = 32, STREET = 3, LOT = PLOT - 2 * STREET;
    /** An avenue's columns to each side of its axis, the last of them its kerb. */
    public static final int AVENUE_HALF_WIDTH = 6;
    /** The palace's precinct: every column nearer both axes than this, kept for it. */
    public static final int PRECINCT = 128;
    /** How far out a Gate of the Sun's sheet stands, and half the way it fills across and its height at the middle. */
    public static final int GATE_RADIUS = 386, GATE_HALF_WIDTH = 5, GATE_HEIGHT = 15;
    /** The paved court before each gate: this far to each side of the axis, and in from the wall. */
    public static final int COURT_HALF_WIDTH = 20, COURT_DEPTH = 32;
    /** How far out on an avenue a soul comes in, and how many columns on it is tried again if that will not hold it. */
    public static final int LANDING_RADIUS = 356, LANDING_STEP = 4, LANDINGS = 8;
    /** Between lamps along an avenue. */
    public static final int LAMP_PITCH = 16;

    /** What lies on a column of the city's ground. */
    public enum Ground { NONE, SNOW, STREET, AVENUE, KERB }

    /** What a plot is built with, and how often against the others. */
    public enum Kind {
        HOUSES(44), TOWER(17), HALL(8), BARRACKS(9), FOUNTAIN(7), GARDEN(9), MONUMENT(6);

        private final int weight;

        Kind(int weight) {
            this.weight = weight;
        }

        private static Kind drawn(RandomSource random) {
            int total = 0;
            for (Kind kind : values()) {
                total += kind.weight;
            }
            int left = random.nextInt(total);
            for (Kind kind : values()) {
                left -= kind.weight;
                if (left < 0) {
                    return kind;
                }
            }
            throw new IllegalStateException("No kind of plot drawn");
        }
    }

    /** A built plot, its place on the grid counted in plots from the centre: what stands on it, and how it is turned. */
    public record Plot(int i, int j, Kind kind, Rotation rotation) {
        /** Its own chance, the same however often it is asked, so that each of its chunks draws the same of it. */
        public RandomSource random() {
            return RandomSource.create(Mth.getSeed(i, 91, j));
        }

        /** The north-west corner of its lot, inside its streets. */
        public int lotX() {
            return i * PLOT + STREET;
        }

        public int lotZ() {
            return j * PLOT + STREET;
        }
    }

    private SchattenPlan() {
    }

    /** The plot at this place on the grid, or null where none is built: in the precinct, or too near the wall. */
    @Nullable
    public static Plot plot(int i, int j) {
        int half = PRECINCT / PLOT;
        if (i >= -half && i < half && j >= -half && j < half) {
            return null;
        }
        double farX = Math.max(Math.abs(i * PLOT), Math.abs((i + 1) * PLOT)), farZ = Math.max(Math.abs(j * PLOT), Math.abs((j + 1) * PLOT));
        if (Math.hypot(farX, farZ) > RADIUS - 8) {
            return null;
        }
        RandomSource random = RandomSource.create(Mth.getSeed(i, 17, j));
        // The first draws of seeds so alike are alike.
        random.nextInt();
        Kind kind = Kind.drawn(random);
        Rotation rotation = Rotation.getRandom(random);
        // On an avenue it faces the avenue. A lot's front is its south side, unturned.
        if (i == 0 || i == -1) {
            rotation = i == 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
        } else if (j == 0 || j == -1) {
            rotation = j == 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
        }
        return new Plot(i, j, kind, rotation);
    }

    /** What lies on this column of the city's ground. */
    public static Ground ground(int x, int z) {
        double radius = SeireiteiPlan.radius(x, z), axis = SeireiteiPlan.axisDistance(x, z);
        if (radius >= RADIUS) {
            return Ground.NONE;
        }
        if (axis < AVENUE_HALF_WIDTH) {
            return axis > AVENUE_HALF_WIDTH - 1 ? Ground.KERB : Ground.AVENUE;
        }
        if (inCourt(x, z) || radius >= RADIUS - STREET * 2) {
            return Ground.STREET;
        }
        if (inPrecinct(x, z)) {
            return Ground.SNOW;
        }
        return lane(x) || lane(z) ? Ground.STREET : Ground.SNOW;
    }

    private static boolean lane(int along) {
        int in = Math.floorMod(along, PLOT);
        return in < STREET || in >= PLOT - STREET;
    }

    /** Whether this column lies in the palace's precinct. */
    public static boolean inPrecinct(int x, int z) {
        return Math.max(Math.abs(x + 0.5), Math.abs(z + 0.5)) < PRECINCT;
    }

    /** Whether this column lies in the paved court before a gate. */
    public static boolean inCourt(int x, int z) {
        return SeireiteiPlan.axisDistance(x, z) < COURT_HALF_WIDTH
                && Math.max(Math.abs(x + 0.5), Math.abs(z + 0.5)) > RADIUS - COURT_DEPTH;
    }

    /** Whether a lamp stands on this column: at two corners of each lot, and in rows down the avenues. */
    public static boolean lamp(int x, int z) {
        if (SeireiteiPlan.radius(x, z) >= RADIUS - 10 || inPrecinct(x, z)) {
            return false;
        }
        double axis = SeireiteiPlan.axisDistance(x, z);
        if (axis > AVENUE_HALF_WIDTH && axis < AVENUE_HALF_WIDTH + 1) {
            int along = Math.abs(x + 0.5) < Math.abs(z + 0.5) ? z : x;
            return Math.floorMod(along, LAMP_PITCH) == LAMP_PITCH / 2;
        }
        int inX = Math.floorMod(x, PLOT), inZ = Math.floorMod(z, PLOT);
        return axis > AVENUE_HALF_WIDTH + 1 && !inCourt(x, z)
                && (inX == STREET && inZ == STREET || inX == PLOT - STREET - 1 && inZ == PLOT - STREET - 1);
    }

    /** Half the way the opening of a Gate of the Sun is wide so far over its sill: a pointed arch. 0 over its top. */
    public static int gateHalfWidth(int up) {
        if (up < 0 || up >= GATE_HEIGHT) {
            return 0;
        }
        int narrowed = Math.max(0, up - (GATE_HEIGHT - 7));
        return Math.max(1, GATE_HALF_WIDTH - (narrowed + 1) / 2 - Math.max(0, narrowed - 5));
    }

    /** The gate that a soul from this x and z comes in by: the one its bearing from the centre lies nearest. */
    public static Direction gate(double x, double z) {
        return x == 0.0 && z == 0.0 ? Direction.SOUTH : Direction.getNearest(x, 0.0, z);
    }

    /** Where a soul stands that comes in by this gate, on its avenue, with the gate behind it; the {@code n}th try. */
    public static Vec3 landing(Direction gate, int n) {
        int out = LANDING_RADIUS - n * LANDING_STEP;
        return new Vec3(gate.getStepX() * out + 0.5, GROUND_Y, gate.getStepZ() * out + 0.5);
    }
}
