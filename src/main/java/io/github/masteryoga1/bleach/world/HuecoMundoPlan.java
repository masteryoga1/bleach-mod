package io.github.masteryoga1.bleach.world;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * Hueco Mundo's plan: every height and radius that Java needs and the world's JSON must agree with. x and z are blocks
 * from the centre column, a height is the y a player stands at, one above the top block, and each holds for any seed.
 */
public final class HuecoMundoPlan {
    /** The world's floor and height: y 0 up to, not including, 256. */
    public static final int MIN_Y = 0, HEIGHT = 256;
    /** Bedrock lies at y 0 and thins out upward, none from this y. */
    public static final int BEDROCK_TOP_Y = 5;
    /** The Forest of Menos: air or quartz trunk from its floor up to, not including, its ceiling, under the whole world. */
    public static final int CAVERN_FLOOR_Y = 24, CAVERN_CEILING_Y = 80;
    /** No white sand lies below this y, so the white sandstone from the cavern's ceiling up to here holds all the sand. */
    public static final int SAND_FROM_Y = 84;
    /** Every column stands between these, the dunes' lowest and highest. */
    public static final int DUNE_LOW_Y = 88, DUNE_HIGH_Y = 108;
    /** Las Noches' level ground: every column whose centre lies within LEVEL_RADIUS of the centre column stands here. */
    public static final int LEVEL_Y = 96, LEVEL_RADIUS = 200;
    /** Where the slope up or down from the level ground meets the dunes in full. */
    public static final int SLOPE_END_RADIUS = 232;
    /**
     * The las_noches biome: the cells sampled nearer the centre column than LAS_NOCHES_RADIUS, from y 80 to 140, below
     * DOME_TOP_Y. They hold the dome, whose outer face lies LAS_NOCHES_RADIUS from the cavern's ceiling at the centre.
     */
    public static final int LAS_NOCHES_RADIUS = 64, DOME_TOP_Y = 144;
    /** The las_noches_grounds biome's outer edge: the cells sampled from here out are the dunes', which alone grow trees. */
    public static final int GROUNDS_RADIUS = 216;
    /** A Garganta into Hueco Mundo sets a soul down about this far out at least: past Las Noches' wall, r 120 to 124. */
    public static final int ARRIVAL_RADIUS = 136;
    /** The furthest a quartz tree's branch reaches sideways from its trunk. */
    public static final int TREE_REACH = 5;
    /** Blocks from the centre for each unit of the router's temperature, which chooses the biome, as in Soul Society. */
    public static final double CLIMATE_SCALE = 2000.0;
    /** A cavern column is quartz trunk where the trunk noise, smoothed over 4-block cells, is above this. */
    public static final double TRUNK_THRESHOLD = 0.45;
    /** Las Noches' outer wall: the columns from 120 out to, not including, 124, standing from the ground to 116. */
    public static final int WALL_INNER_RADIUS = 120, WALL_OUTER_RADIUS = 124, WALL_TOP_Y = 116;
    /** Its four gateways, on the lines x = 0 and z = 0: 12 columns across, open from the ground to below y 111. */
    public static final int GATEWAY_HALF_WIDTH = 6, GATEWAY_TOP_Y = 111;
    /** The dome's inner face, its shell 2 thick inside LAS_NOCHES_RADIUS about the cavern's ceiling at the centre. */
    public static final int DOME_INNER_RADIUS = 62;
    /** The fifth tower on the dome's crown: 10 about the centre column, its room within 8 from DOME_TOP_Y, its top 208. */
    public static final int FIFTH_TOWER_RADIUS = 10, FIFTH_ROOM_RADIUS = 8, FIFTH_TOWER_TOP_Y = 208;
    /** The four towers on the dome's shoulders, about (±28, ±28): solid, 5 about, their tops at 176. */
    public static final int DOME_TOWER_OFFSET = 28, DOME_TOWER_RADIUS = 5, DOME_TOWER_TOP_Y = 176;
    /** The four great towers between the dome and the wall, about (±65, ±65): solid, 8 about, their tops at 184. */
    public static final int GREAT_TOWER_OFFSET = 65, GREAT_TOWER_RADIUS = 8, GREAT_TOWER_TOP_Y = 184;
    /** Every cell Las Noches lays: the wall's outer edge across, from the ground to under the fifth tower's top. */
    public static final BoundingBox SHELL_BOX = new BoundingBox(-WALL_OUTER_RADIUS, LEVEL_Y, -WALL_OUTER_RADIUS,
            WALL_OUTER_RADIUS - 1, FIFTH_TOWER_TOP_Y - 1, WALL_OUTER_RADIUS - 1);

    /** What Las Noches lays in a cell: its white stone, its white tiles or its dark band. */
    public enum Shell {
        STONE, TILES, TRIM
    }

    /** The halls' floor: the top course of the level ground, under the dome's whole foot, of tiles ringed with sky. */
    public static final int FLOOR_Y = LEVEL_Y - 1;
    /** The dome's inner face is lined with sky from here out to it, 1 thick, so the shell's own tiles stay as laid. */
    public static final int LINING_RADIUS = DOME_INNER_RADIUS - 1;
    /** The floor's five rings of sky, 1 wide, 10 apart: no open floor cell inside the dome's inner face is darker than 7. */
    public static final int RING_SPACING = 10, RINGS = 5;
    /** The open court about the fifth tower's foot: the corridors and the meeting hall begin this far along their arm. */
    public static final int COURT = 16;
    /** The doors through the dome's foot and the corridors behind them: 8 across, open from the floor to below 108. */
    public static final int DOOR_HALF_WIDTH = 4, DOOR_TOP_Y = 108;
    /** A corridor's walls and roof, banded as the wall is under their top; piers 2 long every 6, open under the band. */
    public static final int CORRIDOR_TOP_Y = 110, PIER_PERIOD = 6, PIER_LENGTH = 2, OPENING_TOP_Y = 105;
    /** The meeting hall on the north arm, from 16 to 39 along it, 18 across with its walls, its roof's top at 114. */
    public static final int HALL_FROM = 16, HALL_TO = 39, HALL_HALF_WIDTH = 8, HALL_TOP_Y = 114;
    /** Its long table, 2 across on the arm's line from 23 to 33 along, a seat each side at every other cell from 24. */
    public static final int TABLE_FROM = 23, TABLE_TO = 33;
    /** The stair in the fifth tower's foot: its well 10 about the centre, a core 6 about, 8 flights of 6 steps. */
    public static final int WELL_HALF = 5, CORE_HALF = 3, FLIGHT = 6;
    /** The door into the tower's foot from the court, on the north side: 4 across, open from the floor to below 102. */
    public static final int TOWER_DOOR_HALF_WIDTH = 2, TOWER_DOOR_TOP_Y = 102;
    /** The throne's back, banded and capped as a tower is, its top at 154. */
    public static final int THRONE_TOP_Y = 154;
    /** Every cell the halls lay or cut: the dome's foot across, from the floor to the throne room's ceiling. */
    public static final BoundingBox HALLS_BOX = new BoundingBox(-DOME_INNER_RADIUS, FLOOR_Y, -DOME_INNER_RADIUS,
            DOME_INNER_RADIUS - 1, FIFTH_TOWER_TOP_Y - 3, DOME_INNER_RADIUS - 1);
    /** The Sexta's tower at his ground's north-east: solid, within 3.5 of the corner (-21, 21), banded and capped. */
    public static final int SEXTA_TOWER_X = -21, SEXTA_TOWER_Z = 21, SEXTA_TOWER_TOP_Y = 129;
    public static final double SEXTA_TOWER_RADIUS = 3.5;
    /**
     * The Sexta's palace on the floor between the south and west corridors: his ground, 21 columns square, 1 clear of the
     * court and 12 of each corridor, from the dais at the ground's height to his tower's top, each cell laid 2 inside the
     * lining. Three of its top corners stand outside the dome, where nothing is laid, so he is to be kept to its columns
     * under the dome.
     */
    public static final BoundingBox SEXTA_GROUND = new BoundingBox(-38, LEVEL_Y, 17, -18, SEXTA_TOWER_TOP_Y - 1, 37);
    /** His hall at the ground's south-west, 11 columns square on the dais, its walls banded as a tower's under 111. */
    public static final BoundingBox SEXTA_HALL = new BoundingBox(-35, LEVEL_Y + 1, 24, -25, 110, 34);
    /** The hall's two doors, 5 across about the middle of its north and east walls, open from the dais to below 103. */
    public static final int SEXTA_DOOR_HALF_WIDTH = 2, SEXTA_DOOR_TOP_Y = 103;
    /** The dais's sky, inlaid every 4 columns each way from 2 in; with a ring 1 wide about the tower's foot, it lights it. */
    public static final int SEXTA_INLAY_SPACING = 4;
    /** Where the Sexta stands: on the dais before his hall's north door, facing north; and on his tower's top. */
    public static final Vec3 SEXTA_POST = new Vec3(-29.5, LEVEL_Y + 1, 20.5),
            SEXTA_TOWER_TOP = new Vec3(SEXTA_TOWER_X, SEXTA_TOWER_TOP_Y, SEXTA_TOWER_Z);
    public static final float SEXTA_YAW = 180.0F;
    /**
     * Aaroniero's hall on the floor between the north and west corridors, one room 21 columns square within its walls: his
     * ground, 1 clear of the court and of the meeting hall, from the dais at the ground's height to its walls' top. Each
     * cell is laid 2 inside the lining, its far corner 58.6 from the dome's centre.
     */
    public static final BoundingBox AARONIERO_HALL = new BoundingBox(-33, LEVEL_Y, -40, -11, 108, -18);
    /** Its one door, 5 across about the middle of its south wall, open from the dais to below 103. */
    public static final int AARONIERO_DOOR_HALF_WIDTH = 2, AARONIERO_DOOR_TOP_Y = 103;
    /** Its roof, one course over the 14 rows north of its front, the 7 rows by the door, which stand open to the dome. */
    public static final int AARONIERO_ROOF_Y = 107, AARONIERO_FRONT_Z = -25;
    /** Its one light: a row of sky in the front's floor, every 4 columns, far enough from his post to leave it none. */
    public static final int AARONIERO_INLAY_Z = -20, AARONIERO_INLAY_SPACING = 4;
    /** Where Aaroniero stands: on the dais in the dark under the roof, in line with the door and facing it, south. */
    public static final Vec3 AARONIERO_POST = new Vec3(-21.5, LEVEL_Y + 1, -34.5);
    public static final float AARONIERO_YAW = 0.0F;
    /**
     * Szayelaporro's laboratory in the crust under the halls' floor, south-west of the court: his ground, one room 21
     * columns square and 12 high within its walls, floor and roof, from the crust's foot to its top.
     */
    public static final BoundingBox SZAYELAPORRO_LABORATORY = new BoundingBox(-32, CAVERN_CEILING_Y + 1, 26, -10,
            FLOOR_Y - 1, 48);
    /**
     * The way down to it, no part of his ground: from a hole in the halls' floor, between the court, the Sexta's ground
     * and the south corridor, a stair south inside walls that keep the crust's sand out, to a landing at the room's door.
     */
    public static final BoundingBox SZAYELAPORRO_WAY = new BoundingBox(-10, CAVERN_CEILING_Y + 1, 20, -6, FLOOR_Y, 40);
    /**
     * The stair's steps, one lower each, down to the room's floor; the cells cut over each, none over the halls' floor; and
     * its lamps in the east wall, one by every eighth step, for no light from the halls or the tanks reaches its middle.
     */
    public static final int SZAYELAPORRO_STEPS = 14, SZAYELAPORRO_HEADROOM = 4, SZAYELAPORRO_WAY_LAMPS = 8;
    /** The room's one doorway, 5 across about the middle of its east wall, open from its floor to below 87. */
    public static final int SZAYELAPORRO_DOOR_HALF_WIDTH = 2, SZAYELAPORRO_DOOR_TOP_Y = 87;
    /**
     * Its four glass tanks from floor to roof, each 3 square, this far each way from its middle; every fourth course of
     * each is lamps, whole and from the second over the floor, or the floor between them would be too dim.
     */
    public static final int SZAYELAPORRO_TANK_OFFSET = 6, SZAYELAPORRO_LAMP_SPACING = 4;
    /** Where Szayelaporro stands: on the floor between the four tanks, in line with the door and facing it, east. */
    public static final Vec3 SZAYELAPORRO_POST = new Vec3(-20.5, CAVERN_CEILING_Y + 2, 37.5);
    public static final float SZAYELAPORRO_YAW = -90.0F;
    /** Where his Sealing Engine stands: behind him as he keeps his post, clear of the tanks and the west wall. */
    public static final Vec3 SZAYELAPORRO_ENGINE = new Vec3(-29.5, CAVERN_CEILING_Y + 2, 37.5);
    /** Where his two servants are first set, at his heel, either side; the engine's chunk holds both. */
    public static final Vec3 SZAYELAPORRO_LUMINA = new Vec3(-22.0, CAVERN_CEILING_Y + 2, 36.0),
            SZAYELAPORRO_VERONA = new Vec3(-22.0, CAVERN_CEILING_Y + 2, 39.0);
    /**
     * Zommari's ground on the halls' floor, a column clear of the east corridor's south wall and 20 columns square, with
     * his hall in it: eight pillars under one square ring of beams, open to the dome, with no dais, wall or roof.
     */
    public static final BoundingBox ZOMMARI_HALL = new BoundingBox(30, LEVEL_Y, 6, 49, 127, 25);
    /**
     * Its pillars, each 2 square, their middles this far from the hall's along one axis and across the other, so both axes
     * stand open 4 wide; and the third course of each, its lamps, for the halls' sky alone lights the floor a little less.
     */
    public static final int ZOMMARI_PILLAR_ALONG = 7, ZOMMARI_PILLAR_ACROSS = 3, ZOMMARI_LAMP_Y = 98;
    /**
     * The ring's two courses, from this y on the pillars' heads, and its outer edge from the hall's middle, 2 wide. It
     * leaves 8 cells open under it, and a course higher its far corner would stand less than 2 inside the lining.
     */
    public static final int ZOMMARI_BEAM_Y = 104, ZOMMARI_RING = 8;
    /** Zommari's post: on the halls' bare floor at the middle of the eight pillars, facing the corridor, north. */
    public static final Vec3 ZOMMARI_POST = new Vec3(40.0, LEVEL_Y, 16.0);
    public static final float ZOMMARI_YAW = 180.0F;
    /** Nnoitra's ground on the halls' floor, a column clear of the south corridor's east wall, 21 by 23, and bare. */
    public static final BoundingBox NNOITRA_FLOOR = new BoundingBox(6, LEVEL_Y, 17, 26, 127, 39);
    /** Nnoitra's post: the middle of his ground, on the halls' own floor, facing the south corridor, west. */
    public static final Vec3 NNOITRA_POST = new Vec3(16.5, LEVEL_Y, 28.5);
    public static final float NNOITRA_YAW = 90.0F;
    /**
     * Ulquiorra's crown, a terrace on the dome: a ring about the fifth tower, solid from the dome up to its floor at the
     * throne room's height, this far out from the axis, with a rail one course high at its edge. The box holds the tower
     * too, which is no part of it.
     */
    public static final BoundingBox ULQUIORRA_CROWN = new BoundingBox(-30, 137, -30, 29, DOME_TOP_Y, 29);
    public static final int ULQUIORRA_CROWN_RADIUS = 30;
    /** The door onto it, no part of his ground: 4 wide and 5 high, north through the throne room's lining and its wall. */
    public static final BoundingBox ULQUIORRA_DOOR = new BoundingBox(-2, DOME_TOP_Y, -FIFTH_TOWER_RADIUS, 1, DOME_TOP_Y + 4,
            -FIFTH_ROOM_RADIUS);
    /** Its two stairs, east and west and as wide as the door: the lowest step's column, one in from the crown's edge. */
    public static final int ULQUIORRA_STAIR_FOOT = 28;
    /** Ulquiorra's post: on the crown's floor, midway from the tower to the rail, facing the door, south. */
    public static final Vec3 ULQUIORRA_POST = new Vec3(0.5, DOME_TOP_Y, -20.5);
    public static final float ULQUIORRA_YAW = 0.0F;
    /** Yammy's ground on the halls' floor, between the north and east corridors, 21 square and bare. */
    public static final BoundingBox YAMMY_ROOMS = new BoundingBox(17, LEVEL_Y, -30, 37, 127, -10);
    /** Yammy's post: west of his ground's middle, where the dome is higher, facing the east corridor, south. */
    public static final Vec3 YAMMY_POST = new Vec3(22.5, LEVEL_Y, -19.5);
    public static final float YAMMY_YAW = 0.0F;
    /**
     * Harribel's court at the foot of the south-east great tower, outside the dome: her ground, 28 columns square from the
     * sand's top course up. The tower fills 37 of its columns, and is no part of it.
     */
    public static final BoundingBox HARRIBEL_COURT = new BoundingBox(36, FLOOR_Y, 66, 63, LEVEL_Y + 2, 93);
    /** The court's round of tiles about her post, level with the sand, its outermost 1 a ring of trim. */
    public static final int HARRIBEL_COURT_RADIUS = 8;
    /**
     * The least corners of its three stones, each 2 square and as high as the box, 13 or so from her post, one in each
     * quarter about it but the tower's: a soul may stand behind each, or behind the tower, which is off her ground.
     */
    public static final List<BlockPos> HARRIBEL_STONES = List.of(new BlockPos(40, LEVEL_Y, 70),
            new BlockPos(40, LEVEL_Y, 88), new BlockPos(59, LEVEL_Y, 88));
    /** Harribel's post: the middle of her court, facing the south gate's road, west. */
    public static final Vec3 HARRIBEL_POST = new Vec3(50.0, LEVEL_Y, 80.0);
    public static final float HARRIBEL_YAW = 90.0F;
    /**
     * Baraggan's hall at the foot of the north-east great tower, outside the dome and open to the sky: his ground, 28
     * columns square from the sand's top course up. The tower fills 37 of its columns, and is no part of it.
     */
    public static final BoundingBox BARAGGAN_HALL = new BoundingBox(36, FLOOR_Y, -94, 63, LEVEL_Y + 9, -67);
    /** Baraggan's post: on the middle of his throne's seat, facing as the throne does, west. */
    public static final Vec3 BARAGGAN_POST = new Vec3(51.0, LEVEL_Y + 2, -80.0);
    public static final float BARAGGAN_YAW = 90.0F;
    /**
     * Starrk's ground at the foot of the north-west great tower, outside the dome, on the open sand: 28 columns square from
     * the sand's top course up. The tower fills 37 of its columns, and is no part of it.
     */
    public static final BoundingBox STARRK_GROUND = new BoundingBox(-64, FLOOR_Y, -94, -37, LEVEL_Y + 2, -67);
    /** Starrk's post: on the bed in the middle of his mound, its bolster behind him, facing the north gate's road, east. */
    public static final Vec3 STARRK_POST = new Vec3(-50.0, LEVEL_Y + 1, -80.0);
    public static final float STARRK_YAW = -90.0F;
    /**
     * Tres Cifras, where those live who lost their seats: three halls without roofs on the open sand about the south-west
     * great tower. Dordoni's is at its foot, 28 columns square; the tower fills 37 of its columns, and is no part of it.
     */
    public static final BoundingBox DORDONI_HALL = new BoundingBox(-64, FLOOR_Y, 66, -37, LEVEL_Y + 5, 93);
    /** Dordoni's post: the middle of his floor, facing the south gate's road, east. */
    public static final Vec3 DORDONI_POST = new Vec3(-50.0, LEVEL_Y, 80.0);
    public static final float DORDONI_YAW = -90.0F;
    /** Cirucci's hall, west of the tower: 28 columns square, clear of it. */
    public static final BoundingBox CIRUCCI_HALL = new BoundingBox(-98, FLOOR_Y, 32, -71, LEVEL_Y + 8, 59);
    /** Cirucci's post: the middle of her floor, facing the dome, east. */
    public static final Vec3 CIRUCCI_POST = new Vec3(-84.0, LEVEL_Y, 46.0);
    public static final float CIRUCCI_YAW = -90.0F;
    /** Gantenbainne's hall, east of Dordoni's and clear of the south gate's road: 28 columns square. */
    public static final BoundingBox GANTENBAINNE_HALL = new BoundingBox(-35, FLOOR_Y, 68, -8, LEVEL_Y + 7, 95);
    /** Gantenbainne's post: the middle of his floor, facing the south gate's road, east. */
    public static final Vec3 GANTENBAINNE_POST = new Vec3(-21.0, LEVEL_Y, 82.0);
    public static final float GANTENBAINNE_YAW = -90.0F;
    /** The ground of Orihime's cell, east of the dome and north of the east gate's road: 28 columns square, a tower on it. */
    public static final BoundingBox ORIHIME_GROUND = new BoundingBox(71, FLOOR_Y, -59, 98, LEVEL_Y + 16, -32);
    /** Her cell's floor, over the ground's, in the tower; and where she stands in it, before the window, facing the door. */
    public static final int ORIHIME_UP = 9;
    public static final Vec3 ORIHIME_POST = new Vec3(85.0, LEVEL_Y + ORIHIME_UP, -54.5);
    public static final float ORIHIME_YAW = 0.0F;
    /** Loly's post and Menoly's: before the foot of the tower's stair, side by side, facing the road, south. */
    public static final Vec3 LOLY_POST = new Vec3(82.0, LEVEL_Y, -38.0), MENOLY_POST = new Vec3(88.0, LEVEL_Y, -38.0);
    public static final float WARDENS_YAW = 0.0F;
    /** Tōsen's control room, north of the dome and west of the north gate's road: 28 columns square, clear of Starrk's ground. */
    public static final BoundingBox TOSEN_ROOM = new BoundingBox(-35, FLOOR_Y, -95, -8, LEVEL_Y + 10, -68);
    /** Wonderweiss's post: the middle of that room's floor, facing its door, east. */
    public static final Vec3 WONDERWEISS_POST = new Vec3(-21.0, LEVEL_Y, -81.0);
    public static final float WONDERWEISS_YAW = -90.0F;
    /** Gin's control room, west of the dome and north of the west gate's road: 28 columns square, clear of the great tower. */
    public static final BoundingBox GIN_ROOM = new BoundingBox(-100, FLOOR_Y, -60, -73, LEVEL_Y + 10, -33);
    /** The medical wing, east of the dome and south of the east gate's road: 28 columns square, one long ward. */
    public static final BoundingBox MEDICAL_WING = new BoundingBox(71, FLOOR_Y, 32, 98, LEVEL_Y + 7, 59);
    /** Roka's post: in the aisle between its beds, facing its door, north. */
    public static final Vec3 ROKA_POST = new Vec3(85.0, LEVEL_Y, 44.5);
    public static final float ROKA_YAW = 180.0F;
    /** The hallway that leads out of Gin's room, at its west end: the cells between its walls, from its mouth, east, to its end. */
    public static final BoundingBox GIN_HALLWAY = new BoundingBox(-98, LEVEL_Y, -48, -94, LEVEL_Y + 4, -45);

    /**
     * Where an Espada's palace may lay its cells: under the dome, on and over the halls' floor; under the floor, in the
     * crust between the cavern's ceiling and the floor's top course, leaving both whole; or on the dome, over its foot,
     * outside its shell and past the fifth tower's wall. ON_DOME has no floor of its own: the cavern deep under the dome
     * lies as far from its centre as the shell's outer face, so a ground there keeps to its box's floor and up
     * ({@link EspadaGround#holds}). ON_GROUNDS is the open sand outside the dome's shell and inside the wall, from its top
     * course up, where no hall stands.
     */
    public enum Region {
        UNDER_DOME, UNDER_FLOOR, ON_DOME, ON_GROUNDS;

        /** Whether this cell lies in the region. */
        public boolean holds(int x, int y, int z) {
            return switch (this) {
                case UNDER_DOME -> y >= LEVEL_Y && fromDomeCentre(x, y, z) < DOME_INNER_RADIUS;
                case UNDER_FLOOR -> y > CAVERN_CEILING_Y && y < FLOOR_Y
                        && fromDomeCentre(x, FLOOR_Y, z) < DOME_INNER_RADIUS;
                case ON_DOME -> radius(x, z) >= FIFTH_TOWER_RADIUS && radius(x, z) < DOME_INNER_RADIUS
                        && fromDomeCentre(x, y, z) >= LAS_NOCHES_RADIUS;
                case ON_GROUNDS -> y >= FLOOR_Y && fromDomeCentre(x, y, z) >= LAS_NOCHES_RADIUS
                        && radius(x, z) < WALL_INNER_RADIUS;
            };
        }
    }

    /**
     * An Espada's palace, a line of the table: its id, which names its structure and is saved with its piece; its name,
     * for the log; its ground, its Espada's ({@link EspadaGround}), which holds all it lays but its way in; the region each
     * of them lies in; and what it lays in a cell, never null. A palace given none is bare: it lays nothing and has no
     * structure, piece or stamp, its ground as the halls leave it. A bare row passes null or {@link Lays#NOTHING}, never
     * a lambda that lays nothing, which would be laid. Its stamp, and whether it stands in a chunk, are
     * {@link LasNoches}'. Its way in, or null, is a second box of cells it lays, bound to no region, so it may cut the
     * halls' floor or the fifth tower's wall, but in no chunk its ground is not in, for its stamp goes by the ground.
     */
    public record Palace(String id, String name, BoundingBox ground, @Nullable BoundingBox way, Region region, Lays lays) {
        /** The Sexta's, on the floor between the south and west corridors. */
        public static final Palace SEXTA = new Palace("sexta_palace", "the Sexta's palace", SEXTA_GROUND,
                Region.UNDER_DOME, HuecoMundoPlan::sextaPalaceAt);
        /** Aaroniero's, on the floor between the north and west corridors. */
        public static final Palace AARONIERO = new Palace("aaroniero_hall", "Aaroniero's hall", AARONIERO_HALL,
                Region.UNDER_DOME, HuecoMundoPlan::aaronieroHallAt);
        /** Szayelaporro's, under the floor between the south and west corridors, its stair by the court. */
        public static final Palace LABORATORY = new Palace("szayelaporro_laboratory", "Szayelaporro's laboratory",
                SZAYELAPORRO_LABORATORY, SZAYELAPORRO_WAY, Region.UNDER_FLOOR, HuecoMundoPlan::laboratoryAt);
        /** Zommari's, on the floor between the east and south corridors. */
        public static final Palace ZOMMARI = new Palace("zommari_hall", "Zommari's hall", ZOMMARI_HALL,
                Region.UNDER_DOME, HuecoMundoPlan::zommariHallAt);
        /** Nnoitra's, bare, on the floor between the south corridor and Zommari's hall. */
        public static final Palace NNOITRA = new Palace("nnoitra_floor", "Nnoitra's floor", NNOITRA_FLOOR,
                Region.UNDER_DOME, null);
        /** Ulquiorra's, on the dome about the fifth tower, its way in from the throne room. */
        public static final Palace CROWN = new Palace("ulquiorra_crown", "Ulquiorra's crown", ULQUIORRA_CROWN,
                ULQUIORRA_DOOR, Region.ON_DOME, HuecoMundoPlan::ulquiorraCrownAt);
        /** Yammy's, bare, on the floor between the north and east corridors. */
        public static final Palace YAMMY = new Palace("yammy_rooms", "Yammy's floor", YAMMY_ROOMS, Region.UNDER_DOME, null);
        /** Harribel's, on the open sand by the south-east great tower. */
        public static final Palace HARRIBEL = new Palace("harribel_court", "Harribel's court", HARRIBEL_COURT,
                Region.ON_GROUNDS, HuecoMundoPlan::harribelCourtAt);
        /** Baraggan's, on the open sand by the north-east great tower. */
        public static final Palace BARAGGAN = new Palace("baraggan_hall", "Baraggan's hall", BARAGGAN_HALL,
                Region.ON_GROUNDS, HuecoMundoPlan::baragganHallAt);
        /** Starrk's, on the open sand by the north-west great tower. */
        public static final Palace STARRK = new Palace("starrk_ground", "Starrk's ground", STARRK_GROUND,
                Region.ON_GROUNDS, HuecoMundoPlan::starrkGroundAt);
        /** Dordoni's, in Tres Cifras, on the open sand by the south-west great tower. */
        public static final Palace DORDONI = new Palace("dordoni_hall", "Dordoni's hall", DORDONI_HALL,
                Region.ON_GROUNDS, HuecoMundoPlan::dordoniHallAt);
        /** Cirucci's, in Tres Cifras. */
        public static final Palace CIRUCCI = new Palace("cirucci_hall", "Cirucci's hall", CIRUCCI_HALL,
                Region.ON_GROUNDS, HuecoMundoPlan::cirucciHallAt);
        /** Gantenbainne's, in Tres Cifras. */
        public static final Palace GANTENBAINNE = new Palace("gantenbainne_hall", "Gantenbainne's hall", GANTENBAINNE_HALL,
                Region.ON_GROUNDS, HuecoMundoPlan::gantenbainneHallAt);
        /** Orihime's cell in its tower, and the court at its foot, which Loly and Menoly keep. */
        public static final Palace CELL = new Palace("orihime_cell", "Orihime's cell", ORIHIME_GROUND,
                Region.ON_GROUNDS, HuecoMundoPlan::orihimeCellAt);
        /** Tōsen's control room, on the open sand by the north gate's road, where Wonderweiss waits for him. */
        public static final Palace TOSEN = new Palace("tosen_room", "Tōsen's control room", TOSEN_ROOM,
                Region.ON_GROUNDS, HuecoMundoPlan::tosenRoomAt);
        /** Gin's control room, on the open sand by the west gate's road: nobody keeps it, and a hallway in it leads anywhere ({@link GinHallway}). */
        public static final Palace GIN = new Palace("gin_room", "Gin's control room", GIN_ROOM,
                Region.ON_GROUNDS, HuecoMundoPlan::ginRoomAt);
        /** The medical wing, a ward of eight beds, where Roka mends whoever comes ({@link BystanderKeeper}). */
        public static final Palace WING = new Palace("medical_wing", "the medical wing", MEDICAL_WING,
                Region.ON_GROUNDS, HuecoMundoPlan::medicalWingAt);
        /**
         * Every palace, the Sexta's first, each ground's part adding its own after: the order their stamps are to run.
         * Declare each palace's constant above this list.
         */
        public static final List<Palace> ALL = List.of(SEXTA, AARONIERO, LABORATORY, ZOMMARI, NNOITRA, CROWN, YAMMY,
                HARRIBEL, BARAGGAN, STARRK, DORDONI, CIRUCCI, GANTENBAINNE, CELL, TOSEN, GIN, WING);
        /** The palaces that lay cells, in the table's order: each has a structure, a piece and a stamp; no bare one. */
        public static final List<Palace> LAID = laid(ALL);

        /** A palace given no Lays is bare: it lays nothing. */
        public Palace {
            lays = lays == null ? Lays.NOTHING : lays;
        }

        /** A palace with no way in: it lays cells of its ground alone. */
        public Palace(String id, String name, BoundingBox ground, Region region, Lays lays) {
            this(id, name, ground, null, region, lays);
        }

        /** Every cell it may lay, and its piece's box: its ground, joined with its way in if it has one. */
        public BoundingBox box() {
            return way == null ? ground : BoundingBox.encapsulatingBoxes(List.of(ground, way)).orElse(ground);
        }

        /** Whether it is bare, given no Lays: it lays nothing, and no structure, piece or stamp is its. */
        public boolean bare() {
            return lays == Lays.NOTHING;
        }

        /** Whether it lies outside the dome, where no hall ever stands: it waits for the shell in their place. */
        public boolean offTheHalls() {
            return region == Region.ON_GROUNDS;
        }

        /** These palaces less the bare ones, in their order: {@link #LAID} is the table's. */
        public static List<Palace> laid(List<Palace> palaces) {
            return palaces.stream().filter(palace -> !palace.bare()).toList();
        }

        /** What this palace lays in this cell of its ground or way, of the halls' kinds, or null for what stands there. */
        @Nullable
        public Hall at(int x, int y, int z) {
            return ground.isInside(x, y, z) || way != null && way.isInside(x, y, z) ? lays.at(x, y, z) : null;
        }

        /** Whether this cell is on its Espada's ground: in the ground's columns, from its floor up, and in the region. */
        public boolean holds(int x, int y, int z) {
            return x >= ground.minX() && x <= ground.maxX() && z >= ground.minZ() && z <= ground.maxZ()
                    && y >= ground.minY() && region.holds(x, y, z);
        }

        /**
         * The laid palace of this id, or null if the table holds none: a bare one has no structure or piece to name it, so
         * neither loads.
         */
        @Nullable
        public static Palace byId(String id) {
            return LAID.stream().filter(palace -> palace.id.equals(id)).findFirst().orElse(null);
        }

        /** What the first palace of the table to lay this cell lays there, or null where none does. */
        @Nullable
        public static Hall laidAt(int x, int y, int z) {
            for (Palace palace : ALL) {
                Hall kind = palace.at(x, y, z);
                if (kind != null) {
                    return kind;
                }
            }
            return null;
        }
    }

    /** What a palace lays in a cell of its ground or way, of the halls' kinds, or null for what stands there. */
    @FunctionalInterface
    public interface Lays {
        /** A bare palace's: nothing in any cell. */
        Lays NOTHING = (x, y, z) -> null;

        @Nullable
        Hall at(int x, int y, int z);
    }

    /**
     * What the halls lay in a cell: air cut from the shell, Las Noches' three blocks, its sky, a stair whose high side
     * faces this way, or a slab on the cell's floor; and, in a palace alone, air cut from the crust, stone soft enough for
     * every art to break, glass, a lamp, as bright as the sky, bone, its grain upright, a cushion, of wool, which burns,
     * bars across a window in a north or south wall, or a screen that shows what goes on in Las Noches.
     */
    public enum Hall {
        CUT, STONE, TILES, TRIM, SKY, STAIR_NORTH, STAIR_EAST, STAIR_SOUTH, STAIR_WEST, SLAB, SOFT, GLASS, LAMP, BONE,
        CUSHION, BARS, SCREEN
    }

    private HuecoMundoPlan() {
    }

    /** How far this block's centre lies from the centre column, as {@code bleach:radial} measures it. */
    public static double radius(int x, int z) {
        return SeireiteiPlan.radius(x, z);
    }

    /**
     * What Las Noches lays in this cell, or null: the first of a great tower, the fifth tower, a shoulder tower, the dome
     * and the wall that holds it. The towers on the dome stand on its inner face, so their stone replaces its tiles.
     */
    @Nullable
    public static Shell shellAt(int x, int y, int z) {
        if (y < LEVEL_Y || y >= FIFTH_TOWER_TOP_Y) {
            return null;
        }
        if (fromTower(x, z, GREAT_TOWER_OFFSET) < GREAT_TOWER_RADIUS) {
            return y < GREAT_TOWER_TOP_Y ? course(y, GREAT_TOWER_TOP_Y) : null;
        }
        double dome = fromDomeCentre(x, y, z), r = radius(x, z);
        if (r < FIFTH_TOWER_RADIUS) {
            return dome < DOME_INNER_RADIUS || inFifthRoom(x, y, z) ? null : course(y, FIFTH_TOWER_TOP_Y);
        }
        if (fromTower(x, z, DOME_TOWER_OFFSET) < DOME_TOWER_RADIUS) {
            return dome < DOME_INNER_RADIUS || y >= DOME_TOWER_TOP_Y ? null : course(y, DOME_TOWER_TOP_Y);
        }
        if (dome >= DOME_INNER_RADIUS && dome < LAS_NOCHES_RADIUS) {
            return Shell.TILES;
        }
        if (r < WALL_INNER_RADIUS || r >= WALL_OUTER_RADIUS || y >= WALL_TOP_Y) {
            return null;
        }
        return SeireiteiPlan.axisDistance(x, z) < GATEWAY_HALF_WIDTH && y < GATEWAY_TOP_Y ? null : course(y, WALL_TOP_Y);
    }

    /**
     * Whether this cell lies under the dome or in the fifth tower's room, open or not: the air the shell shuts in until
     * the halls are laid. Whether a world's cell is still shut in is {@link LasNoches#shutIn}'s question.
     */
    public static boolean enclosed(int x, int y, int z) {
        return y >= LEVEL_Y && (fromDomeCentre(x, y, z) < DOME_INNER_RADIUS || inFifthRoom(x, y, z));
    }

    /**
     * Whether a resident may be set down on this cell, by the plan alone: on the halls' floor, nearer the centre column
     * than this, under the dome and on no Espada's ground, his keeper built yet or not.
     */
    public static boolean residentSpot(int x, int y, int z, double within) {
        return y == LEVEL_Y && radius(x, z) < within && enclosed(x, y, z)
                && Palace.ALL.stream().noneMatch(palace -> palace.holds(x, y, z));
    }

    /** Whether this cell lies in the fifth tower's room, from the crown up to under its roof of two courses of tiles. */
    private static boolean inFifthRoom(int x, int y, int z) {
        return radius(x, z) < FIFTH_ROOM_RADIUS && y >= DOME_TOP_Y && y < FIFTH_TOWER_TOP_Y - 2;
    }

    /**
     * Whether a camera in this cell sees the dome's sky: under the dome or in the fifth tower's room, or in that tower's
     * column from the floor up, so the stair through the crown never leaves it. A door's cut and all outside do not.
     */
    public static boolean underSky(int x, int y, int z) {
        return enclosed(x, y, z) || radius(x, z) < FIFTH_ROOM_RADIUS && y >= LEVEL_Y && y < FIFTH_TOWER_TOP_Y - 2;
    }

    /** A course of the wall or a tower by its depth under that top: tiles, tiles, stone, trim, trim, then stone. */
    private static Shell course(int y, int top) {
        int under = top - 1 - y;
        return under < 2 ? Shell.TILES : under == 3 || under == 4 ? Shell.TRIM : Shell.STONE;
    }

    /**
     * What the halls lay in this cell over the shell, or null for what stands there. Of the shell's own cells they name
     * only the four doors' and those of the stair's way up through the crown.
     */
    @Nullable
    public static Hall hallsAt(int x, int y, int z) {
        if (!HALLS_BOX.isInside(x, y, z)) {
            return null;
        }
        if (y == FLOOR_Y) {
            if (fromDomeCentre(x, LEVEL_Y, z) >= LAS_NOCHES_RADIUS) {
                return null;
            }
            double r = radius(x, z);
            return r % RING_SPACING < 1 && r >= RING_SPACING && r < RING_SPACING * RINGS + 1 ? Hall.SKY : Hall.TILES;
        }
        if (inFifthRoom(x, y, z)) {
            return throneRoom(x, y, z);
        }
        Shell shell = shellAt(x, y, z);
        if (radius(x, z) < FIFTH_TOWER_RADIUS && y < DOME_TOP_Y) {
            return towerFoot(x, y, z, shell != null);
        }
        int along = along(x, z);
        double across = SeireiteiPlan.axisDistance(x, z);
        if (shell != null) {
            // The doors: the dome's tiles cut through at its foot, facing each gateway.
            return shell == Shell.TILES && across < DOOR_HALF_WIDTH && y < DOOR_TOP_Y && along >= COURT ? Hall.CUT : null;
        }
        if (fromDomeCentre(x, y, z) >= DOME_INNER_RADIUS) {
            return null;
        }
        boolean hallFootprint = underMeetingHall(x, z, along, across);
        if (hallFootprint && y < HALL_TOP_Y) {
            return hall(x, y, along, across);
        }
        if (inCorridor(hallFootprint, along, across) && y < CORRIDOR_TOP_Y) {
            if (across < DOOR_HALF_WIDTH) {
                return y < DOOR_TOP_Y ? null : Hall.TILES;
            }
            boolean pier = (along - COURT) % PIER_PERIOD < PIER_LENGTH;
            return pier || y >= OPENING_TOP_Y ? hallsCourse(y, CORRIDOR_TOP_Y) : null;
        }
        return fromDomeCentre(x, y, z) >= LINING_RADIUS ? Hall.SKY : null;
    }

    /**
     * What the Sexta's palace lays in this cell, of the halls' kinds, or null for what stands there: over his whole ground
     * a dais of tiles inlaid with sky, a slab's step at its rim; on it his hall, roofed with tiles, and his tower. It lays
     * no cell the shell or the halls lay, so it may be laid before or after them.
     */
    @Nullable
    public static Hall sextaPalaceAt(int x, int y, int z) {
        BoundingBox ground = SEXTA_GROUND, hall = SEXTA_HALL;
        if (!ground.isInside(x, y, z)) {
            return null;
        }
        double tower = Math.hypot(x + 0.5 - SEXTA_TOWER_X, z + 0.5 - SEXTA_TOWER_Z);
        if (y == LEVEL_Y) {
            if (x == ground.minX() || x == ground.maxX() || z == ground.minZ() || z == ground.maxZ()) {
                return Hall.SLAB;
            }
            boolean inlay = (ground.maxX() - x) % SEXTA_INLAY_SPACING == 2 && (z - ground.minZ()) % SEXTA_INLAY_SPACING == 2;
            // The ring lights the corner by the court that the tower's foot, over three inlays, would leave dim.
            return inlay || tower >= SEXTA_TOWER_RADIUS && tower < SEXTA_TOWER_RADIUS + 1 ? Hall.SKY : Hall.TILES;
        }
        if (tower < SEXTA_TOWER_RADIUS) {
            return hallsCourse(y, SEXTA_TOWER_TOP_Y);
        }
        if (!hall.isInside(x, y, z)) {
            return null;
        }
        if (x > hall.minX() && x < hall.maxX() && z > hall.minZ() && z < hall.maxZ()) {
            return y >= hall.maxY() - 1 ? Hall.TILES : null;
        }
        boolean door = y < SEXTA_DOOR_TOP_Y
                && (z == hall.minZ() && Math.abs(x - (hall.minX() + hall.maxX()) / 2) <= SEXTA_DOOR_HALF_WIDTH
                || x == hall.maxX() && Math.abs(z - (hall.minZ() + hall.maxZ()) / 2) <= SEXTA_DOOR_HALF_WIDTH);
        return door ? null : hallsCourse(y, hall.maxY() + 1);
    }

    /**
     * What Aaroniero's hall lays in this cell, of the halls' kinds, or null for what stands there: a dais of tiles under all
     * of it, a slab's step in the doorway and the row of sky by it; one wall about it, banded as a tower's under 109; and
     * the roof, of soft stone, with nothing over it, so the dome's sky is the next block up from a hole in it. It has no
     * lamp, pillar or inner wall. It lays no cell the shell or the halls lay, so it may be laid before or after them.
     */
    @Nullable
    public static Hall aaronieroHallAt(int x, int y, int z) {
        BoundingBox hall = AARONIERO_HALL;
        if (!hall.isInside(x, y, z)) {
            return null;
        }
        boolean doorway = z == hall.maxZ()
                && Math.abs(x - (hall.minX() + hall.maxX()) / 2) <= AARONIERO_DOOR_HALF_WIDTH;
        if (y == LEVEL_Y) {
            boolean inlay = z == AARONIERO_INLAY_Z && (x - hall.minX()) % AARONIERO_INLAY_SPACING == 3;
            return doorway ? Hall.SLAB : inlay ? Hall.SKY : Hall.TILES;
        }
        if (x == hall.minX() || x == hall.maxX() || z == hall.minZ() || z == hall.maxZ()) {
            return doorway && y < AARONIERO_DOOR_TOP_Y ? null : hallsCourse(y, hall.maxY() + 1);
        }
        return y == AARONIERO_ROOF_Y && z < AARONIERO_FRONT_Z ? Hall.SOFT : null;
    }

    /**
     * What Szayelaporro's laboratory lays in this cell, of the halls' kinds, or null for what stands there. The room, its
     * floor and roof tiles and its walls banded as a tower's under 94, holds air but for the four tanks. The way's box is
     * laid solid but for the stair, the air over it and the landing, so no cut cell touches the crust, whose sand would
     * fall in; in the halls' floor it lays only the hole over the first steps and its dark rim. It is to be laid after
     * the halls, whose floor would else close the hole.
     */
    @Nullable
    public static Hall laboratoryAt(int x, int y, int z) {
        BoundingBox room = SZAYELAPORRO_LABORATORY, way = SZAYELAPORRO_WAY;
        if (room.isInside(x, y, z)) {
            int dx = Math.abs(x - (room.minX() + room.maxX()) / 2), dz = Math.abs(z - (room.minZ() + room.maxZ()) / 2);
            if (y == room.minY() || y == room.maxY()) {
                return Hall.TILES;
            }
            if (x == room.minX() || x == room.maxX() || z == room.minZ() || z == room.maxZ()) {
                return x == room.maxX() && dz <= SZAYELAPORRO_DOOR_HALF_WIDTH && y < SZAYELAPORRO_DOOR_TOP_Y ? Hall.CUT
                        : hallsCourse(y, room.maxY());
            }
            boolean tank = Math.abs(dx - SZAYELAPORRO_TANK_OFFSET) <= 1 && Math.abs(dz - SZAYELAPORRO_TANK_OFFSET) <= 1;
            return !tank ? Hall.CUT : (y - room.minY()) % SZAYELAPORRO_LAMP_SPACING == 2 ? Hall.LAMP : Hall.GLASS;
        }
        if (!way.isInside(x, y, z)) {
            return null;
        }
        // The first step lies in the halls' floor, a row in from the north wall; past the last, the landing runs level.
        int step = z - way.minZ() - 1, tread = Math.max(way.maxY() - step, way.minY() + 1);
        if (x > way.minX() && x < way.maxX() && step >= 0 && z < way.maxZ() && y >= tread
                && y <= tread + SZAYELAPORRO_HEADROOM) {
            return y == tread && step < SZAYELAPORRO_STEPS ? Hall.STAIR_NORTH : Hall.CUT;
        }
        if (x == way.maxX() && step % SZAYELAPORRO_WAY_LAMPS == 7 && y == tread + 2) {
            return Hall.LAMP;
        }
        return y == way.maxY() ? step <= SZAYELAPORRO_HEADROOM + 1 ? Hall.TRIM : null
                : y == way.minY() ? Hall.TILES : hallsCourse(y, room.maxY());
    }

    /**
     * What Zommari's hall lays in this cell, of the halls' kinds, or null for what stands there: its eight pillars, dark at
     * foot and head, stone between but for their lamps, and the ring of stone on them, dark along its top. It lays no cell
     * the shell or the halls lay, and none in the floor.
     */
    @Nullable
    public static Hall zommariHallAt(int x, int y, int z) {
        double dx = Math.abs(x + 0.5 - ZOMMARI_POST.x), dz = Math.abs(z + 0.5 - ZOMMARI_POST.z);
        double far = Math.max(dx, dz);
        if (y == ZOMMARI_BEAM_Y || y == ZOMMARI_BEAM_Y + 1) {
            return far < ZOMMARI_RING - 2 || far > ZOMMARI_RING ? null : y == ZOMMARI_BEAM_Y ? Hall.STONE : Hall.TRIM;
        }
        if (y < LEVEL_Y || y > ZOMMARI_BEAM_Y || Math.abs(far - ZOMMARI_PILLAR_ALONG) > 1
                || Math.abs(Math.min(dx, dz) - ZOMMARI_PILLAR_ACROSS) > 1) {
            return null;
        }
        return y == ZOMMARI_LAMP_Y ? Hall.LAMP : y == LEVEL_Y || y == ZOMMARI_BEAM_Y - 1 ? Hall.TRIM : Hall.STONE;
    }

    /**
     * What Ulquiorra's crown lays in this cell, of the halls' kinds, or null for what stands there: the door's cut; and
     * the ring, solid down to the dome so that nothing under its floor is open, banded as a tower's under 145, its floor
     * and its rail of tiles. A stair is let into it at the east and at the west, up from the dome's round, the rail open
     * there and the end column left the dome's. But for the door it lays no cell the shell or the halls lay.
     */
    @Nullable
    public static Hall ulquiorraCrownAt(int x, int y, int z) {
        BoundingBox crown = ULQUIORRA_CROWN, door = ULQUIORRA_DOOR;
        if (door.isInside(x, y, z)) {
            return Hall.CUT;
        }
        double r = radius(x, z);
        if (!crown.isInside(x, y, z) || r >= ULQUIORRA_CROWN_RADIUS || !Region.ON_DOME.holds(x, y, z)) {
            return null;
        }
        // This column's step, one higher for each column in from the foot; where it would reach the floor there is none.
        int step = crown.minY() + ULQUIORRA_STAIR_FOOT - (x < 0 ? -1 - x : x);
        if (z >= door.minX() && z <= door.maxX() && step < crown.maxY() - 1 && y >= step) {
            return y > step ? null : x < 0 ? Hall.STAIR_EAST : Hall.STAIR_WEST;
        }
        return y == crown.maxY() && r < ULQUIORRA_CROWN_RADIUS - 1 ? null : hallsCourse(y, crown.maxY() + 1);
    }

    /**
     * What Harribel's court lays in this cell, of the halls' kinds, or null for what stands there: a round of tiles ringed
     * with trim, in place of the sand's top course so that no edge stands up from it, and the three stones, each with a
     * lamp for its top course, so that one an art breaks out leaves the rest high enough to hide a soul. It lays no cell
     * the shell or the halls lay.
     */
    @Nullable
    public static Hall harribelCourtAt(int x, int y, int z) {
        if (!HARRIBEL_COURT.isInside(x, y, z)) {
            return null;
        }
        if (y == FLOOR_Y) {
            double r = Math.hypot(x + 0.5 - HARRIBEL_POST.x, z + 0.5 - HARRIBEL_POST.z);
            return r < HARRIBEL_COURT_RADIUS - 1 ? Hall.TILES : r < HARRIBEL_COURT_RADIUS ? Hall.TRIM : null;
        }
        boolean open = HARRIBEL_STONES.stream().noneMatch(stone -> x >= stone.getX() && x <= stone.getX() + 1
                && z >= stone.getZ() && z <= stone.getZ() + 1);
        return open ? null : y == HARRIBEL_COURT.maxY() ? Hall.LAMP : Hall.STONE;
    }

    /**
     * What Baraggan's hall lays in this cell, of the halls' kinds, or null for what stands there: a floor of tiles ringed
     * with trim, in place of the sand's top course; three pillars down each side, dark at foot and head, each with a lamp;
     * and at the east end a dais in a ring of slabs, on it a footstool, a seat between arms of bone, a lamp on the front of
     * each, and a tall back crested with bone. Each step from the sand to the seat is half a block. It has no roof, and
     * lays no cell the shell or the halls lay.
     */
    @Nullable
    public static Hall baragganHallAt(int x, int y, int z) {
        // Columns in from the box's west side; rows out from the middle line, on which two lie at 0; courses over the sand.
        int in = x - BARAGGAN_HALL.minX(), out = (int) (Math.abs(z + 0.5 - BARAGGAN_POST.z) - 0.5), up = y - LEVEL_Y;
        if (!BARAGGAN_HALL.isInside(x, y, z) || in < 1 || in > 19 || out > 9) {
            return null;
        }
        if (y == FLOOR_Y) {
            return in == 1 || in == 19 || out == 9 ? Hall.TRIM : Hall.TILES;
        }
        if (out == 7 || out == 8) {
            return in % 6 != 3 && in % 6 != 4 || up > 6 ? null : up % 6 == 0 ? Hall.TRIM : up == 2 ? Hall.LAMP : Hall.STONE;
        }
        if (up == 0) {
            return in < 11 || out > 4 ? null : in == 11 || in == 19 || out == 4 ? Hall.SLAB : Hall.TILES;
        }
        if (in < 13 || in > 16 || out > 1) {
            return null;
        }
        if (in == 16) {
            return up > 8 || up == 8 && out == 1 ? null : up == 8 ? Hall.BONE : up == 7 ? Hall.TILES
                    : up == 5 ? Hall.TRIM : Hall.STONE;
        }
        if (out == 0) {
            return up > 1 ? null : in == 13 ? Hall.SLAB : Hall.TRIM;
        }
        return in == 13 ? null : up <= 2 ? Hall.BONE : up == 3 && in == 14 ? Hall.LAMP : null;
    }

    /**
     * What Starrk's ground lays in this cell, of the halls' kinds, or null for what stands there: a round mound of soft
     * stone, a block high in a ring of slabs, so that each step from the sand to its top is half a block; let into it a
     * bed of wool and four lamps, with a bolster behind the bed; and out on the sand about it seven bent ribs of bone, one
     * on each side and one at each corner but the great tower's, 3 high and 2 at their ends, so that a soul may hide
     * behind each. It lays no cell the shell or the halls lay.
     */
    @Nullable
    public static Hall starrkGroundAt(int x, int y, int z) {
        // How far the column's middle lies from his post: east and south of it, then either way. Courses over the sand.
        double east = x + 0.5 - STARRK_POST.x, south = z + 0.5 - STARRK_POST.z, r = Math.hypot(east, south);
        double along = Math.abs(east), across = Math.abs(south), most = Math.max(along, across), sum = along + across;
        int up = y - LEVEL_Y;
        if (!STARRK_GROUND.isInside(x, y, z) || up < 0) {
            return null;
        }
        if (r < 6.0) {
            if (up > 0) {
                return up == 1 && east == -2.5 && across < 2.0 ? Hall.CUSHION : null;
            }
            return most < 2.0 ? Hall.CUSHION : along == 3.5 && across == 2.5 ? Hall.LAMP : r < 5.0 ? Hall.SOFT : Hall.SLAB;
        }
        // Six columns to a rib: on a side four in a row, its ends one nearer; at a corner in steps, its ends the outer two.
        boolean corner = across > 6.0 && across < 9.0 && (sum == 15.0 || sum == 16.0) && (east > 0.0 || south < 0.0);
        boolean end = corner ? along < 7.0 || along > 9.0 : most == 9.5 && sum == 12.0;
        return (corner || end || most == 10.5 && sum <= 12.0) && up < (end ? 2 : 3) ? Hall.BONE : null;
    }

    /**
     * What Dordoni's hall lays in this cell, of the halls' kinds, or null for what stands there: a round floor of tiles
     * ringed with trim, in place of the sand's top course, and about it eight pillars, two and two, four of them whole, dark
     * at foot and head and each with its lamps, and four long since kicked down to a jagged stump. It has no roof.
     */
    @Nullable
    public static Hall dordoniHallAt(int x, int y, int z) {
        double east = x + 0.5 - DORDONI_POST.x, south = z + 0.5 - DORDONI_POST.z, r = Math.hypot(east, south);
        double most = Math.max(Math.abs(east), Math.abs(south)), least = Math.min(Math.abs(east), Math.abs(south));
        if (!DORDONI_HALL.isInside(x, y, z)) {
            return null;
        }
        if (y == FLOOR_Y) {
            return r < 9.5 ? Hall.TILES : r < 13.0 ? Hall.TRIM : null;
        }
        int up = y - LEVEL_Y;
        if (most != 10.5 && most != 11.5 || least != 4.5 && least != 5.5) {
            return null;
        }
        if (east * south < 0.0) {
            return up < 1 + (int) (most - least) % 3 ? Hall.STONE : null;
        }
        return up == 0 || up == 5 ? Hall.TRIM : up == 2 ? Hall.LAMP : Hall.STONE;
    }

    /**
     * What Cirucci's hall lays in this cell, of the halls' kinds, or null for what stands there: a square floor of tiles
     * edged with trim, in place of the sand's top course; a tall pillar at each corner; and over their heads a beam from
     * each to the next, from the middle of which a lamp hangs. It has no roof and no wall.
     */
    @Nullable
    public static Hall cirucciHallAt(int x, int y, int z) {
        double along = Math.abs(x + 0.5 - CIRUCCI_POST.x), across = Math.abs(z + 0.5 - CIRUCCI_POST.z);
        double most = Math.max(along, across), least = Math.min(along, across);
        if (!CIRUCCI_HALL.isInside(x, y, z) || most > 12.0) {
            return null;
        }
        if (y == FLOOR_Y) {
            return most > 11.0 ? Hall.TRIM : Hall.TILES;
        }
        int up = y - LEVEL_Y;
        if (most < 10.0) {
            return null;
        }
        if (least > 10.0) {
            return up == 0 || up == 6 ? Hall.TRIM : up == 8 ? Hall.BONE : Hall.STONE;
        }
        return up == 7 ? Hall.STONE : up == 6 && least < 1.0 ? Hall.LAMP : null;
    }

    /**
     * What Gantenbainne's hall lays in this cell, of the halls' kinds, or null for what stands there: a long floor of tiles
     * in place of the sand's top course, from a gate at its west end to one at its east, each two pillars under a beam with
     * a lamp beneath; and along either side a terrace a block high, stepped up to by slabs. It has no roof.
     */
    @Nullable
    public static Hall gantenbainneHallAt(int x, int y, int z) {
        double along = Math.abs(x + 0.5 - GANTENBAINNE_POST.x), across = Math.abs(z + 0.5 - GANTENBAINNE_POST.z);
        if (!GANTENBAINNE_HALL.isInside(x, y, z) || along > 13.0 || across > 12.0) {
            return null;
        }
        if (y == FLOOR_Y) {
            return along > 12.0 || across > 8.0 ? Hall.TRIM : Hall.TILES;
        }
        int up = y - LEVEL_Y;
        if (across > 8.0) {
            return up == 0 && along < 12.0 ? across < 9.0 ? Hall.SLAB : across > 11.0 ? Hall.TRIM : Hall.STONE : null;
        }
        if (along != 12.5 || across > 6.0) {
            return null;
        }
        return up == 6 ? Hall.BONE : up == 5 && across < 1.0 ? Hall.LAMP : up < 6 && across > 4.0 && across < 5.0 ? Hall.STONE : null;
    }

    /**
     * What the ground of Orihime's cell lays in this cell, of the halls' kinds, or null for what stands there: a square of
     * tiles edged with trim, in place of the sand's top course, with a lamp on a post at each corner and halfway along; on
     * its northern half a tower 12 columns square, solid up to a room 10 square and 6 high, with a bed of cushions, a low
     * table and lamps in its roof, and one barred window high in its north wall; and along the tower's south side a stair
     * 2 wide that rises east to a landing before the room's door.
     */
    @Nullable
    public static Hall orihimeCellAt(int x, int y, int z) {
        int east = x - ORIHIME_GROUND.minX(), south = z - ORIHIME_GROUND.minZ(), up = y - LEVEL_Y;
        if (!ORIHIME_GROUND.isInside(x, y, z)) {
            return null;
        }
        if (y == FLOOR_Y) {
            return Math.min(Math.min(east, 27 - east), Math.min(south, 27 - south)) == 0 ? Hall.TRIM : Hall.TILES;
        }
        if ((east == 2 || east == 25) && (south == 2 || south == 14 || south == 25)) {
            return up < 3 ? Hall.STONE : up == 3 ? Hall.LAMP : null;
        }
        if (south == 14 || south == 15) { // The stair, and the landing at its head.
            int step = east - 8;
            return step < 0 || step > 11 || up >= ORIHIME_UP ? null : step >= ORIHIME_UP ? up == ORIHIME_UP - 1 ? Hall.TRIM : Hall.STONE
                    : up == step ? Hall.STAIR_EAST : up < step ? Hall.STONE : null;
        }
        if (east < 8 || east > 19 || south < 2 || south > 13) {
            return null;
        }
        boolean wall = east == 8 || east == 19 || south == 2 || south == 13;
        if (up < ORIHIME_UP) {
            return wall && (up == 0 || up == ORIHIME_UP - 1) ? Hall.TRIM : up == ORIHIME_UP - 1 ? Hall.TILES : Hall.STONE;
        }
        if (up == 16) {
            return wall && (east + south) % 2 == 0 ? Hall.TRIM : null;
        }
        int in = up - ORIHIME_UP;
        if (up == 15) {
            return !wall && (east == 11 || east == 16) && (south == 5 || south == 10) ? Hall.LAMP : wall ? Hall.TRIM : Hall.STONE;
        }
        if (wall) {
            boolean door = south == 13 && (east == 17 || east == 18) && in < 3;
            boolean window = south == 2 && east >= 12 && east <= 15 && (in == 3 || in == 4);
            return door ? null : window ? Hall.BARS : Hall.STONE;
        }
        if (south >= 6 && south <= 9 && (east == 9 && in < 2 || east == 10 && in == 0)) {
            return Hall.CUSHION;
        }
        return in == 0 && east == 13 && (south == 7 || south == 8) ? Hall.SLAB : null;
    }

    /**
     * What Tōsen's control room lays in this cell, of the halls' kinds, or null for what stands there: one room 24 columns
     * square and 9 high under a flat roof, its floor black but for a white cross, with a door 4 wide in its east wall and
     * four pillars. No lamp burns in it, as its master needs none: what light there is comes from three screens in its west
     * wall, a desk before them.
     */
    @Nullable
    public static Hall tosenRoomAt(int x, int y, int z) {
        int east = x - TOSEN_ROOM.minX(), south = z - TOSEN_ROOM.minZ(), up = y - LEVEL_Y;
        if (!TOSEN_ROOM.isInside(x, y, z)) {
            return null;
        }
        int in = Math.min(Math.min(east, 27 - east), Math.min(south, 27 - south));
        if (up < 0) {
            return in == 0 || in > 1 && east != 13 && east != 14 && south != 13 && south != 14 ? Hall.TRIM : Hall.TILES;
        }
        if (in == 0) {
            return null;
        }
        if (up > 8) {
            return up == 9 ? Hall.STONE : in == 1 ? Hall.TRIM : null;
        }
        if (in == 1) {
            boolean door = east == 26 && south >= 12 && south <= 15 && up < 5;
            boolean screen = east == 1 && up >= 3 && up <= 5 && (south - 4) % 8 < 4 && south >= 4 && south < 24;
            return door ? null : screen ? Hall.SCREEN : up == 0 || up == 8 ? Hall.TRIM : Hall.STONE;
        }
        if ((east == 8 || east == 19) && (south == 8 || south == 19)) {
            return up == 0 || up == 8 ? Hall.TRIM : Hall.STONE;
        }
        return up == 0 && east == 4 && south >= 11 && south <= 16 ? Hall.TRIM : null;
    }

    /**
     * What Gin's control room lays in this cell, of the halls' kinds, or null for what stands there: as large as Tōsen's and as
     * white as that is dark, lit by its pillars, four rows of sky from floor to roof; its door in the east wall, a desk with
     * a screen on it before that, and behind it, against the west wall, the mouth of a black hallway 4 wide and 5 high.
     */
    @Nullable
    public static Hall ginRoomAt(int x, int y, int z) {
        int west = GIN_ROOM.maxX() - x, south = z - GIN_ROOM.minZ(), up = y - LEVEL_Y;
        if (!GIN_ROOM.isInside(x, y, z)) {
            return null;
        }
        int in = Math.min(Math.min(west, 27 - west), Math.min(south, 27 - south));
        boolean way = south >= 12 && south <= 15;
        if (up < 0) {
            return in == 0 || way && (west < 11 || west > 14) || way && (south == 12 || south == 15) ? Hall.TRIM : Hall.TILES;
        }
        if (in == 0) {
            return null;
        }
        if (up > 8) {
            return up == 9 ? Hall.STONE : in == 1 ? Hall.TRIM : null;
        }
        if (GIN_HALLWAY.isInside(x, y, z)) {
            return null;
        }
        if (x <= GIN_HALLWAY.maxX() && GIN_HALLWAY.inflatedBy(1).isInside(x, y, z)) {
            return Hall.TRIM; // The walls, the roof and the end of it; its mouth stands open.
        }
        if (in == 1) {
            return west == 1 && way && up < 5 ? null : up == 0 || up == 8 ? Hall.TRIM : Hall.STONE;
        }
        if ((west == 8 || west == 19) && (south == 6 || south == 21)) {
            return up == 0 || up == 8 ? Hall.TRIM : Hall.SKY;
        }
        return west == 13 && way && up < 2 ? up == 0 ? Hall.TRIM : Hall.SCREEN : null;
    }

    /**
     * What the medical wing lays in this cell, of the halls' kinds, or null for what stands there: a ward 14 across and 22
     * long under a flat roof with lamps in it, its door 4 wide in the north wall; along either side wall four beds, each a
     * cushion with two slabs before it, glass between one and the next; and a cupboard of glass tanks across its far end.
     */
    @Nullable
    public static Hall medicalWingAt(int x, int y, int z) {
        int east = x - MEDICAL_WING.minX(), south = z - MEDICAL_WING.minZ(), up = y - LEVEL_Y;
        if (!MEDICAL_WING.isInside(x, y, z)) {
            return null;
        }
        boolean within = east >= 6 && east <= 21 && south >= 2 && south <= 25;
        if (up < 0) {
            return within ? (east == 13 || east == 14) && south > 2 ? Hall.TRIM : Hall.TILES
                    : (east == 13 || east == 14) && south < 2 ? Hall.TRIM : null;
        }
        if (!within) {
            return null;
        }
        boolean wall = east == 6 || east == 21 || south == 2 || south == 25;
        int side = Math.min(east, 27 - east); // From either side wall inward: 6 is the wall, 13 the aisle's middle.
        if (up == 7) {
            return wall ? Hall.TRIM : null;
        }
        if (up == 6) {
            return !wall && side == 10 && south % 5 == 1 ? Hall.LAMP : wall ? Hall.TRIM : Hall.STONE;
        }
        if (wall) {
            return south == 2 && side >= 12 && up < 4 ? null : up == 0 ? Hall.TRIM : Hall.STONE;
        }
        if (south == 24) { // The cupboard: tanks in a frame.
            return side < 8 ? null : up == 0 || up == 3 ? Hall.TRIM : up < 3 ? Hall.GLASS : null;
        }
        if (side <= 9 && south >= 4 && south <= 22) {
            int bed = (south - 4) % 5;
            if (bed == 4) {
                return up < 2 ? Hall.GLASS : null;
            }
            return up == 0 && (bed == 1 || bed == 2) ? side == 7 ? Hall.CUSHION : Hall.SLAB : null;
        }
        return null;
    }

    /** Whole cells out along the nearer of the two axes' arms: 0 for the four columns about the centre's corner. */
    private static int along(int x, int z) {
        return (int) (Math.max(Math.abs(x + 0.5), Math.abs(z + 0.5)) - 0.5);
    }

    /** Whether this column lies in the open court about the fifth tower's foot, short of every corridor and the hall. */
    public static boolean inCourt(int x, int z) {
        return along(x, z) < COURT;
    }

    /** Whether this column lies under the meeting hall on the north arm, its walls and doors among them. */
    public static boolean underMeetingHall(int x, int z) {
        return underMeetingHall(x, z, along(x, z), SeireiteiPlan.axisDistance(x, z));
    }

    /** Whether this column lies in a corridor out from the court, its walls among them, where the meeting hall is not. */
    public static boolean inCorridor(int x, int z) {
        int along = along(x, z);
        double across = SeireiteiPlan.axisDistance(x, z);
        return inCorridor(underMeetingHall(x, z, along, across), along, across);
    }

    /** The meeting hall's columns, by how far along and across its arm the column lies, as the halls' table holds them. */
    private static boolean underMeetingHall(int x, int z, int along, double across) {
        return Math.abs(x + 0.5) < Math.abs(z + 0.5) && z < 0 && along >= HALL_FROM && along <= HALL_TO
                && across < HALL_HALF_WIDTH + 1;
    }

    /** A corridor's columns, by whether the meeting hall stands over the column and how far along and across it lies. */
    private static boolean inCorridor(boolean underHall, int along, double across) {
        return !underHall && along >= COURT && across < DOOR_HALF_WIDTH + 1;
    }

    /** The meeting hall, under its roof: walls banded as a tower's, a door at each end, and the table and its seats. */
    @Nullable
    private static Hall hall(int x, int y, int along, double across) {
        if (across >= HALL_HALF_WIDTH || along == HALL_FROM || along == HALL_TO) {
            boolean door = (along == HALL_FROM || along == HALL_TO) && across < DOOR_HALF_WIDTH && y < DOOR_TOP_Y;
            return door ? null : hallsCourse(y, HALL_TOP_Y);
        }
        if (y >= HALL_TOP_Y - 2) {
            return Hall.TILES;
        }
        if (y != LEVEL_Y) {
            return null;
        }
        if (across < 1 && along >= TABLE_FROM && along <= TABLE_TO) {
            return Hall.TRIM;
        }
        if (across < 1 && along == TABLE_FROM - 1) {
            // The head's seat, its back to the court.
            return Hall.STAIR_SOUTH;
        }
        if (across >= 1 && across < 2 && along > TABLE_FROM && along < TABLE_TO && (along - TABLE_FROM) % 2 == 1) {
            // A seat each side, its back to the aisle.
            return x < 0 ? Hall.STAIR_WEST : Hall.STAIR_EAST;
        }
        return null;
    }

    /**
     * The fifth tower's foot under the dome: solid stone about a stair that climbs its well to the crown, cutting the
     * crown's stone where a step or the air over one meets it, with a door from the court on the north.
     */
    @Nullable
    private static Hall towerFoot(int x, int y, int z, boolean shell) {
        double ax = Math.abs(x + 0.5), az = Math.abs(z + 0.5);
        if (ax < CORE_HALF && az < CORE_HALF) {
            // The core, lit at its four corners from the floor to the crown.
            return shell ? null : ax == CORE_HALF - 0.5 && az == CORE_HALF - 0.5 ? Hall.SKY : Hall.STONE;
        }
        if (ax < WELL_HALF && az < WELL_HALF) {
            Hall tread = stair(x, y, z);
            if (!shell || tread != null) {
                return tread;
            }
            for (int h = 1; h <= 3; h++) {
                Hall under = stair(x, y - h, z);
                if (under != null && under != Hall.TILES) {
                    return Hall.CUT;
                }
            }
            return null;
        }
        boolean door = z < 0 && ax < TOWER_DOOR_HALF_WIDTH && y < TOWER_DOOR_TOP_Y;
        return door || shell ? null : Hall.STONE;
    }

    /**
     * The stair's cell here, or null: the channel about the core runs south on its east side, west on its south, north
     * on its west and east on its north, each side a flight of 6 steps, its corners landings, twice round.
     */
    @Nullable
    private static Hall stair(int x, int y, int z) {
        boolean east = x == 3 || x == 4, south = z == 3 || z == 4, west = x == -5 || x == -4, north = z == -5 || z == -4;
        int side, step;
        Hall facing;
        if (east && z >= -3 && z <= 2) {
            side = 0;
            step = z + 3;
            facing = Hall.STAIR_SOUTH;
        } else if (south && x >= -3 && x <= 2) {
            side = 1;
            step = 2 - x;
            facing = Hall.STAIR_WEST;
        } else if (west && z >= -3 && z <= 2) {
            side = 2;
            step = 2 - z;
            facing = Hall.STAIR_NORTH;
        } else if (north && x >= -3 && x <= 2) {
            side = 3;
            step = x + 3;
            facing = Hall.STAIR_EAST;
        } else {
            // A corner: the landing after its side's flight, in both rounds but the last, whose top is the crown.
            int corner = east && south ? 0 : west && south ? 1 : west ? 2 : 3;
            for (int flight = corner; flight < 7; flight += 4) {
                if (y == LEVEL_Y + FLIGHT * flight + FLIGHT - 1) {
                    return Hall.TILES;
                }
            }
            return null;
        }
        for (int flight = side; flight < 8; flight += 4) {
            if (y == LEVEL_Y + FLIGHT * flight + step) {
                return facing;
            }
        }
        return null;
    }

    /** The throne room: lined with sky, and on the south a dais of three steps with the throne on it. */
    @Nullable
    private static Hall throneRoom(int x, int y, int z) {
        if (radius(x, z) >= FIFTH_ROOM_RADIUS - 1 || y == FIFTH_TOWER_TOP_Y - 3) {
            return Hall.SKY;
        }
        if (x < -3 || x > 2 || z < 2 || z > 6) {
            return null;
        }
        int height = Math.min(z - 1, 3);
        if (y < DOME_TOP_Y + height) {
            return y == DOME_TOP_Y + height - 1 && z <= 4 ? Hall.STAIR_SOUTH : Hall.TILES;
        }
        if (z == 5 && y == DOME_TOP_Y + 3) {
            return x == -1 || x == 0 ? Hall.STAIR_SOUTH : x == -2 || x == 1 ? Hall.SLAB : null;
        }
        return z == 6 && (x == -1 || x == 0) && y < THRONE_TOP_Y ? hallsCourse(y, THRONE_TOP_Y) : null;
    }

    /** A course of the halls' walls by its depth under that top, as the shell's courses run. */
    private static Hall hallsCourse(int y, int top) {
        return switch (course(y, top)) {
            case STONE -> Hall.STONE;
            case TILES -> Hall.TILES;
            case TRIM -> Hall.TRIM;
        };
    }

    /** How far this column's centre lies from the nearest of four tower axes at (±offset, ±offset). */
    private static double fromTower(int x, int z, int offset) {
        double dx = Math.abs(x + 0.5) - offset, dz = Math.abs(z + 0.5) - offset;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** How far this block's centre lies from the dome's centre, the centre column's corner at the cavern's ceiling. */
    public static double fromDomeCentre(int x, int y, int z) {
        double dx = x + 0.5, dy = y + 0.5 - CAVERN_CEILING_Y, dz = z + 0.5;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
