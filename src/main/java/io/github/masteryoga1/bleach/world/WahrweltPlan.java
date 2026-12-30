package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.world.SchattenPlan.Kind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

/**
 * Wahrwelt's plan: what Yhwach made of the Soul King Palace, one island in a dark sky, cut to the Quincy's five-pointed
 * star, with its castle in the middle and a district on each point. All of it is round about the world's middle, a corner
 * of four columns; its south point holds the way in and out. A height is the y a soul stands at.
 */
public final class WahrweltPlan {
    /** The island's level ground, and the height under which a soul has fallen off it. */
    public static final int GROUND_Y = 120, FALL_Y = 40;
    /** How far out the star's five points lie, and the notches between them; each point ends in a round bastion about this far out. */
    public static final int POINT = 128, NOTCH = 58, BASTION_OUT = 114, BASTION = 14;
    /** Half the width of the avenue to the gate, and of the roads to the other points' districts, which end so far out. */
    public static final int AVENUE = 5, ROAD = 3, ROAD_END = 62;
    /** The castle's lower drum: its outer wall, its inner side, and the height over the ground one stands at on its roof. */
    public static final int KEEP = 34, KEEP_INNER = 31, TERRACE = 28;
    /** Its upper drum on that roof, the throne hall's floor, and its top, where the spire begins. */
    public static final int UPPER = 25, UPPER_INNER = 22, THRONE = 52, UPPER_TOP = 80, SPIRE = 62;
    /** The way up winds outside the walls, so wide: from the north clockwise, by these angles in degrees, to a landing by the roof, then to the balcony before the throne hall. */
    public static final int WAY = 4, FIRST_FROM = 6, FIRST_TO = 106, FIRST_LANDING = 114, SECOND_FROM = 58,
            SECOND_TO = 170, BALCONY_TO = 192;
    /** Where the throne's dais begins, north of the middle, and how far each of its steps lies behind the last. */
    public static final int DAIS = 9, DAIS_STEP = 2, DAIS_STEPS = 3;
    /** How far south the Gate of the Sun stands, half the way it fills across, its height, and how far south a soul comes in. */
    public static final int GATE = 118, GATE_HALF_WIDTH = 5, GATE_HEIGHT = 13;
    public static final Vec3 LANDING = new Vec3(0.0, GROUND_Y, 104.0);

    /** What lies on a column of the island. */
    public enum Ground { NONE, WALL, RIM, LINE, PAVED, SNOW }

    /** A district's square of ground on one of the points: its north-west corner, what stands on it, and how it is turned. */
    public record District(int x, int z, Kind kind, Rotation rotation) {
        private static District on(int point, Kind kind, Rotation rotation) {
            double angle = Math.toRadians(72.0 * point);
            return new District((int) Math.round(Math.sin(angle) * 75.0) - SchattenPlan.LOT / 2, (int) Math.round(Math.cos(angle) * 75.0) - SchattenPlan.LOT / 2,
                    kind, rotation);
        }

        /** Its own chance, the same however often it is asked. */
        public RandomSource random() {
            return RandomSource.create(Mth.getSeed(x, 36, z));
        }

        public boolean holds(int column, int row) {
            return column >= x && column < x + SchattenPlan.LOT && row >= z && row < z + SchattenPlan.LOT;
        }
    }

    /**
     * A round room of the castle's, come into from the south: the height of its floor over the ground and of what is over it,
     * how far out it goes, and how far north of its middle, and up its dais, its knight stands.
     */
    public record Hall(int floor, int top, int reach, int back, int up) implements SilbernPlan.Home {
        @Override
        public ResourceKey<Level> world() {
            return BleachWorlds.WAHRWELT;
        }

        @Override
        public BlockPos middle() {
            return new BlockPos(0, GROUND_Y + floor, 0);
        }

        @Override
        public Direction door() {
            return Direction.SOUTH;
        }

        @Override
        public boolean holds(Vec3 place) {
            return Math.hypot(place.x, place.z) < reach && place.y > GROUND_Y + floor - 1 && place.y < GROUND_Y + top;
        }

        @Override
        public Vec3 post() {
            return new Vec3(0.0, GROUND_Y + floor + up, -back);
        }
    }

    /** The Hall of Scales, all of the castle's lower drum, where the emperor's right hand stands before the scales. */
    public static final Hall SCALES = new Hall(0, TERRACE - 2, KEEP_INNER, 20, 0);
    /** The throne hall on top of the castle, Yhwach's; and his seat there, on the lower half of its steps. */
    public static final Hall THRONE_HALL = new Hall(THRONE, UPPER_TOP - 2, UPPER_INNER, 15, DAIS_STEPS);
    public static final Vec3 SEAT = new Vec3(0.0, GROUND_Y + THRONE + DAIS_STEPS + 0.5, -16.1);

    /** The four districts, from the east point round by the north to the west; each looks towards the castle. */
    public static final List<District> DISTRICTS = List.of(District.on(1, Kind.BARRACKS, Rotation.CLOCKWISE_90),
            District.on(2, Kind.TOWER, Rotation.NONE), District.on(3, Kind.HALL, Rotation.NONE),
            District.on(4, Kind.HOUSES, Rotation.COUNTERCLOCKWISE_90));

    private WahrweltPlan() {
    }

    /** How far this column lies from the world's middle. */
    public static double radius(int x, int z) {
        return Math.hypot(x + 0.5, z + 0.5);
    }

    /** This column's bearing from the middle, in degrees from the north clockwise, 0 to 360. */
    public static double bearing(int x, int z) {
        double angle = Math.toDegrees(Math.atan2(x + 0.5, -z - 0.5));
        return angle < 0.0 ? angle + 360.0 : angle;
    }

    /** How far off the line from the middle to the nearest of the star's points this bearing lies, in radians, below 0 to one side. */
    private static double off(int x, int z) {
        double angle = Math.atan2(x + 0.5, z + 0.5), arm = Math.PI * 2.0 / 5.0;
        return angle - Math.round(angle / arm) * arm;
    }

    /** How far in from the island's edge this column lies, 0 or below for one off it. */
    public static double edge(int x, int z) {
        double radius = radius(x, z), off = off(x, z), along = Math.cos(off) * radius, aside = Math.abs(Math.sin(off)) * radius;
        double notchX = Math.cos(Math.PI / 5.0) * NOTCH, notchZ = Math.sin(Math.PI / 5.0) * NOTCH, side = Math.hypot(POINT - notchX, notchZ);
        double star = ((POINT - along) * notchZ - aside * (POINT - notchX)) / side;
        return Math.max(star, BASTION - Math.hypot(along - BASTION_OUT, aside));
    }

    /** What lies on this column. */
    public static Ground ground(int x, int z) {
        double edge = edge(x, z);
        if (edge <= 0.0) {
            return Ground.NONE;
        }
        if (edge < 1.3) {
            return Ground.WALL;
        }
        if (edge < 4.0) {
            return Ground.RIM;
        }
        double radius = radius(x, z), off = off(x, z), along = Math.cos(off) * radius, aside = Math.abs(Math.sin(off)) * radius;
        boolean south = Math.abs(bearing(x, z) - 180.0) < 36.0;
        if (radius < KEEP + 2 * WAY + 4 || Math.abs(x + 0.5) < AVENUE && z > 0 || !south && aside < ROAD && along < ROAD_END
                || Math.hypot(along - BASTION_OUT, aside) < BASTION - 3) {
            return Ground.PAVED;
        }
        // The star drawn again within itself.
        return edge >= 6.0 && edge < 7.5 ? Ground.LINE : Ground.SNOW;
    }

    /** How many blocks of rock hang under this column's ground; 0 off the island. */
    public static int hangs(int x, int z) {
        double edge = edge(x, z);
        if (edge <= 0.0) {
            return 0;
        }
        double rough = Math.sin(x * 0.31) * Math.cos(z * 0.27) * 3.0 + Math.sin((x + z) * 0.17) * 3.0;
        return Math.max(3, (int) (4.0 + edge * 1.05 + rough * Math.min(1.0, edge / 12.0)));
    }

    /** How high the first way up lies over the ground at this bearing, in half blocks; -1 where there is none. It ends in a landing. */
    public static int first(double bearing) {
        return way(bearing, FIRST_FROM, FIRST_TO, FIRST_LANDING, 0, TERRACE);
    }

    /** How high the second way up lies over the ground at this bearing, in half blocks; -1 where there is none. It ends in the balcony. */
    public static int second(double bearing) {
        return way(bearing, SECOND_FROM, SECOND_TO, BALCONY_TO, TERRACE, THRONE);
    }

    private static int way(double bearing, int from, int to, int flat, int low, int high) {
        return bearing < from || bearing >= flat ? -1
                : (int) Math.round((low + (high - low) * Math.min(1.0, (bearing - from) / (to - from))) * 2.0);
    }
}
