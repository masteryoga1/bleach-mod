package io.github.masteryoga1.bleach.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Silbern, the ice palace at the Schatten Bereich's centre, drawn once for all that asks: the great keep with its throne
 * hall, its two stages and its spire, the towers about it, the curtain wall, and between them the eight chambers of the
 * Sternritter. All of it is round about the city's middle, a corner of four columns. Heights count from the city's ground.
 */
public final class SilbernPlan {
    /** The frozen water before the curtain wall, the wall, and how high it stands. */
    public static final int LAKE_INNER = 98, LAKE_OUTER = 110, CURTAIN_INNER = 90, CURTAIN_OUTER = 95, CURTAIN_HEIGHT = 22;
    /** The keep's outer wall, its inner side, and the height one stands at on its roof; the throne hall is all under it. */
    public static final int KEEP = 40, KEEP_INNER = 37, KEEP_ROOF = 38;
    /** The second stage on that roof, its floors, and its top; then the third, closed, and the spire. */
    public static final int SECOND = 26, SECOND_INNER = 23, TREASURY = 57, LOOKOUT = 76, SECOND_TOP = 90;
    public static final int THIRD = 15, THIRD_TOP = 124, SPIRE = 46;
    /** The towers about the keep, how far out they stand and how high; the north two hold the stairs to its roof. */
    public static final int TOWER_OUT = 41, TOWER_HEIGHT = 60;
    public static final double TOWER = 6.3, TOWER_INNER = 4.6;
    /** A chamber's middle lies so far along one axis and so far off it; its wall, the wall's inner side, its ceiling. */
    public static final int CHAMBER_ALONG = 65, CHAMBER_OFF = 27, CHAMBER = 18, CHAMBER_INNER = 16, CHAMBER_HEIGHT = 22;
    /** How high the stairs rise in one turn: five turns to the keep's roof, and five from there to the lookout. */
    public static final double TURN = 7.6;
    /** Where the dais begins, north of the middle, and how far each of its steps lies behind the last. */
    public static final int DAIS = 18, DAIS_STEP = 3, DAIS_STEPS = 3;

    /** The cup of the emperor's blood, on a stand on the dais east of the throne's foot. */
    public static final BlockPos CUP = new BlockPos(4, SchattenPlan.GROUND_Y + DAIS_STEPS + 1, -DAIS - DAIS_STEP * DAIS_STEPS);

    /** A room, in Silbern but for those of Wahrwelt's castle, that one of the emperor's knights is at home in. */
    public interface Home {
        /** The world it is in. */
        default ResourceKey<Level> world() {
            return BleachWorlds.SCHATTEN_BEREICH;
        }

        /** The middle of its floor. */
        BlockPos middle();

        /** The side one comes in by, which its knight looks to. */
        Direction door();

        /** How far from its middle its last blocks lie. */
        int reach();

        /** Whether this place lies in it, its doorway too. */
        boolean holds(Vec3 place);

        /** Where its knight stands. */
        Vec3 post();
    }

    /** One of the Sternritter's chambers: the column its middle lies on, and the side its door is on, towards an avenue. */
    public record Chamber(int x, int z, Direction door) implements Home {
        /** How far from its middle, away from its door, its knight stands, before its seat. */
        private static final int BEFORE_SEAT = 11;

        @Override
        public BlockPos middle() {
            return new BlockPos(x, SchattenPlan.GROUND_Y, z);
        }

        @Override
        public int reach() {
            return CHAMBER;
        }

        @Override
        public boolean holds(Vec3 place) {
            return Math.hypot(place.x - x - 0.5, place.z - z - 0.5) < CHAMBER + 0.5 && place.y > SchattenPlan.GROUND_Y - 1
                    && place.y < SchattenPlan.GROUND_Y + CHAMBER_HEIGHT;
        }

        @Override
        public Vec3 post() {
            return Vec3.atBottomCenterOf(middle().relative(door.getOpposite(), BEFORE_SEAT));
        }
    }

    /**
     * A round room of the keep's, about the city's middle, come into from the south: the height of its floor and of what is
     * over it, how far out it goes, and how far north of its middle its knight stands.
     */
    public record Round(int floor, int top, int reach, int back) implements Home {
        @Override
        public BlockPos middle() {
            return new BlockPos(0, SchattenPlan.GROUND_Y + floor, 0);
        }

        @Override
        public Direction door() {
            return Direction.SOUTH;
        }

        @Override
        public boolean holds(Vec3 place) {
            return Math.hypot(place.x, place.z) < reach && place.y > SchattenPlan.GROUND_Y + floor - 1
                    && place.y < SchattenPlan.GROUND_Y + top;
        }

        @Override
        public Vec3 post() {
            return new Vec3(0.0, SchattenPlan.GROUND_Y + floor, -back);
        }
    }

    /** The lookout, the top floor of the keep's second stage. */
    public static final Round TOP_FLOOR = new Round(LOOKOUT, SECOND_TOP, SECOND_INNER, 17);

    /** The throne hall under all of the keep, as far as its ring of pillars. */
    public static final Round THRONE_HALL = new Round(0, KEEP_ROOF - 2, 27, 13);

    /** The eight chambers, the ones nearest the south gate first, east before west. */
    public static final List<Chamber> CHAMBERS = List.of(
            new Chamber(CHAMBER_OFF, CHAMBER_ALONG, Direction.WEST), new Chamber(-CHAMBER_OFF - 1, CHAMBER_ALONG, Direction.EAST),
            new Chamber(CHAMBER_ALONG, CHAMBER_OFF, Direction.NORTH), new Chamber(-CHAMBER_ALONG - 1, CHAMBER_OFF, Direction.NORTH),
            new Chamber(CHAMBER_ALONG, -CHAMBER_OFF - 1, Direction.SOUTH), new Chamber(-CHAMBER_ALONG - 1, -CHAMBER_OFF - 1, Direction.SOUTH),
            new Chamber(CHAMBER_OFF, -CHAMBER_ALONG - 1, Direction.WEST), new Chamber(-CHAMBER_OFF - 1, -CHAMBER_ALONG - 1, Direction.EAST));

    private SilbernPlan() {
    }

    /** The middle of the tower at this place of the eight about the keep, from the east round by the south. */
    public static double towerX(int tower) {
        return Math.cos(Math.PI * (tower + 0.5) / 4.0) * TOWER_OUT;
    }

    public static double towerZ(int tower) {
        return Math.sin(Math.PI * (tower + 0.5) / 4.0) * TOWER_OUT;
    }

    /** Whether this tower holds stairs: the two beside the north axis, behind the throne. */
    public static boolean hasStairs(int tower) {
        return tower == 5 || tower == 6;
    }

    /**
     * How high the top of a winding stair's step lies here, in half blocks from its foot, for the turn it is in; its foot
     * is south of its middle. Each turn is {@link #TURN} high.
     */
    public static int stepHalves(double dx, double dz, int turn) {
        double round = (Math.atan2(dz, dx) - Math.PI / 2.0) / (Math.PI * 2.0);
        return (int) Math.round((turn + (round < 0.0 ? round + 1.0 : round)) * TURN * 2.0);
    }
}
