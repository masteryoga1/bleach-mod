package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModWorldgen;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import io.github.masteryoga1.bleach.world.LasNochesResidents;
import io.github.masteryoga1.bleach.world.gen.LasNochesHallsPiece;
import io.github.masteryoga1.bleach.world.gen.PalacePiece;
import io.github.masteryoga1.bleach.world.gen.PalaceStructure;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Sexta's palace in Las Noches: its table, where it stands under the dome, and the light and air it leaves; laid as
 * worldgen lays it, and by its stamp in a world made before it once the halls stand and the key lets it; its old piece;
 * and a bare palace, which stands where the halls do.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SextaPalaceTests {
    private static final TagKey<Biome> STARTS_IN =
            TagKey.create(Registries.BIOME, BleachMod.id("has_structure/sexta_palace"));
    private static final ResourceKey<StructureSet> SET =
            ResourceKey.create(Registries.STRUCTURE_SET, BleachMod.id("sexta_palace"));
    /** Test P3's chunk, x -48 to -33 and z 32 to 47: the hall's south-west corner and the dais's far corner. */
    private static final ChunkPos FAR = new ChunkPos(-3, 2);
    /**
     * Test P4's chunk, x -32 to -17 and z 16 to 31: the tower, the post, most of the dais, the laboratory under it, and on
     * the dome over it an edge of the crown.
     */
    private static final ChunkPos TOWER = new ChunkPos(-2, 1);
    /** Every palace's stamp test P4 checks, each later ground adding its own line. */
    private static final List<Stamped> STAMPED = List.of(new Stamped(HuecoMundoPlan.Palace.SEXTA, TOWER,
            Map.of(HuecoMundoPlan.Hall.STONE, 1_319, HuecoMundoPlan.Hall.TILES, 656, HuecoMundoPlan.Hall.TRIM, 238,
                    HuecoMundoPlan.Hall.SKY, 31, HuecoMundoPlan.Hall.SLAB, 29, HuecoMundoPlan.Hall.CUT, 828,
                    HuecoMundoPlan.Hall.GLASS, 54, HuecoMundoPlan.Hall.LAMP, 18),
            new BlockPos(-27, HuecoMundoPlan.LEVEL_Y, 20)),
            // x -32 to -17 and z -48 to -33: Aaroniero's post under his hall's roof, broken over it, and the north wall.
            new Stamped(HuecoMundoPlan.Palace.AARONIERO, new ChunkPos(-2, -3),
                    Map.of(HuecoMundoPlan.Hall.STONE, 128, HuecoMundoPlan.Hall.TILES, 160, HuecoMundoPlan.Hall.TRIM, 32,
                            HuecoMundoPlan.Hall.SOFT, 112),
                    new BlockPos(-22, HuecoMundoPlan.AARONIERO_ROOF_Y, -35)),
            // x -16 to -1 and z 16 to 31: the hole in the floor, the laboratory's stair, its fourth step broken, its room;
            // and on the dome over them the crown.
            new Stamped(HuecoMundoPlan.Palace.LABORATORY, new ChunkPos(-1, 1),
                    Map.of(HuecoMundoPlan.Hall.CUT, 390, HuecoMundoPlan.Hall.STONE, 891, HuecoMundoPlan.Hall.TILES, 495,
                            HuecoMundoPlan.Hall.TRIM, 467, HuecoMundoPlan.Hall.STAIR_NORTH, 33,
                            HuecoMundoPlan.Hall.GLASS, 54, HuecoMundoPlan.Hall.LAMP, 19),
                    new BlockPos(-8, 92, 24)),
            // x 32 to 47 and z 0 to 15: the half of Zommari's hall by the corridor, one of its lamps broken.
            new Stamped(HuecoMundoPlan.Palace.ZOMMARI, new ChunkPos(2, 0),
                    Map.of(HuecoMundoPlan.Hall.STONE, 136, HuecoMundoPlan.Hall.TRIM, 88, HuecoMundoPlan.Hall.LAMP, 16),
                    new BlockPos(37, HuecoMundoPlan.ZOMMARI_LAMP_Y, 9)),
            // x 0 to 15 and z -32 to -17: the crown before its door, its rail and its floor, broken under the post.
            new Stamped(HuecoMundoPlan.Palace.CROWN, new ChunkPos(0, -2),
                    Map.of(HuecoMundoPlan.Hall.STONE, 408, HuecoMundoPlan.Hall.TRIM, 346, HuecoMundoPlan.Hall.TILES, 216),
                    BlockPos.containing(HuecoMundoPlan.ULQUIORRA_POST).below()));
    private static final double SAME = 1.0E-6;

    private SextaPalaceTests() {
    }

    // ---- Shared helpers ----

    /** A cell worked by hand, and what the palace lays there; null for nothing. */
    private record Cell(int x, int y, int z, @Nullable HuecoMundoPlan.Hall kind) {
    }

    /** A palace's stamp as test P4 checks it: its chunk held, every palace's cells there once laid, and a cell to break. */
    record Stamped(HuecoMundoPlan.Palace palace, ChunkPos chunk, Map<HuecoMundoPlan.Hall, Integer> tally,
                   BlockPos broken) {
        /** Its stamp's site for its chunk: its ground's chunks counted row by row. */
        int site() {
            BoundingBox ground = palace.ground();
            return chunk.x - (ground.minX() >> 4) + (chunk.z - (ground.minZ() >> 4)) * ((ground.maxX() >> 4)
                    - (ground.minX() >> 4) + 1);
        }
    }

    /** Whether this cell is air with all laid over the level ground: from the floor down, only where a palace cuts it. */
    static boolean open(int x, int y, int z) {
        HuecoMundoPlan.Hall kind = HuecoMundoPlan.Palace.laidAt(x, y, z), hall = HuecoMundoPlan.hallsAt(x, y, z);
        return kind == HuecoMundoPlan.Hall.CUT || kind == null && y > HuecoMundoPlan.FLOOR_Y
                && (hall == HuecoMundoPlan.Hall.CUT || hall == null && HuecoMundoPlan.shellAt(x, y, z) == null);
    }

    /** Each cell of sky the halls and the palaces lay in this box, and each lamp of theirs, as bright. */
    static List<BlockPos> skyIn(BoundingBox box) {
        return BlockPos.betweenClosedStream(box).filter(at -> {
            HuecoMundoPlan.Hall kind = HuecoMundoPlan.Palace.laidAt(at.getX(), at.getY(), at.getZ());
            return kind == HuecoMundoPlan.Hall.SKY || kind == HuecoMundoPlan.Hall.LAMP
                    || HuecoMundoPlan.hallsAt(at.getX(), at.getY(), at.getZ()) == HuecoMundoPlan.Hall.SKY;
        }).map(BlockPos::immutable).toList();
    }

    /**
     * What each cell of this box gets of what spreads from these with this strength through its {@link #open} cells, 1 less
     * a step, every block stopping it, slabs and glass too: block light, from sky at 15, or air, too strong to run out. A
     * cell it never reaches is not in the map.
     */
    static Map<BlockPos, Integer> spread(BoundingBox box, List<BlockPos> from, int strength) {
        Map<BlockPos, Integer> reached = new HashMap<>();
        from.forEach(source -> reached.put(source, strength));
        Queue<BlockPos> queue = new ArrayDeque<>(from);
        while (!queue.isEmpty()) {
            BlockPos at = queue.remove();
            // Every source has one strength, so the first to reach a cell gives it the most it can have.
            int left = reached.get(at) - 1;
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (left > 0 && box.isInside(next) && open(next.getX(), next.getY(), next.getZ())
                        && reached.putIfAbsent(next, left) == null) {
                    queue.add(next);
                }
            }
        }
        return reached;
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
        BoundingBox ground = HuecoMundoPlan.SEXTA_GROUND, box = ground.inflatedBy(12, 1, 12);
        Map<BlockPos, Integer> light = spread(box, skyIn(box), 15);
        int darkest = 15;
        BlockPos dimmest = null;
        BoundingBox near = ground.inflatedBy(2, 0, 2);
        for (BlockPos at : BlockPos.betweenClosed(near.minX(), HuecoMundoPlan.LEVEL_Y, near.minZ(), near.maxX(),
                HuecoMundoPlan.LEVEL_Y + 1, near.maxZ())) {
            if (open(at.getX(), at.getY(), at.getZ()) && !open(at.getX(), at.getY() - 1, at.getZ())
                    && light.getOrDefault(at, 0) < darkest) {
                darkest = light.getOrDefault(at, 0);
                dimmest = at.immutable();
            }
        }
        helper.assertTrue(darkest >= 7, "the floor about the palace is lit " + darkest + " at " + dimmest);

        // From the floor at the box's north-west corner, by the west corridor, well off the palace's ground.
        BlockPos start = new BlockPos(box.minX(), HuecoMundoPlan.LEVEL_Y, box.minZ());
        helper.assertTrue(open(start.getX(), start.getY(), start.getZ()), "the flood's first cell is not open");
        Map<BlockPos, Integer> air = spread(box, List.of(start), Integer.MAX_VALUE);
        BoundingBox hall = HuecoMundoPlan.SEXTA_HALL;
        int shut = 0, inside = 0;
        for (BlockPos at : BlockPos.betweenClosed(ground.minX(), ground.minY(), ground.minZ(), ground.maxX(), ground.maxY(),
                ground.maxZ())) {
            // Past the dome's tiles over the ground's far corners lies the open air outside, which no flood inside reaches.
            shut += open(at.getX(), at.getY(), at.getZ()) && !air.containsKey(at)
                    && HuecoMundoPlan.enclosed(at.getX(), at.getY(), at.getZ()) ? 1 : 0;
            inside += air.containsKey(at) && at.getX() > hall.minX() && at.getX() < hall.maxX() && at.getZ() > hall.minZ()
                    && at.getZ() < hall.maxZ() && at.getY() < hall.maxY() - 1 ? 1 : 0;
        }
        helper.assertTrue(shut == 0 && inside == 972,
                shut + " open cells of the palace's ground are shut in, and " + inside + " of the hall's 972 reached");
        helper.succeed();
    }

    // ---- In the world ----

    /** This chunk's whole column, as a stamp lays it and looks in it for whom it buries. */
    private static BoundingBox column(ServerLevel hueco, ChunkPos chunk) {
        return new BoundingBox(chunk.getMinBlockX(), hueco.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(),
                hueco.getMaxBuildHeight(), chunk.getMaxBlockZ());
    }

    /** Lays these starts in this chunk's column in the order of their structures' steps, as worldgen lays a chunk's. */
    private static void layInStepOrder(ServerLevel hueco, ChunkPos chunk, StructureStart... starts) {
        Stream.of(starts).sorted(Comparator.comparingInt(each -> each.getStructure().step().ordinal()))
                .forEach(each -> each.placeInChunk(hueco, hueco.structureManager(), hueco.getChunkSource().getGenerator(),
                        hueco.getRandom(), column(hueco, chunk), chunk));
    }

    /**
     * Asserts that every cell of this chunk's column from the floor to the shell's top holds what a palace lays there,
     * else what the shell and then the halls lay, and every cell a palace lays under the floor that; counts each kind of
     * the palace's cells.
     */
    static Map<HuecoMundoPlan.Hall, Integer> assertPalaceLaid(GameTestHelper helper, ServerLevel hueco, ChunkPos pos) {
        Map<HuecoMundoPlan.Hall, Integer> laid = new EnumMap<>(HuecoMundoPlan.Hall.class);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = HuecoMundoPlan.CAVERN_CEILING_Y; y <= HuecoMundoPlan.SHELL_BOX.maxY(); y++) {
                    HuecoMundoPlan.Hall kind = HuecoMundoPlan.Palace.laidAt(x, y, z);
                    if (kind == null && y < HuecoMundoPlan.FLOOR_Y) {
                        continue;
                    }
                    BlockState found = hueco.getBlockState(at.set(x, y, z)), expected = kind != null
                            ? LasNochesHallsPiece.state(kind) : LasNochesHallsTests.planned(x, y, z, true);
                    helper.assertTrue(found == expected, at.toShortString() + " holds " + found + ", not " + expected);
                    if (kind != null) {
                        laid.merge(kind, 1, Integer::sum);
                    }
                }
            }
        }
        return laid;
    }

    // ---- P3. The palace in a new world ----

    /**
     * Test P3. The palace's data: its tag holds the one biome it starts in; it is its own structure, laid with the
     * underground ores' step, which comes after the halls', the land unbent and no spawns of its own; its piece is
     * registered by its id; its set rings it once at the centre's chunk, in Hueco Mundo alone. Set out from the centre's
     * chunk on its own biome it is one piece, the Sexta's, over its ground, within the 8 chunks references reach, saved
     * and read back by its ids, palace and plan; and laid in its far chunk with the shell and the halls, it lays its table
     * there over theirs.
     */
    @GameTest(template = "empty", batch = "sexta_palace", timeoutTicks = 300)
    public static void sextaPalaceIsSetOutAndLaid(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        RegistryAccess access = server.registryAccess();
        ServerLevel hueco = LasNochesTests.hueco(helper);
        List<String> tagged = access.registryOrThrow(Registries.BIOME).getTag(STARTS_IN)
                .map(named -> named.stream().map(Holder::getRegisteredName).toList()).orElse(List.of());
        helper.assertTrue(tagged.equals(List.of("bleach:las_noches")), "the palace may start in " + tagged);
        Structure palace = access.registryOrThrow(Registries.STRUCTURE).get(LasNoches.SEXTA_PALACE),
                halls = access.registryOrThrow(Registries.STRUCTURE).get(LasNoches.HALLS);
        helper.assertTrue(palace instanceof PalaceStructure laid && laid.palace() == HuecoMundoPlan.Palace.SEXTA
                        && palace.type() == ModWorldgen.PALACE.get()
                        && palace.biomes().unwrapKey().equals(Optional.of(STARTS_IN))
                        && palace.step() == GenerationStep.Decoration.UNDERGROUND_ORES && halls != null
                        && palace.step().ordinal() > halls.step().ordinal()
                        && palace.terrainAdaptation() == TerrainAdjustment.NONE && palace.spawnOverrides().isEmpty(),
                "the palace is not its own structure on its tag, laid after the halls, unbending and spawnless");
        helper.assertTrue(BuiltInRegistries.STRUCTURE_PIECE.getKey(ModWorldgen.PALACE_PIECE.get())
                .equals(LasNoches.SEXTA_PALACE.location()), "the palace's piece is not registered as bleach:sexta_palace");
        Holder<StructureSet> set = access.registryOrThrow(Registries.STRUCTURE_SET).getHolderOrThrow(SET);
        helper.assertTrue(set.value().structures().size() == 1
                        && set.value().structures().get(0).structure().is(LasNoches.SEXTA_PALACE)
                        && set.value().placement() instanceof ConcentricRingsStructurePlacement placed
                        && placed.distance() == 0 && placed.count() == 1 && placed.preferredBiomes().size() == 0,
                "the palace's set is not one ring of count 1 and distance 0 that prefers no biome");
        ConcentricRingsStructurePlacement rings = (ConcentricRingsStructurePlacement) set.value().placement();
        BiomeSource source = hueco.getChunkSource().getGenerator().getBiomeSource();
        for (ChunkGeneratorStructureState state : List.of(hueco.getChunkSource().getGeneratorState(),
                ChunkGeneratorStructureState.createForNormal(hueco.getChunkSource().randomState(), 7_391L, source,
                        access.lookupOrThrow(Registries.STRUCTURE_SET)))) {
            List<ChunkPos> ring = state.getRingPositionsFor(rings);
            helper.assertTrue(state.possibleStructureSets().stream().anyMatch(possible -> possible.is(SET))
                    && List.of(LasNoches.HOME).equals(ring), "the palace is rung at " + ring);
        }
        for (ResourceKey<Level> world : List.of(Level.OVERWORLD, BleachWorlds.SOUL_SOCIETY)) {
            ServerLevel other = server.getLevel(world);
            helper.assertFalse(other == null || other.getChunkSource().getGeneratorState().possibleStructureSets().stream()
                    .anyMatch(possible -> possible.is(SET)), "the palace may start in " + world.location());
        }

        StructureStart start = LasNochesTests.generate(hueco, palace, LasNoches.HOME, palace.biomes()::contains);
        BoundingBox ground = HuecoMundoPlan.SEXTA_GROUND;
        helper.assertTrue(start.isValid() && start.getPieces().size() == 1
                        && start.getPieces().get(0) instanceof PalacePiece piece
                        && piece.palace() == HuecoMundoPlan.Palace.SEXTA && piece.getBoundingBox().equals(ground)
                        && start.getBoundingBox().equals(ground) && start.getChunkPos().equals(LasNoches.HOME)
                        && Stream.of(ground.minX(), ground.maxX(), ground.minZ(), ground.maxZ())
                        .allMatch(edge -> Math.abs(edge >> 4) <= 8),
                "the palace set out in " + start.getChunkPos() + " covers " + start.getBoundingBox() + ", not " + ground);
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(hueco);
        CompoundTag tag = start.createTag(context, LasNoches.HOME);
        CompoundTag child = tag.getList("Children", Tag.TAG_COMPOUND).getCompound(0);
        String id = LasNoches.SEXTA_PALACE.location().toString();
        helper.assertTrue(tag.getString("id").equals(id) && child.getString("id").equals(id)
                && child.getString("Palace").equals(HuecoMundoPlan.Palace.SEXTA.id())
                && child.getInt("Plan") == PalacePiece.PLAN, "the palace was saved as " + tag);
        StructureStart loaded = StructureStart.loadStaticStart(context, tag, hueco.getSeed());
        helper.assertTrue(loaded != null && loaded.getPieces().get(0) instanceof PalacePiece read
                        && read.palace() == HuecoMundoPlan.Palace.SEXTA && read.getBoundingBox().equals(ground)
                        && read.plan() == PalacePiece.PLAN, "the saved palace could not be read back by its palace and plan");

        // In one tick, under no ticket of the test's own; its end sets the chunk back to the level ground.
        LasNochesHallsTests.Hold.hold(helper, hueco, List.of(), 0, List.of(FAR));
        layInStepOrder(hueco, FAR, start, LasNochesTests.generate(hueco, LasNochesTests.lasNoches(helper, hueco),
                LasNoches.HOME, biome -> true), LasNochesTests.generate(hueco, halls, LasNoches.HOME, biome -> true));
        Map<HuecoMundoPlan.Hall, Integer> tally = assertPalaceLaid(helper, hueco, FAR);
        helper.assertTrue(tally.equals(Map.of(HuecoMundoPlan.Hall.STONE, 50, HuecoMundoPlan.Hall.TILES, 42,
                        HuecoMundoPlan.Hall.TRIM, 10, HuecoMundoPlan.Hall.SKY, 1, HuecoMundoPlan.Hall.SLAB, 11)),
                "the far chunk holds " + tally + " of the palace");
        helper.succeed();
    }

    // ---- P4. The palace in an old world ----

    /**
     * Test P4. In a world made before the palaces, each one's chunk of {@link #STAMPED} held as an old world loads it:
     * while the shell stands there alone, neither the halls nor the palace are laid there and the palace's stamp refuses
     * it; once the chunks past those beside it load, the shell is laid about it, the halls in it, and their nudge lays the
     * palace cell for cell over theirs and marks the chunk, once only, a broken cell staying broken. Its mark taken away,
     * as a world explored before it has none, its stamp holds it back while stamp_in_old_worlds is off and lays it again
     * once it is on. In the Sexta's, a pig in the tower's stone is set down outside the wall and a resident on the floor
     * where the dais goes is discarded; pigs on the dais's slab and tiles stay. The laboratory's hole is open in the floor.
     */
    @GameTest(template = "empty", batch = "sexta_palace_stamp", timeoutTicks = 1200)
    public static void thePalaceIsLaidOnceTheHallsStand(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        helper.assertTrue(HuecoMundoPlan.Palace.LAID.stream().map(LasNoches::stamp).distinct().count()
                == HuecoMundoPlan.Palace.LAID.size(), "the laid palaces' stamps are not one for each");
        // One off the halls waits for the shell alone, so no wait of this test's lays it: HarribelCourtTests holds the first.
        helper.assertTrue(HuecoMundoPlan.Palace.LAID.stream().allMatch(palace -> palace.offTheHalls()
                || STAMPED.stream().anyMatch(each -> each.palace() == palace)), "a palace on the halls has no line here");
        for (Stamped each : STAMPED) {
            helper.assertTrue(LasNoches.stamp(each.palace()).covered(each.site()).equals(List.of(each.chunk()))
                            && LasNoches.stamp(each.palace()).startChunk(each.site()).equals(LasNoches.HOME),
                    each.palace().id() + "'s site " + each.site() + " is not " + each.chunk());
        }
        List<ChunkPos> held = STAMPED.stream().map(Stamped::chunk).toList();
        // Radius 1: the shell's stamp lays each held chunk, and (0, -1), (0, 0) and (1, 0) between them, whose 8 beside are
        // full too; never all 8 about one, so no halls. Held at 2, as below, it lays every chunk whose 8 beside are held.
        List<ChunkPos> wide = held.stream().flatMap(chunk -> ChunkPos.rangeClosed(chunk, 2)).distinct().toList();
        LasNochesHallsTests.Hold hold = LasNochesHallsTests.Hold.hold(helper, hueco, held, 1, wide.stream()
                .filter(chunk -> ChunkPos.rangeClosed(chunk, 1).allMatch(wide::contains)).toList());
        Vec3 slab = new Vec3(-25.5, 96.5, 17.5), tiles = new Vec3(-28.5, 97.0, 20.5),
                floor = new Vec3(-26.5, HuecoMundoPlan.LEVEL_Y, 19.5);
        double over = HuecoMundoPlan.SHELL_BOX.maxY() + 2.0;
        Pig buried = LasNochesTests.pig(helper, hueco, -21.5, over, 20.5),
                stepped = LasNochesTests.pig(helper, hueco, slab.x, over, slab.z),
                standing = LasNochesTests.pig(helper, hueco, tiles.x, over, tiles.z);
        ArrancarNpc resident = ModEntities.ARRANCAR.get().create(hueco);
        helper.assertTrue(resident != null, "no resident could be made");
        resident.setNoAi(true);
        resident.moveTo(floor.x, over, floor.z, 0.0F, 0.0F);
        resident.setUp(ArrancarRank.NONE, hueco.getRandom(), ArrancarNpc.UNTIMED);
        resident.makeResident();
        List<LivingEntity> bodies = List.of(buried, stepped, standing, resident);
        helper.startSequence()
                .thenWaitUntil(() -> GateTests.patiently(helper,
                        held.stream().allMatch(chunk -> LasNochesHallsTests.marked(hueco, LasNoches.STRUCTURE, chunk)),
                        "the shell's stamp has not laid " + held))
                .thenExecuteAfter(5, () -> {
                    for (Stamped each : STAMPED) {
                        helper.assertFalse(LasNochesHallsTests.marked(hueco, LasNoches.HALLS, each.chunk())
                                        || LasNochesHallsTests.marked(hueco, LasNoches.key(each.palace()), each.chunk()),
                                "the halls or " + each.palace().id() + " were laid before the shell stood about it");
                        helper.assertFalse(LasNoches.stamp(each.palace()).layNow(hueco, each.chunk()),
                                each.palace().id() + " was laid before the halls");
                        LasNochesHallsTests.assertLaid(helper, hueco, each.chunk(), false);
                    }
                    // Joining above the shell's box and moved in, so only a lay frees them.
                    hold.add(buried).moveTo(-21.5, 100.0, 20.5, 0.0F, 0.0F);
                    hold.add(stepped).moveTo(slab.x, slab.y, slab.z, 0.0F, 0.0F);
                    hold.add(standing).moveTo(tiles.x, tiles.y, tiles.z, 0.0F, 0.0F);
                    hold.add(resident).moveTo(floor.x, floor.y, floor.z, 0.0F, 0.0F);
                })
                .thenWaitUntil(() -> GateTests.patiently(helper, hueco.getEntitiesOfClass(LivingEntity.class,
                        AABB.of(column(hueco, TOWER))).containsAll(bodies), "the palace's lay could not find its bodies"))
                .thenExecute(() -> held.forEach(chunk -> hold.widen(chunk, 2)))
                // Every palace over a held chunk: the laboratory lies under the Sexta's dais too, each by its own stamp.
                .thenWaitUntil(() -> GateTests.patiently(helper, held.stream().allMatch(chunk -> HuecoMundoPlan.Palace.LAID
                                .stream().filter(palace -> palace.ground().intersects(chunk.getMinBlockX(),
                                        chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ()))
                                .allMatch(palace -> LasNoches.stands(palace, hueco, hueco.getChunk(chunk.x, chunk.z)))),
                        "a palace's stamp has not laid its chunk once the halls stood there"))
                .thenExecute(() -> {
                    for (Stamped each : STAMPED) {
                        helper.assertTrue(LasNochesHallsTests.marked(hueco, LasNoches.HALLS, each.chunk()),
                                each.palace().id() + " was laid where the halls do not stand");
                        Map<HuecoMundoPlan.Hall, Integer> tally = assertPalaceLaid(helper, hueco, each.chunk());
                        helper.assertTrue(tally.equals(each.tally()), each.chunk() + " holds " + tally + " of the palaces");
                    }
                    helper.assertTrue(hueco.getBlockState(new BlockPos(-8, HuecoMundoPlan.FLOOR_Y, 24)).isAir()
                                    && hueco.getBlockState(new BlockPos(-8, 91, 24))
                                    == LasNochesHallsPiece.state(HuecoMundoPlan.Hall.STONE),
                            "the laboratory's stair is shut under the halls' floor, or its fourth step stands on no stone");
                    // By shape: in the tower's stone a pig is buried; on the slab's top half and on the tiles, not.
                    LasNochesTests.onSandOutside(helper, hueco, buried, buried.position(), new Vec3(-98.5, 96.0, 93.5),
                            "the pig in the tower's stone");
                    helper.assertTrue(stepped.position().distanceTo(slab) < SAME
                                    && standing.position().distanceTo(tiles) < SAME,
                            "a pig on the dais was moved, to " + stepped.position() + " or " + standing.position());
                    helper.assertTrue(resident.getRemovalReason() == Entity.RemovalReason.DISCARDED
                                    && resident.position().distanceTo(floor) < SAME,
                            "the resident under the dais was not discarded where it stood, but is at " + resident.position());
                    STAMPED.forEach(each -> layAgain(helper, hueco, each));
                })
                .thenSucceed();
    }

    /** Whether this line's palace stands in its chunk, by its reference to the palace's structure. */
    private static boolean stands(ServerLevel hueco, Stamped each) {
        return LasNoches.stands(each.palace(), hueco, hueco.getChunk(each.chunk().x, each.chunk().z));
    }

    /**
     * P4's end for one line: never laid twice, a broken cell staying broken and the chunk keeping its reference; then with
     * its reference taken away, held back while stamp_in_old_worlds is off, the cell still broken, and laid again once on.
     */
    static void layAgain(GameTestHelper helper, ServerLevel hueco, Stamped each) {
        var stamp = LasNoches.stamp(each.palace());
        BlockPos cell = each.broken();
        int site = each.site();
        String name = each.palace().id() + "'s stamp";
        hueco.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertFalse(stamp.ensureBuilt(hueco, site), name + " laid " + each.chunk() + " again");
        helper.assertTrue(hueco.getBlockState(cell).isAir() && stands(hueco, each),
                name + " set back a cell of a chunk it had laid, or took its reference");
        var chunk = hueco.getChunk(each.chunk().x, each.chunk().z);
        Map<Structure, LongSet> others = new HashMap<>(chunk.getAllReferences());
        others.remove(hueco.registryAccess().registryOrThrow(Registries.STRUCTURE).get(LasNoches.key(each.palace())));
        chunk.setAllReferences(others);
        var key = BleachConfig.ESPADA_STAMP_IN_OLD_WORLDS;
        boolean[] laid = new boolean[2];
        KidoTests.withConfig(key, false, () -> laid[0] = stamp.ensureBuilt(hueco, site));
        helper.assertTrue(!laid[0] && hueco.getBlockState(cell).isAir() && !stands(hueco, each),
                name + " laid " + each.chunk() + " with stamp_in_old_worlds off");
        KidoTests.withConfig(key, true, () -> laid[1] = stamp.ensureBuilt(hueco, site));
        helper.assertTrue(laid[1] && stands(hueco, each) && hueco.getBlockState(cell)
                        == LasNochesHallsPiece.state(HuecoMundoPlan.Palace.laidAt(cell.getX(), cell.getY(), cell.getZ())),
                name + " did not lay " + each.chunk() + " again once stamp_in_old_worlds was on");
    }

    // ---- P5. A palace's piece in an old world ----

    /**
     * Test P5. A palace's piece saved while the Sexta's stood alone names no palace: saved now, its palace taken out, as
     * 8p's was, it reads back as the Sexta's over his ground at 8p's plan, 1, alone and in its start; with no plan, at this
     * one's, and with a later plan, at that. One naming a palace the table lacks is dropped from its start, then not valid.
     */
    @GameTest(template = "empty")
    public static void anOldPieceIsTheSextas(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(hueco);
        Structure palace = hueco.registryAccess().registryOrThrow(Registries.STRUCTURE).get(LasNoches.SEXTA_PALACE);
        CompoundTag start = LasNochesTests.generate(hueco, palace, LasNoches.HOME, palace.biomes()::contains)
                .createTag(context, LasNoches.HOME);
        ListTag children = start.getList("Children", Tag.TAG_COMPOUND);
        CompoundTag old = children.getCompound(0);
        old.remove("Palace");
        CompoundTag planless = old.copy(), later = old.copy();
        planless.remove("Plan");
        later.putInt("Plan", PalacePiece.PLAN + 1);
        var read = ModWorldgen.PALACE_PIECE.get().load(context, old);
        var unplanned = ModWorldgen.PALACE_PIECE.get().load(context, planless);
        helper.assertTrue(read instanceof PalacePiece piece && piece.palace() == HuecoMundoPlan.Palace.SEXTA
                        && piece.getBoundingBox().equals(HuecoMundoPlan.SEXTA_GROUND) && piece.plan() == 1
                        && unplanned instanceof PalacePiece bare && bare.palace() == HuecoMundoPlan.Palace.SEXTA
                        && bare.plan() == PalacePiece.PLAN
                        && ModWorldgen.PALACE_PIECE.get().load(context, later) instanceof PalacePiece next
                        && next.plan() == PalacePiece.PLAN + 1,
                "8p's piece read back as " + read + ", with no plan as " + unplanned + ", or a later plan not as its own");
        StructureStart loaded = StructureStart.loadStaticStart(context, start, hueco.getSeed());
        helper.assertTrue(loaded != null && loaded.isValid() && loaded.getStructure() instanceof PalaceStructure laid
                        && laid.palace() == HuecoMundoPlan.Palace.SEXTA && loaded.getPieces().size() == 1
                        && loaded.getPieces().get(0) instanceof PalacePiece piece
                        && piece.palace() == HuecoMundoPlan.Palace.SEXTA,
                "8p's start read back as " + (loaded == null ? null : loaded.getPieces()));
        CompoundTag unknown = old.copy();
        unknown.putString("Palace", "no_such_palace");
        children.set(0, unknown);
        StructureStart dropped = StructureStart.loadStaticStart(context, start, hueco.getSeed());
        helper.assertTrue(dropped != null && !dropped.isValid() && dropped.getPieces().isEmpty(),
                "a start whose piece names a palace the table lacks read back as " + (dropped == null ? null
                        : dropped.getPieces()));
        helper.succeed();
    }

    // ---- P6. Old worlds, by leave ----

    /**
     * Test P6. A palace's stamp may lay a chunk only where the halls stand, and only while [bosses.espada]
     * stamp_in_old_worlds is on, as it is by default, asked afresh each time: off, it may lay none, though the halls stand.
     * That of Harribel's court, off the halls, may not where they stand, and may where the shell does, by the same key.
     */
    @GameTest(template = "empty")
    public static void palacesAreLaidInOldWorldsByLeave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var chunk = level.getChunkAt(helper.absolutePos(BlockPos.ZERO));
        Structure halls = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(LasNoches.HALLS);
        var key = BleachConfig.ESPADA_STAMP_IN_OLD_WORLDS;
        helper.assertTrue(halls != null && !LasNoches.hallsStand(level, chunk) && key.getDefault()
                        && key.getPath().equals(List.of("bosses", "espada", "stamp_in_old_worlds")),
                "the halls stand in the test's own chunk, or [bosses.espada] stamp_in_old_worlds is not on by default");
        HuecoMundoPlan.Palace sexta = HuecoMundoPlan.Palace.SEXTA, court = HuecoMundoPlan.Palace.HARRIBEL;
        boolean[] laid = new boolean[7];
        KidoTests.withConfig(key, true, () -> laid[0] = LasNoches.mayLay(level, List.of(chunk), sexta));
        // The halls' reference in the test's own chunk for this tick alone, then the shell's too, then its references as
        // they were, copied whole.
        Map<Structure, LongSet> before = new HashMap<>();
        chunk.getAllReferences().forEach((structure, starts) -> before.put(structure, new LongOpenHashSet(starts)));
        chunk.addReferenceForStructure(halls, LasNoches.HOME.toLong());
        try {
            KidoTests.withConfig(key, true, () -> laid[1] = LasNoches.mayLay(level, List.of(chunk), sexta));
            KidoTests.withConfig(key, false, () -> laid[2] = LasNoches.mayLay(level, List.of(chunk), sexta));
            KidoTests.withConfig(key, true, () -> laid[3] = LasNoches.mayLay(level, List.of(chunk), court));
            KidoTests.withConfig(key, false, () -> laid[4] = LasNoches.mayLay(level, List.of(chunk), court));
            chunk.addReferenceForStructure(LasNochesTests.lasNoches(helper, level), LasNoches.HOME.toLong());
            KidoTests.withConfig(key, true, () -> laid[5] = LasNoches.mayLay(level, List.of(chunk), court));
            KidoTests.withConfig(key, false, () -> laid[6] = LasNoches.mayLay(level, List.of(chunk), court));
        } finally {
            chunk.setAllReferences(before);
        }
        helper.assertTrue(!laid[0] && laid[1] && !laid[2] && !LasNoches.hallsStand(level, chunk),
                "a palace's stamp may lay a chunk without the halls: " + laid[0] + "; with them, the key on: " + laid[1]
                        + "; the key off: " + laid[2]);
        helper.assertTrue(!laid[3] && !laid[4] && laid[5] && !laid[6], "the court's stamp may lay a chunk with the halls"
                + " alone, the key on: " + laid[3] + "; off: " + laid[4] + "; with the shell, on: " + laid[5] + "; off: "
                + laid[6]);
        helper.succeed();
    }

    // ---- P7. A bare palace ----

    /**
     * Test P7. A palace given no Lays is bare and one given its Lays is not; the laid palaces of a list are its palaces
     * less the bare ones, in order, and the table's are its rows' so; no bare row has a key or a stamp, as none of a
     * palace the table lacks. A bare palace stands in a chunk wherever the halls do, and only there; the Sexta's by its
     * own reference alone, never the halls'. Kills: a bare palace asked by its reference, a laid one by the halls',
     * stands with no reference, bare() wrong either way, a filter that keeps a bare palace; and with Nnoitra's bare row in
     * the table, the table's laid palaces taking it, or a key or a stamp made for it. One outside the dome stands by the
     * shell's reference and not the halls'.
     */
    @GameTest(template = "empty")
    public static void aBarePalaceStandsWhereTheHallsDo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var chunk = level.getChunkAt(helper.absolutePos(BlockPos.ZERO));
        HuecoMundoPlan.Palace sexta = HuecoMundoPlan.Palace.SEXTA;
        HuecoMundoPlan.Palace bare = new HuecoMundoPlan.Palace("bare", "a bare ground", sexta.ground(), sexta.region(), null);
        HuecoMundoPlan.Palace out = new HuecoMundoPlan.Palace("out", "a bare ground outside the dome",
                HuecoMundoPlan.HARRIBEL_COURT, HuecoMundoPlan.Region.ON_GROUNDS, null);
        helper.assertTrue(bare.bare() && !sexta.bare()
                        && HuecoMundoPlan.Palace.laid(List.of(bare, sexta)).equals(List.of(sexta))
                        && HuecoMundoPlan.Palace.LAID.equals(HuecoMundoPlan.Palace.laid(HuecoMundoPlan.Palace.ALL))
                        && HuecoMundoPlan.Palace.LAID.contains(sexta),
                "a palace given no Lays is not bare, the Sexta's is, or the laid palaces are not the list's less the bare");
        for (HuecoMundoPlan.Palace palace : Stream.concat(Stream.of(bare), HuecoMundoPlan.Palace.ALL.stream()
                .filter(HuecoMundoPlan.Palace::bare)).toList()) {
            boolean stamped;
            try {
                LasNoches.stamp(palace);
                stamped = true;
            } catch (IllegalArgumentException none) {
                stamped = false;
            }
            helper.assertFalse(stamped || LasNoches.key(palace) != null, palace.id() + ", bare, has a stamp or a key");
        }
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure halls = structures.get(LasNoches.HALLS), laid = structures.get(LasNoches.SEXTA_PALACE);
        helper.assertTrue(halls != null && laid != null && !LasNoches.hallsStand(level, chunk),
                "the halls or the Sexta's palace have no structure, or the halls stand in the test's own chunk");
        // Their references in the test's own chunk for this tick alone, the halls', the Sexta's palace's, then the shell's,
        // then its references as they were, copied whole.
        boolean[] stands = new boolean[8];
        Map<Structure, LongSet> before = new HashMap<>();
        chunk.getAllReferences().forEach((structure, starts) -> before.put(structure, new LongOpenHashSet(starts)));
        try {
            stands[0] = LasNoches.stands(bare, level, chunk);
            stands[1] = LasNoches.stands(sexta, level, chunk);
            chunk.addReferenceForStructure(halls, LasNoches.HOME.toLong());
            stands[2] = LasNoches.stands(bare, level, chunk);
            stands[3] = LasNoches.stands(sexta, level, chunk);
            chunk.addReferenceForStructure(laid, LasNoches.HOME.toLong());
            stands[4] = LasNoches.stands(bare, level, chunk);
            stands[5] = LasNoches.stands(sexta, level, chunk);
            stands[6] = LasNoches.stands(out, level, chunk);
            chunk.addReferenceForStructure(LasNochesTests.lasNoches(helper, level), LasNoches.HOME.toLong());
            stands[7] = LasNoches.stands(out, level, chunk);
        } finally {
            chunk.setAllReferences(before);
        }
        helper.assertTrue(!stands[0] && !stands[1] && stands[2] && !stands[3] && stands[4] && stands[5],
                "a bare palace and the Sexta's stand with no reference: " + stands[0] + ", " + stands[1]
                        + "; with the halls': " + stands[2] + ", " + stands[3] + "; with his palace's too: " + stands[4]
                        + ", " + stands[5]);
        helper.assertTrue(!stands[6] && stands[7], "a bare palace outside the dome stands with the halls' reference: "
                + stands[6] + "; with the shell's too: " + stands[7]);
        helper.succeed();
    }
}
