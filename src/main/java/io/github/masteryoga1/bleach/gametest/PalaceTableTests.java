package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import io.github.masteryoga1.bleach.entity.Yammy;
import io.github.masteryoga1.bleach.entity.Zommari;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BossLedger;
import io.github.masteryoga1.bleach.world.EspadaGround;
import io.github.masteryoga1.bleach.world.EspadaKeeper;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import io.github.masteryoga1.bleach.world.SternritterKeeper;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsPiece;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Espada's grounds in Las Noches, by HuecoMundoPlan's own formulas: each palace of the table, with a line of its own
 * here for its box, its post and its room, lies in its region, clear of the court, the corridors, the
 * meeting hall, the wake spots, the residents' chunk and every other ground; each has an arena 20 or more across, with
 * room over its post and its farthest open column for its Espada's tallest form and 4 more; and each kept Espada's
 * ground is his palace's.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class PalaceTableTests {
    /** How far out a gap is looked for: a column this far off gives one less, and none within it gives this. */
    private static final int REACH = 16;
    /** How far a ground keeps from the residents' chunk, which test R3 lays the shell about and holds at radius 2. */
    private static final int RESIDENTS_CLEAR = 2;
    /** The headroom over his tallest form that each Espada's ground leaves him, over his post and its farthest column. */
    private static final double HEADROOM = 4.0;

    /**
     * A ground: its palace's id and region and the box his palace lays in and he keeps to; his post; how far across his
     * arena is and, for a ring about the fifth tower, how far out from the dome's axis it begins (0 for the box's own
     * columns); the height of his tallest form; and the first y over his post that a building of his ground not yet laid
     * closes, its roof (HEIGHT where none does, and once his palace is in the table, whose cells close it then).
     */
    private record Ground(String id, HuecoMundoPlan.Region region, BoundingBox box, Vec3 post, int across, int from,
                          double tallest, int roof) {
    }

    /** A cell a region holds or not, at one of its edges. */
    private record Edge(HuecoMundoPlan.Region region, int x, int y, int z, boolean holds, String what) {
    }

    /**
     * The ground table: the Sexta's, Aaroniero's hall, Szayelaporro's laboratory and Zommari's hall, laid, Nnoitra's floor,
     * bare, Ulquiorra's crown, laid, Yammy's rooms, bare, and Harribel's court, Baraggan's hall, Starrk's ground and the
     * halls of Tres Cifras, laid.
     * The tallest forms are the mod's: Grimmjow 1.8, Glotonería 4, Fornicarás 2.2, Brujería 3.5, Santa Teresa 3, Segunda
     * Etapa 1.8, Ira 10, Tiburón 1.8 and Arrogante 1.8, and Starrk's own 1.8.
     */
    private static final List<Ground> LINES = List.of(
            new Ground("sexta_palace", HuecoMundoPlan.Region.UNDER_DOME, HuecoMundoPlan.SEXTA_GROUND,
                    HuecoMundoPlan.SEXTA_POST, 21, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("aaroniero_hall", HuecoMundoPlan.Region.UNDER_DOME, HuecoMundoPlan.AARONIERO_HALL,
                    HuecoMundoPlan.AARONIERO_POST, 21, 0, 4.0, HuecoMundoPlan.HEIGHT),
            new Ground("szayelaporro_laboratory", HuecoMundoPlan.Region.UNDER_FLOOR,
                    HuecoMundoPlan.SZAYELAPORRO_LABORATORY, HuecoMundoPlan.SZAYELAPORRO_POST, 21, 0, 2.2,
                    HuecoMundoPlan.HEIGHT),
            new Ground("zommari_hall", HuecoMundoPlan.Region.UNDER_DOME, HuecoMundoPlan.ZOMMARI_HALL,
                    HuecoMundoPlan.ZOMMARI_POST, 20, 0, 3.5, HuecoMundoPlan.HEIGHT),
            new Ground("nnoitra_floor", HuecoMundoPlan.Region.UNDER_DOME, HuecoMundoPlan.NNOITRA_FLOOR,
                    HuecoMundoPlan.NNOITRA_POST, 21, 0, 3.0, HuecoMundoPlan.HEIGHT),
            new Ground("ulquiorra_crown", HuecoMundoPlan.Region.ON_DOME, HuecoMundoPlan.ULQUIORRA_CROWN,
                    HuecoMundoPlan.ULQUIORRA_POST, 20, HuecoMundoPlan.FIFTH_TOWER_RADIUS, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("yammy_rooms", HuecoMundoPlan.Region.UNDER_DOME, HuecoMundoPlan.YAMMY_ROOMS,
                    HuecoMundoPlan.YAMMY_POST, 21, 0, Yammy.LAST.height() * Yammy.LAST_SIZE, HuecoMundoPlan.HEIGHT),
            new Ground("harribel_court", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.HARRIBEL_COURT,
                    HuecoMundoPlan.HARRIBEL_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("baraggan_hall", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.BARAGGAN_HALL,
                    HuecoMundoPlan.BARAGGAN_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("starrk_ground", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.STARRK_GROUND,
                    HuecoMundoPlan.STARRK_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("dordoni_hall", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.DORDONI_HALL,
                    HuecoMundoPlan.DORDONI_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("cirucci_hall", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.CIRUCCI_HALL,
                    HuecoMundoPlan.CIRUCCI_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("gantenbainne_hall", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.GANTENBAINNE_HALL,
                    HuecoMundoPlan.GANTENBAINNE_POST, 20, 0, 2.0, HuecoMundoPlan.HEIGHT),
            new Ground("orihime_cell", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.ORIHIME_GROUND,
                    HuecoMundoPlan.LOLY_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("tosen_room", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.TOSEN_ROOM,
                    HuecoMundoPlan.WONDERWEISS_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("gin_room", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.GIN_ROOM,
                    new Vec3(-82.0, HuecoMundoPlan.LEVEL_Y, -46.0), 20, 0, 1.8, HuecoMundoPlan.HEIGHT),
            new Ground("medical_wing", HuecoMundoPlan.Region.ON_GROUNDS, HuecoMundoPlan.MEDICAL_WING,
                    HuecoMundoPlan.ROKA_POST, 20, 0, 1.8, HuecoMundoPlan.HEIGHT));
    /** Starrk's ground from above, its northern half: the rows from z -91 down to -81, each from x -61 to -40. */
    private static final List<String> RIBS = List.of(
            ".........BBBB.........",
            "........b....b........",
            "...Bb............bB...",
            "..BB..............BB..",
            ".bB................Bb.",
            ".........,,,,.........",
            ".......,,::::,,.......",
            "......,::::::::,......",
            ".b....,L::::::L,....b.",
            "B....,::occcc:::,....B",
            "B....,::occcc:::,....B");
    /** What each mark of {@link #RIBS} lays in its column, from the sand up. */
    private static final Map<Character, List<HuecoMundoPlan.Hall>> MARKS = Map.of('.', List.of(),
            'B', List.of(HuecoMundoPlan.Hall.BONE, HuecoMundoPlan.Hall.BONE, HuecoMundoPlan.Hall.BONE),
            'b', List.of(HuecoMundoPlan.Hall.BONE, HuecoMundoPlan.Hall.BONE), ',', List.of(HuecoMundoPlan.Hall.SLAB),
            ':', List.of(HuecoMundoPlan.Hall.SOFT), 'L', List.of(HuecoMundoPlan.Hall.LAMP),
            'c', List.of(HuecoMundoPlan.Hall.CUSHION),
            'o', List.of(HuecoMundoPlan.Hall.SOFT, HuecoMundoPlan.Hall.CUSHION));

    private PalaceTableTests() {
    }

    // ---- Shared helpers ----

    /** A test of one column. */
    @FunctionalInterface
    private interface Column {
        boolean holds(int x, int z);
    }

    /** The ground table's line of this id, or null. */
    @Nullable
    private static Ground line(String id) {
        return LINES.stream().filter(each -> each.id().equals(id)).findFirst().orElse(null);
    }

    /**
     * How many free columns lie between this box's columns and the nearest the test holds, by the larger of the two
     * distances along x and z, as a ground is laid square: -1 if the box holds one, 0 for one beside it, 15 for one 16
     * off, the farthest looked at, and REACH if none lies within that.
     */
    private static int gap(BoundingBox box, Column test) {
        int best = REACH;
        for (int x = box.minX() - REACH; x <= box.maxX() + REACH; x++) {
            for (int z = box.minZ() - REACH; z <= box.maxZ() + REACH; z++) {
                int apart = Math.max(Math.max(box.minX() - x, x - box.maxX()), Math.max(box.minZ() - z, z - box.maxZ()));
                if (Math.max(apart, 0) - 1 < best && test.holds(x, z)) {
                    best = Math.max(apart, 0) - 1;
                }
            }
        }
        return best;
    }

    /** Its arena's cells at its post's height: its box's columns, or for a ring those from its start out to its width. */
    private static List<BlockPos> arena(Ground line) {
        BoundingBox box = line.box();
        int y = Mth.floor(line.post().y);
        List<BlockPos> cells = new ArrayList<>();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                double r = HuecoMundoPlan.radius(x, z);
                if (line.from() == 0 || r >= line.from() && r < line.from() + line.across()) {
                    cells.add(new BlockPos(x, y, z));
                }
            }
        }
        return cells;
    }

    /** Whether this cell is open once the shell, the halls and every palace of the table are laid. */
    private static boolean open(int x, int y, int z) {
        return SextaPalaceTests.open(x, y, z);
    }

    /** Its arena's open cell farthest from the dome's axis, where the lining hangs lowest; its post if none is open. */
    private static BlockPos farthest(Ground line) {
        return arena(line).stream().filter(cell -> open(cell.getX(), cell.getY(), cell.getZ()))
                .max(Comparator.comparingDouble(cell -> HuecoMundoPlan.radius(cell.getX(), cell.getZ())))
                .orElse(BlockPos.containing(line.post()));
    }

    /** A ground of this line's box and region, its palace bare, at its post. */
    private static EspadaGround ground(Ground line) {
        return new EspadaGround(new HuecoMundoPlan.Palace(line.id(), line.id(), line.box(), line.region(), null),
                line.post(), 0.0F);
    }

    /** How many cells stand open over this cell of a ground, from it up to its roof, the lining or the world's top. */
    private static int room(Ground line, BlockPos cell) {
        int y = cell.getY();
        while (y < Math.min(line.roof(), HuecoMundoPlan.HEIGHT) && open(cell.getX(), y, cell.getZ())) {
            y++;
        }
        return y - cell.getY();
    }

    /** How many cells of its ground this palace lays of each kind. */
    private static Map<HuecoMundoPlan.Hall, Integer> kinds(HuecoMundoPlan.Palace palace) {
        Map<HuecoMundoPlan.Hall, Integer> kinds = new EnumMap<>(HuecoMundoPlan.Hall.class);
        BlockPos.betweenClosedStream(palace.ground()).forEach(cell -> {
            HuecoMundoPlan.Hall kind = palace.at(cell.getX(), cell.getY(), cell.getZ());
            if (kind != null) {
                kinds.merge(kind, 1, Integer::sum);
            }
        });
        return kinds;
    }

    // ---- G1. Where each lies ----

    /**
     * Test G1. Each region holds the cells at its edges it should: under the floor, y 81 to 94 over a column inside the
     * dome; under the dome, from y 96 to under 62 from its centre; on the dome, 64 or more from it inside its foot, but not
     * in the fifth tower; on the grounds, from y 95 up, 64 or more from it and inside the wall, however high. A palace given
     * no Lays lays nothing, and one that would lay stone everywhere lays it only on its ground and its way in.
     * Every palace of the table has its line, by the same box and region, and lays only cells of its region that neither
     * the shell nor the halls lay, those under the dome 2 or more inside the lining; but its way in may also cut the
     * halls' floor through its plain tiles, and lies in the ground's own chunks, by which the stamp goes, in no column of
     * the court, wake spots and all, a corridor or the meeting hall, nor on another ground. One onto the dome, over the
     * court, may cut the fifth tower's wall and the throne room's lining instead, and no more. Every ground's post and arena
     * lie in its region, those under the dome on a box from y 96 over a floor 2 inside the lining, the one under the floor
     * between the cavern's ceiling and the floor's top course, the one on the dome above every hall, those on the grounds
     * from the sand's top course up; a box's upper corners may leave the dome, as three of the Sexta's do, its palace's at
     * keeping its cells inside. Every ground but one on the dome lies 1 or more columns clear of the court, a corridor's
     * walls, the meeting hall and the wake spots, and 2 of the residents' chunk; and every two grounds' boxes are 1 or more
     * apart.
     */
    @GameTest(template = "empty")
    public static void everyGroundLiesClearInItsRegion(GameTestHelper helper) {
        HuecoMundoPlan.Region floor = HuecoMundoPlan.Region.UNDER_FLOOR, dome = HuecoMundoPlan.Region.UNDER_DOME,
                onDome = HuecoMundoPlan.Region.ON_DOME, grounds = HuecoMundoPlan.Region.ON_GROUNDS;
        for (Edge edge : List.of(
                new Edge(floor, 0, 80, 0, false, "the cavern's ceiling"), new Edge(floor, 0, 81, 0, true, "the crust's foot"),
                new Edge(floor, 0, 94, 0, true, "the crust's top"), new Edge(floor, 0, 95, 0, false, "the floor's course"),
                new Edge(floor, 59, 90, 0, true, "a column whose floor cell is 61.5 from the dome's centre"),
                new Edge(floor, 60, 90, 0, false, "a column whose floor cell is 62.5 from it, outside the dome"),
                new Edge(dome, 0, 95, 0, false, "the floor's course"), new Edge(dome, 0, 96, 0, true, "the floor's top"),
                new Edge(dome, 0, 141, 0, true, "a cell 61.5 from the dome's centre"),
                new Edge(dome, 59, 97, 1, false, "a cell 62.04 from it, the dome's own"),
                new Edge(onDome, 10, 142, 0, false, "a cell 63.4 from the dome's centre, in its shell"),
                new Edge(onDome, 52, 116, 3, true, "a cell 64.04 from it, on its flank"),
                new Edge(onDome, 61, 140, 0, true, "a column 61.5 from the dome's axis, over its foot"),
                new Edge(onDome, 62, 140, 0, false, "a column 62.5 from its axis, past its foot"),
                new Edge(onDome, 10, 144, 0, true, "a column 10.5 from its axis, past the fifth tower"),
                new Edge(onDome, 9, 144, 0, false, "the fifth tower's wall"),
                new Edge(onDome, 0, 144, 0, false, "the throne room's floor"),
                new Edge(grounds, 61, 96, 0, false, "a cell 63.7 from the dome's centre, in its foot"),
                new Edge(grounds, 62, 96, 0, true, "a cell 64.6 from it, on the sand beside its foot"),
                new Edge(grounds, 0, 96, 119, true, "a column 119.5 from the axis, inside the wall"),
                new Edge(grounds, 0, 96, 120, false, "the wall's inmost column"),
                new Edge(grounds, 50, 95, 80, true, "the sand's top course"),
                new Edge(grounds, 50, 94, 80, false, "the course under it"),
                new Edge(grounds, 63, 255, 93, true, "the highest cell over the far corner of Harribel's court"))) {
            helper.assertTrue(edge.region().holds(edge.x(), edge.y(), edge.z()) == edge.holds(), edge.region() + " "
                    + (edge.holds() ? "leaves out " : "holds ") + edge.what() + " (" + edge.x() + ", " + edge.y() + ", "
                    + edge.z() + ")");
        }
        BoundingBox spare = new BoundingBox(0, 100, 0, 2, 102, 2);
        HuecoMundoPlan.Palace bare = new HuecoMundoPlan.Palace("bare", "a bare ground", spare, dome, null);
        HuecoMundoPlan.Palace solid = new HuecoMundoPlan.Palace("solid", "a solid ground", spare,
                new BoundingBox(3, 99, 0, 4, 99, 0), dome, (x, y, z) -> HuecoMundoPlan.Hall.STONE);
        helper.assertTrue(BlockPos.betweenClosedStream(spare)
                        .allMatch(cell -> bare.at(cell.getX(), cell.getY(), cell.getZ()) == null),
                "a palace given no Lays lays a cell of its ground");
        helper.assertTrue(solid.at(0, 100, 0) == HuecoMundoPlan.Hall.STONE && solid.at(2, 102, 2) == HuecoMundoPlan.Hall.STONE
                        && solid.at(4, 99, 0) == HuecoMundoPlan.Hall.STONE
                        && Stream.of(new BlockPos(-1, 100, 0), new BlockPos(3, 102, 2), new BlockPos(0, 99, 0),
                                new BlockPos(2, 103, 2), new BlockPos(0, 100, -1), new BlockPos(2, 102, 3))
                        .allMatch(cell -> solid.at(cell.getX(), cell.getY(), cell.getZ()) == null),
                "a palace that would lay stone everywhere lays it off its ground " + spare + " and way, or not at a corner");

        for (HuecoMundoPlan.Palace palace : HuecoMundoPlan.Palace.ALL) {
            Ground line = line(palace.id());
            helper.assertTrue(line != null && line.box().equals(palace.ground()) && line.region() == palace.region(),
                    palace.id() + " has no line of the ground table, or one of another box or region");
            BoundingBox box = palace.box(), ground = palace.ground(), way = palace.way();
            for (BlockPos cell : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(),
                    box.maxZ())) {
                int x = cell.getX(), y = cell.getY(), z = cell.getZ();
                HuecoMundoPlan.Hall kind = palace.at(x, y, z), hall = HuecoMundoPlan.hallsAt(x, y, z);
                boolean through = !ground.isInside(cell) && y == HuecoMundoPlan.FLOOR_Y && hall == HuecoMundoPlan.Hall.TILES;
                // Into the fifth tower: its own wall over the dome, or the sky that lines the throne room, cut away.
                boolean tower = palace.region() == onDome && way != null && way.isInside(cell)
                        && kind == HuecoMundoPlan.Hall.CUT && y >= HuecoMundoPlan.DOME_TOP_Y
                        && HuecoMundoPlan.radius(x, z) < HuecoMundoPlan.FIFTH_TOWER_RADIUS
                        && (hall == HuecoMundoPlan.Hall.SKY || HuecoMundoPlan.shellAt(x, y, z) != null);
                helper.assertTrue(kind == null || tower || (through || palace.region().holds(x, y, z) && hall == null)
                                && HuecoMundoPlan.shellAt(x, y, z) == null
                                && (palace.region() != HuecoMundoPlan.Region.UNDER_DOME
                                || HuecoMundoPlan.fromDomeCentre(x, y, z) <= HuecoMundoPlan.LINING_RADIUS - 2),
                        palace.id() + " lays " + kind + " at " + cell.toShortString() + ", out of its region or another's");
            }
            helper.assertTrue(way == null || box.minX() >> 4 == ground.minX() >> 4 && box.maxX() >> 4 == ground.maxX() >> 4
                            && box.minZ() >> 4 == ground.minZ() >> 4 && box.maxZ() >> 4 == ground.maxZ() >> 4
                            && (palace.region() == onDome || gap(way, (x, z) -> HuecoMundoPlan.inCourt(x, z)
                            || HuecoMundoPlan.inCorridor(x, z) || HuecoMundoPlan.underMeetingHall(x, z)) >= 0)
                            && LINES.stream().noneMatch(other -> other != line && other.box().intersects(way)),
                    palace.id() + "'s way in " + way + " leaves its ground's chunks, or meets the court, an arm or a ground");
        }
        for (Ground line : LINES) {
            BoundingBox box = line.box();
            HuecoMundoPlan.Region region = line.region();
            BlockPos post = BlockPos.containing(line.post());
            List<BlockPos> arena = arena(line);
            helper.assertTrue(box.isInside(post) && region.holds(post.getX(), post.getY(), post.getZ()) && !arena.isEmpty()
                            && arena.stream().allMatch(cell -> region.holds(cell.getX(), cell.getY(), cell.getZ())),
                    line.id() + "'s post or arena lies outside its box or its region, " + region);
            boolean layer = switch (region) {
                case UNDER_DOME -> box.minY() >= HuecoMundoPlan.LEVEL_Y && arena.stream().allMatch(cell -> HuecoMundoPlan
                        .fromDomeCentre(cell.getX(), box.minY(), cell.getZ()) <= HuecoMundoPlan.LINING_RADIUS - 2);
                case UNDER_FLOOR -> box.minY() > HuecoMundoPlan.CAVERN_CEILING_Y && box.maxY() < HuecoMundoPlan.FLOOR_Y;
                case ON_DOME -> box.minY() > HuecoMundoPlan.HALL_TOP_Y;
                case ON_GROUNDS -> box.minY() >= HuecoMundoPlan.FLOOR_Y;
            };
            helper.assertTrue(layer, line.id() + "'s box " + box + " is not where " + region + " lays");
            if (region != HuecoMundoPlan.Region.ON_DOME) {
                int court = gap(box, HuecoMundoPlan::inCourt), corridor = gap(box, HuecoMundoPlan::inCorridor);
                int hall = gap(box, HuecoMundoPlan::underMeetingHall), wake = gap(box, (x, z) -> LasNoches.WAKE_SPOTS
                        .stream().anyMatch(spot -> Mth.floor(spot.x) == x && Mth.floor(spot.z) == z));
                int residents = gap(box, (x, z) -> x >> 4 == LasNochesLifeTests.RESIDENTS.x
                        && z >> 4 == LasNochesLifeTests.RESIDENTS.z);
                helper.assertTrue(court >= 1 && corridor >= 1 && hall >= 1 && wake >= 1 && residents >= RESIDENTS_CLEAR,
                        line.id() + " lies " + court + " clear of the court, " + corridor + " of a corridor's walls, "
                                + hall + " of the meeting hall, " + wake + " of a wake spot and " + residents
                                + " of the residents' chunk");
            }
        }
        for (int i = 0; i < LINES.size(); i++) {
            for (Ground other : LINES.subList(i + 1, LINES.size())) {
                helper.assertFalse(LINES.get(i).box().inflatedBy(1).intersects(other.box()),
                        LINES.get(i).id() + "'s ground and " + other.id() + "'s meet");
            }
        }
        helper.succeed();
    }

    // ---- G2. The room on each ----

    /**
     * Test G2. Every ground's arena is 20 or more across, a ring of it starting past the fifth tower, and lies in its box;
     * its post stands on its arena; over its post and over its arena's open cell farthest from the dome's axis, where the
     * lining hangs lowest, stand its Espada's tallest form and 4 more, under the shell, the halls, each palace of the table
     * and the line's own roof; the Sexta's line gives Grimmjow's own height, Aaroniero's gives Glotonería's, over his sealed
     * one, and Szayelaporro's and Zommari's their released ones'; sealed, all are Grimmjow's. Nnoitra's at his released
     * size and Yammy's at his own, over their types' heights, are no less. The farthest cell's rule is pinned on Yammy's
     * rooms, the tallest's: 37 open over his post and 22 over his farthest cell, as worked out from the tables. Harribel's
     * court lays its 244 cells, counted by kind; every column within 10 of her post is open over the floor, so her arena
     * is 20 across though the tower and her stones stand in its box; and 735 of the box's 784 are open. Kills: her post
     * moved, a stone or the tower nearer it, a stone moved into the tower or gone, a round of another width, one with no
     * ring or cut deeper.
     */
    @GameTest(template = "empty")
    public static void everyGroundHasRoomForItsEspada(GameTestHelper helper) {
        float grimmjow = ModEntities.GRIMMJOW.get().getHeight();
        Ground sexta = line(HuecoMundoPlan.Palace.SEXTA.id());
        helper.assertTrue(sexta != null && Math.abs(sexta.tallest() - grimmjow) < 1.0E-6,
                "the Sexta's line gives " + (sexta == null ? "nothing" : sexta.tallest()) + ", not Grimmjow's height "
                        + grimmjow);
        float aaroniero = ModEntities.AARONIERO.get().getHeight();
        Ground noveno = line(HuecoMundoPlan.Palace.AARONIERO.id());
        helper.assertTrue(noveno != null && aaroniero == grimmjow && noveno.tallest() == Aaroniero.GREAT_HEIGHT,
                "Aaroniero is " + aaroniero + " tall, then " + Aaroniero.GREAT_HEIGHT + ", and his line gives "
                        + (noveno == null ? "nothing" : noveno.tallest()));
        float szayelaporro = ModEntities.SZAYELAPORRO.get().getHeight();
        Ground octava = line(HuecoMundoPlan.Palace.LABORATORY.id());
        helper.assertTrue(octava != null && szayelaporro == grimmjow
                        && Math.abs(octava.tallest() - Szayelaporro.RELEASED_HEIGHT) < 1.0E-6, "Szayelaporro is "
                + szayelaporro + " tall, and his line gives " + (octava == null ? "nothing" : octava.tallest()));
        float zommari = ModEntities.ZOMMARI.get().getHeight();
        Ground septima = line(HuecoMundoPlan.Palace.ZOMMARI.id());
        helper.assertTrue(septima != null && zommari == grimmjow
                        && Math.abs(septima.tallest() - Zommari.RELEASED_HEIGHT) < 1.0E-6, "Zommari is " + zommari
                + " tall, and his line gives " + (septima == null ? "nothing" : septima.tallest()));
        float nnoitra = ModEntities.NNOITRA.get().getHeight() * Nnoitra.RELEASED_SIZE;
        Ground quinto = line(HuecoMundoPlan.Palace.NNOITRA.id());
        helper.assertTrue(quinto != null && nnoitra > grimmjow * Nnoitra.SIZE && quinto.tallest() >= nnoitra,
                "Nnoitra is " + nnoitra + " tall released, and his line gives "
                        + (quinto == null ? "nothing" : quinto.tallest()));
        Ground crown = line(HuecoMundoPlan.Palace.CROWN.id());
        helper.assertTrue(crown != null && ModEntities.ULQUIORRA.get().getHeight() == grimmjow && crown.tallest() >= grimmjow,
                "Ulquiorra is not as tall as Grimmjow, or his line gives less");
        Ground tercera = line(HuecoMundoPlan.Palace.HARRIBEL.id());
        helper.assertTrue(tercera != null && ModEntities.HARRIBEL.get().getHeight() == grimmjow
                && tercera.tallest() >= grimmjow, "Harribel is not as tall as Grimmjow, or her line gives less");
        Ground segunda = line(HuecoMundoPlan.Palace.BARAGGAN.id());
        helper.assertTrue(segunda != null && ModEntities.BARAGGAN.get().getHeight() == grimmjow
                && segunda.tallest() >= grimmjow, "Baraggan is not as tall as Grimmjow, or his line gives less");
        Ground primera = line(HuecoMundoPlan.Palace.STARRK.id());
        helper.assertTrue(primera != null && ModEntities.STARRK.get().getHeight() == grimmjow
                && primera.tallest() >= grimmjow, "Starrk is not as tall as Grimmjow, or his line gives less");
        for (Ground line : LINES) {
            BoundingBox box = line.box();
            int out = line.from() + line.across();
            boolean fits = line.from() == 0 ? box.getXSpan() >= line.across() && box.getZSpan() >= line.across()
                    : line.from() >= HuecoMundoPlan.FIFTH_TOWER_RADIUS && BlockPos.betweenClosedStream(-out, 0, -out, out,
                            0, out).allMatch(column -> HuecoMundoPlan.radius(column.getX(), column.getZ()) >= out
                            || HuecoMundoPlan.radius(column.getX(), column.getZ()) < line.from()
                            || column.getX() >= box.minX() && column.getX() <= box.maxX() && column.getZ() >= box.minZ()
                            && column.getZ() <= box.maxZ());
            BlockPos post = BlockPos.containing(line.post()), far = farthest(line);
            int overPost = room(line, post), overFar = room(line, far);
            double needs = line.tallest() + HEADROOM;
            helper.assertTrue(line.across() >= 20 && fits && arena(line).contains(post) && overPost >= needs
                            && overFar >= needs,
                    line.id() + "'s arena is " + line.across() + " across" + (fits ? "" : ", past its box") + ", with "
                            + overPost + " open over its post and " + overFar + " over " + far.toShortString()
                            + ", where its Espada needs " + needs);
        }
        Ground yammy = line("yammy_rooms");
        float tall = ModEntities.YAMMY.get().getHeight() * Yammy.SIZE;
        helper.assertTrue(yammy != null && tall > grimmjow * Nnoitra.SIZE && yammy.tallest() >= tall, "Yammy is " + tall
                + " tall, no more than Nnoitra sealed, or his line gives less");
        int yammyPost = yammy == null ? -1 : room(yammy, BlockPos.containing(yammy.post()));
        int yammyFar = yammy == null ? -1 : room(yammy, farthest(yammy));
        helper.assertTrue(yammyPost == 37 && yammyFar == 22, "Yammy's rooms leave " + yammyPost + " open over his post and "
                + yammyFar + " over his farthest cell, not 37 and 22");
        HuecoMundoPlan.Palace court = HuecoMundoPlan.Palace.HARRIBEL;
        Map<HuecoMundoPlan.Hall, Integer> kinds = kinds(court);
        Vec3 middle = HuecoMundoPlan.HARRIBEL_POST;
        List<BlockPos> shut = arena(line(court.id())).stream()
                .filter(cell -> !open(cell.getX(), cell.getY(), cell.getZ())).toList();
        helper.assertTrue(middle.equals(new Vec3(50.0, 96.0, 80.0)) && kinds.equals(Map.of(HuecoMundoPlan.Hall.TILES, 156,
                        HuecoMundoPlan.Hall.TRIM, 52, HuecoMundoPlan.Hall.STONE, 24, HuecoMundoPlan.Hall.LAMP, 12))
                        && shut.size() == 49 && shut.stream().allMatch(cell -> Math.hypot(cell.getX() + 0.5 - middle.x,
                        cell.getZ() + 0.5 - middle.z) >= 10.0), "Harribel's court lays " + kinds + " about " + middle
                        + ", and " + shut + " are shut, not 49 columns 10 or more from her post");
        helper.succeed();
    }

    /**
     * Test G2b. Baraggan's hall lays its 684 cells, counted by kind, its bone vanilla's, and is alike on either side of its
     * middle line. On that line he sits on the seat, facing down the hall, the footstool and the dais before him and the back
     * behind him; and at his feet's height 715 of the box's 784 columns are open. Kills: his post moved or turned, or still
     * on the dais, where he stood; a pillar, an arm or a lamp gone; the throne's bone or its footstool left out, as an
     * old world is laid but once; the hall a row or a column off.
     */
    @GameTest(template = "empty")
    public static void theTableHoldsHisHall(GameTestHelper helper) {
        HuecoMundoPlan.Palace hall = HuecoMundoPlan.Palace.BARAGGAN;
        Map<HuecoMundoPlan.Hall, Integer> kinds = kinds(hall);
        helper.assertTrue(kinds.equals(Map.of(HuecoMundoPlan.Hall.TILES, 366, HuecoMundoPlan.Hall.TRIM, 130,
                        HuecoMundoPlan.Hall.STONE, 116, HuecoMundoPlan.Hall.SLAB, 36, HuecoMundoPlan.Hall.LAMP, 26,
                        HuecoMundoPlan.Hall.BONE, 10))
                        && LasNochesHallsPiece.state(HuecoMundoPlan.Hall.BONE).is(Blocks.BONE_BLOCK),
                "Baraggan's hall lays " + kinds + ", or its bone is another block");
        helper.assertTrue(BlockPos.betweenClosedStream(hall.ground()).allMatch(cell -> hall.at(cell.getX(), cell.getY(),
                cell.getZ()) == hall.at(cell.getX(), cell.getY(), -161 - cell.getZ())), "the hall's two sides differ");
        Vec3 post = HuecoMundoPlan.BARAGGAN_POST;
        List<HuecoMundoPlan.Hall> behind = Stream.of(new BlockPos(48, 96, -80), new BlockPos(49, 97, -80),
                        new BlockPos(50, 97, -80), new BlockPos(51, 97, -80), new BlockPos(52, 98, -80))
                .map(cell -> hall.at(cell.getX(), cell.getY(), cell.getZ())).toList();
        long shut = arena(line(hall.id())).stream().filter(cell -> !open(cell.getX(), cell.getY(), cell.getZ())).count();
        helper.assertTrue(post.equals(new Vec3(51.0, 98.0, -80.0)) && HuecoMundoPlan.BARAGGAN_YAW == 90.0F
                        && behind.equals(List.of(HuecoMundoPlan.Hall.TILES, HuecoMundoPlan.Hall.SLAB,
                        HuecoMundoPlan.Hall.TRIM, HuecoMundoPlan.Hall.TRIM, HuecoMundoPlan.Hall.STONE)) && shut == 69,
                "Baraggan sits at " + post + ", among " + behind + ", with " + shut + " columns shut, not 69");
        helper.succeed();
    }

    /**
     * Test G2c. Starrk's ground lays its 228 cells, counted by kind, its cushions vanilla's grey wool, each where {@link
     * #RIBS} draws it: its southern half is its northern one's mirror, but with no rib in the great tower's corner, and
     * nothing is laid in the sand. He stands on the bed, facing east, the bolster behind him; and at his feet's height
     * 701 of the box's 784 columns are open. Kills: his post moved or turned; a rib a column off, a course higher or lower,
     * left out or in the tower's corner; the rim, a lamp or the bolster gone, or the bolster before the bed; another wool.
     */
    @GameTest(template = "empty")
    public static void theTableHoldsHisGround(GameTestHelper helper) {
        HuecoMundoPlan.Palace ground = HuecoMundoPlan.Palace.STARRK;
        Map<HuecoMundoPlan.Hall, Integer> kinds = kinds(ground);
        helper.assertTrue(kinds.equals(Map.of(HuecoMundoPlan.Hall.BONE, 112, HuecoMundoPlan.Hall.SOFT, 60,
                        HuecoMundoPlan.Hall.SLAB, 32, HuecoMundoPlan.Hall.CUSHION, 20, HuecoMundoPlan.Hall.LAMP, 4))
                        && LasNochesHallsPiece.state(HuecoMundoPlan.Hall.CUSHION).is(Blocks.GRAY_WOOL),
                "Starrk's ground lays " + kinds + ", or its cushions are another block");
        for (BlockPos cell : BlockPos.betweenClosed(-64, 95, -94, -37, 98, -67)) {
            int x = cell.getX(), z = cell.getZ(), up = cell.getY() - 96, row = Math.min(z, -161 - z) + 91;
            boolean off = row < 0 || x < -61 || x > -40 || x < -56 && z > -75;
            List<HuecoMundoPlan.Hall> column = MARKS.get(off ? '.' : RIBS.get(row).charAt(x + 61));
            HuecoMundoPlan.Hall kind = ground.at(x, cell.getY(), z);
            helper.assertTrue(kind == (up >= 0 && up < column.size() ? column.get(up) : null),
                    "Starrk's ground lays " + kind + " at " + cell.toShortString() + ", in a column of " + column);
        }
        Vec3 post = HuecoMundoPlan.STARRK_POST;
        long shut = arena(line(ground.id())).stream().filter(cell -> !open(cell.getX(), cell.getY(), cell.getZ())).count();
        helper.assertTrue(post.equals(new Vec3(-50.0, 97.0, -80.0)) && HuecoMundoPlan.STARRK_YAW == -90.0F
                        && ground.at(-50, 96, -80) == HuecoMundoPlan.Hall.CUSHION
                        && ground.at(-53, 97, -80) == HuecoMundoPlan.Hall.CUSHION && shut == 83, "Starrk stands at " + post
                + ", facing " + HuecoMundoPlan.STARRK_YAW + ", off his bed, or " + shut + " columns are shut, not 83");
        helper.succeed();
    }

    // ---- G3. Each ground its palace's ----

    /** The bound a ground's circle should reach, worked out here: its box's farthest corner from its post, up, and 2. */
    private static int farthestCorner(EspadaGround ground) {
        BoundingBox box = ground.box();
        double far = 0.0;
        for (int x : new int[] {box.minX(), box.maxX() + 1}) {
            for (int z : new int[] {box.minZ(), box.maxZ() + 1}) {
                far = Math.max(far, Math.hypot(x - ground.post().x, z - ground.post().z));
            }
        }
        return (int) Math.ceil(far) + 2;
    }

    /**
     * Test G3. Every kept Espada's ground, as the keepers list them, is his palace's ground and region, his palace a row
     * of the table and, unless bare, a laid one, and it is his row's; the ledger lists the three other bosses, then the
     * keepers in their order, each by his id; his post is on his ground in Hueco Mundo alone and on some Espada's ground,
     * the column just west of his box not on his. A ground holds a cell only in its box's columns, from its floor up and
     * in its region: over the Sexta's columns and the ring 1 past them, his holds every cell the dome encloses in his
     * columns and no other, so not y 95 under his post but y 96; the laboratory's line holds a cell of the crust under
     * his dais that his does not, and his the cell over it that the laboratory's does not; and the crown's line, on the
     * dome, holds its floor and its post but not the cavern under them, which its region holds. Each ground's bound is
     * its box's farthest corner from its post's exact point, rounded up, and 2 more, worked out here: the Sexta's 24, the
     * laboratory's 19, the crown's 61, and 28 for the Sexta's palace with a post at (-19.5, 97, 34.5), near its box's
     * south-east corner. No wake spot is on any ground. Kills: the floor, the region or any side of the columns dropped
     * from holds, a top given it, the dimension unasked; a bound from the near or the far side alone, the post's block or
     * without its 2; a keeper or a row out of the other's list, the table or the ledger, and the ledger's order changed.
     */
    @GameTest(template = "empty")
    public static void everyGroundIsItsPalaces(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper), here = helper.getLevel();
        List<EspadaKeeper> keepers = EspadaKeeper.all();
        helper.assertTrue(!keepers.isEmpty() && NamedEspada.rows().stream().allMatch(row -> keepers.stream()
                        .filter(keeper -> keeper.ground() == row.ground()).count() == 1)
                        && keepers.stream().allMatch(keeper -> NamedEspada.rows().stream()
                        .anyMatch(row -> row.ground() == keeper.ground())),
                "the keepers' grounds are not the rows', one each");
        List<String> listed = BossLedger.bosses().stream().map(boss -> boss.id()).toList();
        List<String> order = Stream.of(Stream.of("shrieker", "grand_fisher", "runuganga"),
                EspadaKeeper.kept().stream().map(EspadaKeeper::id),
                SternritterKeeper.all().stream().map(SternritterKeeper::id)).flatMap(ids -> ids).toList();
        helper.assertTrue(listed.equals(order), "the ledger lists " + listed + ", not " + order);
        for (EspadaKeeper keeper : EspadaKeeper.kept()) {
            EspadaGround ground = keeper.ground();
            HuecoMundoPlan.Palace palace = ground.palace();
            helper.assertTrue(HuecoMundoPlan.Palace.ALL.contains(palace), keeper.id() + "'s palace is no row of the table");
            helper.assertTrue(palace.bare() || HuecoMundoPlan.Palace.LAID.contains(palace),
                    keeper.id() + "'s palace lays cells but is not among the laid palaces");
            BoundingBox box = ground.box();
            BlockPos post = BlockPos.containing(ground.post());
            helper.assertTrue(box == palace.ground() && ground.region() == palace.region()
                            && BossLedger.boss(keeper.id()) == keeper,
                    keeper.id() + "'s ground is not his palace's, or the ledger lists another under his id");
            helper.assertTrue(ground.holds(hueco, post) && !ground.holds(here, post) && EspadaGround.onAny(hueco, post)
                            && !ground.holds(hueco, new BlockPos(box.minX() - 1, post.getY(), post.getZ())),
                    keeper.id() + "'s post is not on his ground in Hueco Mundo alone, or the column west of his box is");
            helper.assertTrue(ground.bound() == farthestCorner(ground),
                    keeper.id() + "'s bound is " + ground.bound() + ", not his farthest corner's " + farthestCorner(ground));
        }
        EspadaGround sexta = EspadaGround.SEXTA;
        BoundingBox dais = sexta.box();
        BlockPos stray = BlockPos.betweenClosedStream(dais.minX() - 1, HuecoMundoPlan.MIN_Y, dais.minZ() - 1,
                        dais.maxX() + 1, HuecoMundoPlan.HEIGHT - 1, dais.maxZ() + 1)
                .filter(cell -> sexta.holds(hueco, cell) != (cell.getX() >= dais.minX() && cell.getX() <= dais.maxX()
                        && cell.getZ() >= dais.minZ() && cell.getZ() <= dais.maxZ()
                        && HuecoMundoPlan.enclosed(cell.getX(), cell.getY(), cell.getZ())))
                .map(BlockPos::immutable).findFirst().orElse(null);
        BlockPos stand = BlockPos.containing(sexta.post());
        helper.assertTrue(stray == null && !sexta.holds(hueco, stand.atY(95)) && sexta.holds(hueco, stand.atY(96)),
                "over the Sexta's columns and the ring past them his ground is not what the dome encloses in them, at "
                        + stray + ", or it holds y 95 under his post or not y 96");
        Ground lab = line("szayelaporro_laboratory"), top = line("ulquiorra_crown");
        helper.assertTrue(lab != null && top != null, "the ground table has no laboratory's or crown's line");
        EspadaGround laboratory = ground(lab), crown = ground(top);
        EspadaGround far = new EspadaGround(HuecoMundoPlan.Palace.SEXTA, new Vec3(-19.5, 97.0, 34.5), 0.0F);
        helper.assertTrue(sexta.bound() == 24 && laboratory.bound() == 19 && crown.bound() == 61 && far.bound() == 28
                        && Stream.of(sexta, laboratory, crown, far).allMatch(each -> each.bound() == farthestCorner(each)),
                "the Sexta's, the laboratory's, the crown's and the far post's bounds are " + sexta.bound() + ", "
                        + laboratory.bound() + ", " + crown.bound() + " and " + far.bound() + ", not 24, 19, 61 and 28");
        BlockPos crust = new BlockPos(-20, 90, 30), over = new BlockPos(-20, 97, 30);
        helper.assertTrue(laboratory.holds(hueco, crust) && !sexta.holds(hueco, crust) && sexta.holds(hueco, over)
                        && !laboratory.holds(hueco, over),
                "the laboratory's ground and the Sexta's over it do not each hold only their own of " + crust.toShortString()
                        + " and " + over.toShortString());
        BlockPos cavern = new BlockPos(-30, 28, -30), floor = new BlockPos(-30, 137, -30);
        helper.assertTrue(HuecoMundoPlan.Region.ON_DOME.holds(cavern.getX(), cavern.getY(), cavern.getZ())
                        && !crown.holds(hueco, cavern) && crown.holds(hueco, floor)
                        && crown.holds(hueco, BlockPos.containing(crown.post())) && !crown.holds(here, floor),
                "the crown's ground holds the cavern under it at " + cavern.toShortString() + ", or not its floor at "
                        + floor.toShortString() + " or its post, or holds out of Hueco Mundo");
        helper.assertFalse(LasNoches.WAKE_SPOTS.stream().anyMatch(spot -> EspadaGround.onAny(hueco,
                BlockPos.containing(spot))), "a wake spot is on an Espada's ground");
        helper.succeed();
    }
}
