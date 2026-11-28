package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import io.github.masteryoga1.bleach.world.LasNochesResidents;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Sexta's palace in Las Noches: its table, where it stands under the dome, and the light and air it leaves.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SextaPalaceTests {
    private SextaPalaceTests() {
    }

    // ---- Shared helpers ----

    /** A cell worked by hand, and what the palace lays there; null for nothing. */
    private record Cell(int x, int y, int z, @Nullable HuecoMundoPlan.Hall kind) {
    }

    /** Whether this cell over the floor is air once the shell, the halls and the palace are laid over the level ground. */
    private static boolean open(int x, int y, int z) {
        HuecoMundoPlan.Hall hall = HuecoMundoPlan.hallsAt(x, y, z);
        return y > HuecoMundoPlan.FLOOR_Y && HuecoMundoPlan.sextaPalaceAt(x, y, z) == null
                && (hall == HuecoMundoPlan.Hall.CUT || hall == null && HuecoMundoPlan.shellAt(x, y, z) == null);
    }

    // ---- P1. The table ----

    /**
     * Test P1. The palace follows its table: hand-worked cells of the dais, the tower and the hall, the count of each kind,
     * its box tight about it, every cell 2 or more inside the lining and none the shell or the halls lay, no wall of the
     * halls within 1 of its ground and the court 1 clear, every column of its ground solid at the floor's height, so no
     * resident is made there, the wake spots and the residents' centres 16 or more off, and its post and its tower's top
     * open to stand on under the lining.
     */
    @GameTest(template = "empty")
    public static void sextaPalaceFollowsItsTable(GameTestHelper helper) {
        HuecoMundoPlan.Hall stone = HuecoMundoPlan.Hall.STONE, tiles = HuecoMundoPlan.Hall.TILES,
                trim = HuecoMundoPlan.Hall.TRIM, sky = HuecoMundoPlan.Hall.SKY, slab = HuecoMundoPlan.Hall.SLAB;
        for (Cell cell : List.of(
                // The dais: a slab's step at its rim, sky inlaid every 4 and ringing the tower's foot, tiles between.
                new Cell(-18, 96, 17, slab), new Cell(-38, 96, 37, slab), new Cell(-28, 96, 19, sky),
                new Cell(-25, 96, 21, sky), new Cell(-30, 96, 20, tiles), new Cell(-17, 96, 20, null),
                // The tower: stone, its dark band and its capping tiles under 129; round, so its corners stay open.
                new Cell(-21, 97, 21, stone), new Cell(-21, 124, 21, trim), new Cell(-21, 123, 21, stone),
                new Cell(-21, 128, 21, tiles), new Cell(-21, 129, 21, null), new Cell(-24, 100, 18, null),
                // The hall: its wall, band and roof, the air under the roof, and its two doors to their tops and sides.
                new Cell(-35, 100, 30, stone), new Cell(-35, 107, 30, trim), new Cell(-35, 110, 30, tiles),
                new Cell(-30, 109, 29, tiles), new Cell(-30, 108, 29, null), new Cell(-30, 102, 24, null),
                new Cell(-30, 103, 24, stone), new Cell(-25, 97, 29, null), new Cell(-25, 97, 26, stone),
                new Cell(-25, 102, 29, null), new Cell(-25, 103, 29, stone), new Cell(-25, 102, 32, stone),
                new Cell(-33, 97, 24, stone), new Cell(-32, 97, 24, null), new Cell(-28, 97, 24, null),
                new Cell(-27, 97, 24, stone),
                // Open: the post's cell, and the dais beyond the hall.
                new Cell(-30, 97, 20, null), new Cell(-38, 97, 37, null))) {
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.sextaPalaceAt(cell.x(), cell.y(), cell.z());
            helper.assertTrue(kind == cell.kind(), cell + " holds " + kind);
        }

        BoundingBox ground = HuecoMundoPlan.SEXTA_GROUND, near = ground.inflatedBy(1);
        Map<HuecoMundoPlan.Hall, Integer> kinds = new EnumMap<>(HuecoMundoPlan.Hall.class);
        int[] faces = new int[6];
        double furthest = 0.0;
        for (BlockPos cell : BlockPos.betweenClosed(near.minX(), near.minY(), near.minZ(), near.maxX(), near.maxY(),
                near.maxZ())) {
            int x = cell.getX(), y = cell.getY(), z = cell.getZ();
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.sextaPalaceAt(x, y, z), hall = HuecoMundoPlan.hallsAt(x, y, z);
            // Of the halls, only their floor and the lining stand within 1 of its ground: no corridor, hall or tower foot.
            helper.assertTrue(y == HuecoMundoPlan.FLOOR_Y || hall == null || hall == sky,
                    "the halls lay " + hall + " at " + cell.toShortString() + ", within 1 of the palace's ground");
            if (kind == null) {
                continue;
            }
            helper.assertTrue(ground.isInside(cell) && hall == null && HuecoMundoPlan.shellAt(x, y, z) == null,
                    "the palace lays " + kind + " at " + cell.toShortString() + ", outside its ground or over another's");
            kinds.merge(kind, 1, Integer::sum);
            furthest = Math.max(furthest, HuecoMundoPlan.fromDomeCentre(x, y, z));
            faces[0] += x == ground.minX() ? 1 : 0;
            faces[1] += x == ground.maxX() ? 1 : 0;
            faces[2] += y == ground.minY() ? 1 : 0;
            faces[3] += y == ground.maxY() ? 1 : 0;
            faces[4] += z == ground.minZ() ? 1 : 0;
            faces[5] += z == ground.maxZ() ? 1 : 0;
        }
        helper.assertTrue(kinds.equals(Map.of(stone, 1_236, tiles, 627, trim, 144, sky, 40, slab, 80)),
                "the palace lays " + kinds);
        helper.assertTrue(IntStream.of(faces).allMatch(face -> face > 0),
                "the palace's ground is wider than it is: no cell on a face of " + ground);
        // Its highest corner, the tower's top at its outer edge, stands 58.4 from the dome's centre; the lining is at 61.
        helper.assertTrue(furthest <= HuecoMundoPlan.LINING_RADIUS - 2,
                "a cell of the palace lies " + furthest + " from the dome's centre, within 2 of the lining");
        helper.assertTrue(ground.maxX() < -HuecoMundoPlan.COURT - 1 && ground.minZ() > HuecoMundoPlan.COURT,
                "the palace's ground " + ground + " is not 1 clear of the court");
        helper.assertTrue(BlockPos.betweenClosedStream(ground.minX(), ground.minY(), ground.minZ(), ground.maxX(),
                        ground.minY(), ground.maxZ())
                        .allMatch(cell -> HuecoMundoPlan.sextaPalaceAt(cell.getX(), cell.getY(), cell.getZ()) != null),
                "a column of the palace's ground is open at y " + ground.minY() + ", where a resident could be made");
        BoundingBox wide = ground.inflatedBy(16);
        Stream.concat(LasNoches.WAKE_SPOTS.stream(), Stream.of(LasNochesResidents.COURT, LasNochesResidents.FLOOR_CENTRE))
                .forEach(spot -> helper.assertFalse(wide.isInside(BlockPos.containing(spot)),
                        spot + " lies within 16 of the palace's ground"));

        // The post: on the dais's tiles before the hall's north door, facing north, with room over it; the tower's top:
        // the four cells about its axis, capped, with room over them under the lining.
        BlockPos post = BlockPos.containing(HuecoMundoPlan.SEXTA_POST);
        BoundingBox hall = HuecoMundoPlan.SEXTA_HALL;
        helper.assertTrue(HuecoMundoPlan.sextaPalaceAt(post.getX(), post.getY() - 1, post.getZ()) == tiles
                        && IntStream.range(0, 3).allMatch(up -> open(post.getX(), post.getY() + up, post.getZ()))
                        && post.getZ() < hall.minZ() && Math.abs(post.getX() - (hall.minX() + hall.maxX()) / 2)
                        <= HuecoMundoPlan.SEXTA_DOOR_HALF_WIDTH && HuecoMundoPlan.SEXTA_YAW == 180.0F,
                "the post " + HuecoMundoPlan.SEXTA_POST + " is not on the dais before the north door, facing north");
        BlockPos top = BlockPos.containing(HuecoMundoPlan.SEXTA_TOWER_TOP);
        for (BlockPos column : BlockPos.betweenClosed(top.getX() - 1, top.getY(), top.getZ() - 1, top.getX(), top.getY(),
                top.getZ())) {
            helper.assertTrue(HuecoMundoPlan.sextaPalaceAt(column.getX(), column.getY() - 1, column.getZ()) == tiles
                            && IntStream.range(0, 3).allMatch(up -> open(column.getX(), column.getY() + up, column.getZ())
                            && HuecoMundoPlan.enclosed(column.getX(), column.getY() + up, column.getZ())),
                    "the tower's top has no room to stand on at " + column.toShortString());
        }
        helper.succeed();
    }

    // ---- P2. Light and air ----

    /**
     * Test P2. The palace leaves its ground lit and open: block light spread from every cell of sky, the halls' and its
     * own, through the air once the shell, the halls and the palace stand, every other block they lay stopping it, slabs
     * too, is 7 or more on each open cell over a solid one within 2 of its ground, from the floor to the dais's top; and
     * air flooded in from the floor beyond it reaches every open cell of its ground under the dome, the hall's 972 under
     * its roof among them, through its doors.
     */
    @GameTest(template = "empty")
    public static void sextaPalaceIsLitAndOpen(GameTestHelper helper) {
        // Light from more than 8 off reaches no cell at 7, so 12 about the ground holds all that can.
        BoundingBox ground = HuecoMundoPlan.SEXTA_GROUND, box = ground.inflatedBy(12, 0, 12);
        int minX = box.minX(), minY = HuecoMundoPlan.FLOOR_Y, minZ = box.minZ();
        int sizeX = box.getXSpan(), sizeY = ground.maxY() + 2 - minY, sizeZ = box.getZSpan();
        int[] light = new int[sizeX * sizeY * sizeZ], queue = new int[light.length];
        boolean[] air = new boolean[light.length];
        int head = 0, tail = 0;
        for (int cell = 0; cell < light.length; cell++) {
            int x = cell / (sizeY * sizeZ) + minX, z = cell / sizeY % sizeZ + minZ, y = cell % sizeY + minY;
            air[cell] = open(x, y, z);
            if (HuecoMundoPlan.sextaPalaceAt(x, y, z) == HuecoMundoPlan.Hall.SKY
                    || HuecoMundoPlan.hallsAt(x, y, z) == HuecoMundoPlan.Hall.SKY) {
                light[cell] = 15;
                queue[tail++] = cell;
            }
        }
        int[][] sides = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        // Every source gives 15, so the first to reach a cell gives it its light.
        while (head < tail) {
            int cell = queue[head++], x = cell / (sizeY * sizeZ), z = cell / sizeY % sizeZ, y = cell % sizeY;
            for (int[] side : sides) {
                int nx = x + side[0], ny = y + side[1], nz = z + side[2], next = (nx * sizeZ + nz) * sizeY + ny;
                if (nx >= 0 && nx < sizeX && ny >= 0 && ny < sizeY && nz >= 0 && nz < sizeZ && air[next]
                        && light[next] == 0 && light[cell] > 1) {
                    light[next] = light[cell] - 1;
                    queue[tail++] = next;
                }
            }
        }
        int darkest = 15;
        BlockPos dimmest = null;
        BoundingBox near = ground.inflatedBy(2, 0, 2);
        for (BlockPos at : BlockPos.betweenClosed(near.minX(), HuecoMundoPlan.LEVEL_Y, near.minZ(), near.maxX(),
                HuecoMundoPlan.LEVEL_Y + 1, near.maxZ())) {
            int cell = ((at.getX() - minX) * sizeZ + at.getZ() - minZ) * sizeY + at.getY() - minY;
            if (air[cell] && !air[cell - 1] && light[cell] < darkest) {
                darkest = light[cell];
                dimmest = at.immutable();
            }
        }
        helper.assertTrue(darkest >= 7, "the floor about the palace is lit " + darkest + " at " + dimmest);

        // From the floor at the box's north-west corner, by the west corridor, well off the palace's ground.
        boolean[] reached = new boolean[air.length];
        head = 0;
        tail = 0;
        int start = HuecoMundoPlan.LEVEL_Y - minY;
        helper.assertTrue(air[start], "the flood's first cell is not open");
        reached[start] = true;
        queue[tail++] = start;
        while (head < tail) {
            int cell = queue[head++], x = cell / (sizeY * sizeZ), z = cell / sizeY % sizeZ, y = cell % sizeY;
            for (int[] side : sides) {
                int nx = x + side[0], ny = y + side[1], nz = z + side[2], next = (nx * sizeZ + nz) * sizeY + ny;
                if (nx >= 0 && nx < sizeX && ny >= 0 && ny < sizeY && nz >= 0 && nz < sizeZ && air[next]
                        && !reached[next]) {
                    reached[next] = true;
                    queue[tail++] = next;
                }
            }
        }
        BoundingBox hall = HuecoMundoPlan.SEXTA_HALL;
        int shut = 0, inside = 0;
        for (BlockPos at : BlockPos.betweenClosed(ground.minX(), ground.minY(), ground.minZ(), ground.maxX(), ground.maxY(),
                ground.maxZ())) {
            int cell = ((at.getX() - minX) * sizeZ + at.getZ() - minZ) * sizeY + at.getY() - minY;
            // Past the dome's tiles over the ground's far corners lies the open air outside, which no flood inside reaches.
            shut += air[cell] && !reached[cell] && HuecoMundoPlan.enclosed(at.getX(), at.getY(), at.getZ()) ? 1 : 0;
            inside += reached[cell] && at.getX() > hall.minX() && at.getX() < hall.maxX() && at.getZ() > hall.minZ()
                    && at.getZ() < hall.maxZ() && at.getY() < hall.maxY() - 1 ? 1 : 0;
        }
        helper.assertTrue(shut == 0 && inside == 972,
                shut + " open cells of the palace's ground are shut in, and " + inside + " of the hall's 972 reached");
        helper.succeed();
    }
}
