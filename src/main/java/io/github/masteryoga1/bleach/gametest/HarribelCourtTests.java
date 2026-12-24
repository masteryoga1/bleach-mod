package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.world.HuecoMundoPlan;
import io.github.masteryoga1.bleach.world.LasNoches;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Harribel's court, by the great tower outside the dome: the shelter its stones give, by its table, and its lay by its
 * stamp in an old world, which waits for the shell, as no hall ever stands there. PalaceTableTests counts its cells.
 */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HarribelCourtTests {
    private static final HuecoMundoPlan.Palace PALACE = HuecoMundoPlan.Palace.HARRIBEL;
    /** Test T2's chunk, x 48 to 63 and z 80 to 95: a third of the round and a stone, and no cell of the shell's. */
    private static final SextaPalaceTests.Stamped COURT = new SextaPalaceTests.Stamped(PALACE, new ChunkPos(3, 5),
            Map.of(HuecoMundoPlan.Hall.TILES, 53, HuecoMundoPlan.Hall.TRIM, 15, HuecoMundoPlan.Hall.STONE, 8,
                    HuecoMundoPlan.Hall.LAMP, 4), new BlockPos(59, 97, 88));

    private HarribelCourtTests() {
    }

    // ---- T1. The shelter ----

    /** Whether something laid, the shell's, the halls' or a palace's, stands on the line between these two points. */
    private static boolean cut(Vec3 from, Vec3 to) {
        return IntStream.range(0, 400).mapToObj(step -> BlockPos.containing(from.lerp(to, step / 400.0)))
                .anyMatch(at -> !SextaPalaceTests.open(at.getX(), at.getY(), at.getZ()));
    }

    /**
     * Test T1. Each of the court's three stones stands whole, 2 square and from y 96 to 98, its top course a lamp; and in
     * each quarter about her post, within 22 of it, a soul can stand with its eyes, 1.62 up, cut off from her chest there:
     * on her ground behind a stone, and in the great tower's quarter behind that, off her ground. Kills: a stone gone, a
     * course lower, hollow or moved to another quarter; a post moved from among them.
     */
    @GameTest(template = "empty")
    public static void herStonesShelter(GameTestHelper helper) {
        for (BlockPos corner : List.of(new BlockPos(40, 96, 70), new BlockPos(40, 96, 88), new BlockPos(59, 96, 88))) {
            for (BlockPos cell : BlockPos.betweenClosed(corner, corner.offset(1, 2, 1))) {
                HuecoMundoPlan.Hall kind = PALACE.at(cell.getX(), cell.getY(), cell.getZ());
                helper.assertTrue(kind == (cell.getY() == 98 ? HuecoMundoPlan.Hall.LAMP : HuecoMundoPlan.Hall.STONE),
                        "the stone from " + corner.toShortString() + " holds " + kind + " at " + cell.toShortString());
            }
        }
        Vec3 post = HuecoMundoPlan.HARRIBEL_POST, chest = post.add(0.0, 1.1, 0.0);
        for (int quarter = 0; quarter < 4; quarter++) {
            boolean east = quarter % 2 == 0, south = quarter < 2, tower = east && !south;
            helper.assertTrue(BlockPos.betweenClosedStream(28, 96, 58, 71, 96, 101).anyMatch(at -> {
                Vec3 feet = Vec3.atBottomCenterOf(at);
                return feet.x > post.x == east && feet.z > post.z == south && feet.distanceTo(post) <= 22.0
                        && PALACE.holds(at.getX(), 96, at.getZ()) != tower && SextaPalaceTests.open(at.getX(), 96, at.getZ())
                        && SextaPalaceTests.open(at.getX(), 97, at.getZ()) && cut(chest, feet.add(0.0, 1.62, 0.0));
            }), "nothing hides a soul from her post " + (south ? "south-" : "north-") + (east ? "east" : "west") + " of it");
        }
        helper.succeed();
    }

    // ---- T2. The lay ----

    /** Waits patiently for the court to stand in the test's chunk, then asserts its cells there and that no hall stands. */
    private static void awaitCourt(GameTestHelper helper, ServerLevel hueco, String after) {
        ChunkPos pos = COURT.chunk();
        GateTests.patiently(helper, LasNoches.stands(PALACE, hueco, hueco.getChunk(pos.x, pos.z)),
                "the court is not laid in " + pos + " after " + after);
        Map<HuecoMundoPlan.Hall, Integer> tally = SextaPalaceTests.assertPalaceLaid(helper, hueco, pos);
        helper.assertTrue(tally.equals(COURT.tally()) && LasNochesHallsTests.marked(hueco, LasNoches.STRUCTURE, pos)
                && !LasNochesHallsTests.marked(hueco, LasNoches.HALLS, pos), pos + " holds " + tally
                + " of the court after " + after + ", or no shell, or the halls");
    }

    /**
     * Test T2. In a new world the court is set out from the centre's chunk on its own biomes over its ground. In one made
     * before it, its chunk held as an old world loads it, it is laid cell for cell once the shell stands there, though no
     * hall does: once only, not while stamp_in_old_worlds is off, and again once it is on. Then with its cells and both its
     * references taken away, as where the shell has not come, its stamp refuses the chunk; and the shell laid there alone
     * has it laid again by its nudge, as nothing else asks the stamp once more. Kills: a guard that asks the halls, or
     * nothing; a shell that nudges only the halls; a tag without the biome a palace's search reads.
     */
    @GameTest(template = "empty", batch = "harribel_court", timeoutTicks = 1200)
    public static void herCourtWaitsForTheShellNotTheHalls(GameTestHelper helper) {
        ServerLevel hueco = LasNochesTests.hueco(helper);
        var structures = hueco.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure court = structures.get(LasNoches.key(PALACE));
        var start = LasNochesTests.generate(hueco, court, LasNoches.HOME, court.biomes()::contains);
        helper.assertTrue(start.isValid() && start.getBoundingBox().equals(PALACE.ground()),
                "a new world sets the court out over " + start.getBoundingBox());
        ChunkPos pos = COURT.chunk();
        LasNochesHallsTests.Hold.hold(helper, hueco, List.of(pos), 1, List.of(pos));
        helper.startSequence()
                .thenWaitUntil(() -> awaitCourt(helper, hueco, "its chunk loads"))
                .thenExecute(() -> {
                    SextaPalaceTests.layAgain(helper, hueco, COURT);
                    BlockPos.betweenClosedStream(PALACE.ground()).filter(at -> new ChunkPos(at).equals(pos)
                            && PALACE.at(at.getX(), at.getY(), at.getZ()) != null).forEach(at -> hueco.setBlock(at,
                            at.getY() == HuecoMundoPlan.FLOOR_Y ? ModBlocks.WHITE_SAND.get().defaultBlockState()
                                    : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
                    var chunk = hueco.getChunk(pos.x, pos.z);
                    Map<Structure, LongSet> others = new HashMap<>(chunk.getAllReferences());
                    others.remove(court);
                    others.remove(structures.get(LasNoches.STRUCTURE));
                    chunk.setAllReferences(others);
                    helper.assertTrue(!LasNoches.stamp(PALACE).ensureBuilt(hueco, COURT.site())
                            && hueco.getBlockState(COURT.broken()).isAir(), "the court was laid before the shell");
                    helper.assertTrue(LasNoches.STAMP.layNow(hueco, pos), "the shell was not laid again in " + pos);
                })
                .thenWaitUntil(() -> awaitCourt(helper, hueco, "the shell alone was laid again"))
                .thenSucceed();
    }
}
