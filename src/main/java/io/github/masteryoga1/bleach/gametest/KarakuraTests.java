package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.KarakuraEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.world.KarakuraMark;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraPlan.Lot;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Karakura Town: its map, what is built of it, that it is built once, and who comes there. Each test has land of its own. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KarakuraTests {
    private static final int SIZE = KarakuraPlan.SIZE, LOW = KarakuraPlan.BOTTOM, HIGH = KarakuraPlan.TOP + 4 - LOW;


    private KarakuraTests() {
    }

    /** The land of this test: a chunk's corner far from every other. */
    static BlockPos land(int number) {
        return new BlockPos(48000 + number * 512, 0, 48000);
    }

    /** Lays the town of this corner, chunk after chunk, where a wall of rock stands on each seam of them, to be cut away. */
    static void lay(ServerLevel level, BlockPos corner) {
        for (BlockPos at : BlockPos.betweenClosed(corner, corner.offset(SIZE - 1, 9, SIZE - 1))) {
            if ((at.getX() + 1 & 15) < 2 || (at.getZ() + 1 & 15) < 2) {
                level.setBlock(at, Blocks.STONE.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
            }
        }
        for (ChunkPos chunk : KarakuraPlan.chunks(corner)) {
            KarakuraTown.lay(level, level.getChunk(chunk.x, chunk.z), corner);
        }
    }

    /** The lots lie within the town, clear of each other, the roads, the railway and the river. */
    @GameTest(template = "empty")
    public static void theLotsLieBetweenTheRoads(GameTestHelper helper) {
        BitSet taken = new BitSet(SIZE * SIZE);
        for (Lot lot : KarakuraPlan.LOTS) {
            for (int x = lot.x(); x < lot.x() + lot.width(); x++) {
                for (int z = lot.z(); z < lot.z() + lot.depth(); z++) {
                    helper.assertTrue(KarakuraPlan.inTown(x, z) && KarakuraPlan.ground(x, z) == -1
                                    && (z < KarakuraPlan.MAIN_FROM || z > KarakuraPlan.MAIN_TO)
                                    && x > KarakuraPlan.RIVER_ROAD + 5 && x < KarakuraPlan.STATION_ROAD,
                            lot + " leaves the land for houses at " + x + ", " + z);
                    helper.assertFalse(taken.get(x * SIZE + z), lot + " lies in another at " + x + ", " + z);
                    taken.set(x * SIZE + z);
                }
            }
        }
        helper.succeed();
    }

    /** A saved town stands where it stood, and a world told that it has none asks no more. */
    @GameTest(template = "empty")
    public static void aWorldKeepsWhereItsTownStands(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        KarakuraMark mark = KarakuraMark.load(new CompoundTag(), registries);
        helper.assertTrue(mark.corner() == null && !mark.decided(), "an old world's town was decided before it was looked for");
        mark.decide(new BlockPos(-160, 71, 4096));
        KarakuraMark again = KarakuraMark.load(mark.save(new CompoundTag(), registries), registries);
        helper.assertTrue(again.decided() && new BlockPos(-160, 71, 4096).equals(again.corner()), "it came back at " + again.corner());
        mark.decide(null);
        KarakuraMark none = KarakuraMark.load(mark.save(new CompoundTag(), registries), registries);
        helper.assertTrue(none.decided() && none.corner() == null, "a world without a town looks for one again");
        helper.succeed();
    }

    /** The whole town: each door, bed and sign whole, words on each sign, and every room to be walked to from the crossing. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyRoomOfTheTownIsWalkedTo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = land(0);
        lay(level, corner);
        double[] tall = new double[SIZE * SIZE * HIGH];
        BitSet climbs = new BitSet(tall.length), airy = new BitSet(tall.length);
        List<String> broken = new ArrayList<>();
        int signs = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                for (int y = 0; y < HIGH; y++) {
                    BlockState state = level.getBlockState(at.set(corner.getX() + x, corner.getY() + LOW + y, corner.getZ() + z));
                    String where = " at " + x + ", " + (LOW + y) + ", " + z;
                    int cell = cell(x, y, z);
                    airy.set(cell, state.getCollisionShape(level, at).isEmpty());
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.getBlock() instanceof LadderBlock || !state.getFluidState().isEmpty()) {
                        climbs.set(cell);
                    } else if (!(state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock
                            || state.getBlock() instanceof TrapDoorBlock)) {
                        var shape = state.getCollisionShape(level, at);
                        // Nobody is asked to stand on a fence, a pane or bars.
                        tall[cell] = shape.isEmpty() ? 0.0 : Math.min(shape.max(Direction.Axis.X) - shape.min(Direction.Axis.X),
                                shape.max(Direction.Axis.Z) - shape.min(Direction.Axis.Z)) < 0.5 ? 1.5 : shape.max(Direction.Axis.Y);
                    }
                    if (state.getBlock() instanceof DoorBlock) {
                        boolean upper = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
                        if (!level.getBlockState(upper ? at.below() : at.above()).is(state.getBlock())) {
                            broken.add("half a door" + where);
                        }
                    } else if (state.getBlock() instanceof BedBlock) {
                        Direction other = state.getValue(BedBlock.PART) == BedPart.FOOT ? state.getValue(BedBlock.FACING)
                                : state.getValue(BedBlock.FACING).getOpposite();
                        if (!level.getBlockState(at.relative(other)).is(state.getBlock())) {
                            broken.add("half a bed" + where);
                        }
                    } else if (level.getBlockEntity(at) instanceof SignBlockEntity sign) {
                        signs++;
                        for (Component line : sign.getFrontText().getMessages(false)) {
                            if (line.getContents() instanceof TranslatableContents words
                                    && !Language.getInstance().has(words.getKey())) {
                                broken.add("no words for " + words.getKey() + where);
                            }
                        }
                    }
                    if (!state.canSurvive(level, at) && !state.is(Blocks.WATER)) {
                        broken.add(state.getBlock().getName().getString() + " that cannot stay" + where);
                    }
                }
            }
        }
        helper.assertTrue(broken.isEmpty() && signs > 10, signs + " signs, and wrong: " + broken.stream().limit(12).toList());
        BitSet walked = walk(tall, climbs, KarakuraPlan.AVENUE + 5, KarakuraPlan.MAIN_FROM + 4);
        List<String> shut = shut(tall, climbs, walked, outdoors(airy));
        helper.assertTrue(shut.isEmpty(), "rooms with no way in: " + shut.stream().limit(20).toList());
        helper.succeed();
    }

    private static int cell(int x, int y, int z) {
        return (x * SIZE + z) * HIGH + y;
    }

    /** Whether feet fit into this cell and find a hold there. */
    private static boolean stands(double[] tall, BitSet climbs, int x, int y, int z) {
        return y > 0 && y < HIGH - 2 && tall[cell(x, y, z)] <= 0.6 && tall[cell(x, y + 1, z)] == 0.0
                && (tall[cell(x, y, z)] > 0.0 || climbs.get(cell(x, y, z))
                || tall[cell(x, y - 1, z)] > 0.6 && tall[cell(x, y - 1, z)] <= 1.0);
    }

    /** Every cell a walker who jumps one block and drops three at most comes to from this crossing. */
    private static BitSet walk(double[] tall, BitSet climbs, int fromX, int fromZ) {
        BitSet walked = new BitSet(tall.length);
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(new int[] {fromX, -LOW, fromZ});
        walked.set(cell(fromX, -LOW, fromZ));
        while (!next.isEmpty()) {
            int[] at = next.poll();
            if (climbs.get(cell(at[0], at[1], at[2]))) {
                step(tall, climbs, walked, next, at[0], at[1] + 1, at[2]);
                step(tall, climbs, walked, next, at[0], at[1] - 1, at[2]);
            }
            for (Direction way : Direction.Plane.HORIZONTAL) {
                int x = at[0] + way.getStepX(), z = at[2] + way.getStepZ();
                if (!KarakuraPlan.inTown(x, z)) {
                    continue;
                }
                if (tall[cell(at[0], at[1] + 2, at[2])] == 0.0) {
                    step(tall, climbs, walked, next, x, at[1] + 1, z);
                }
                for (int y = at[1]; y >= Math.max(at[1] - 3, 1) && tall[cell(x, y + 1, z)] == 0.0; y--) {
                    step(tall, climbs, walked, next, x, y, z);
                }
            }
        }
        return walked;
    }

    private static void step(double[] tall, BitSet climbs, BitSet walked, ArrayDeque<int[]> next, int x, int y, int z) {
        if (stands(tall, climbs, x, y, z) && !walked.get(cell(x, y, z))) {
            walked.set(cell(x, y, z));
            next.add(new int[] {x, y, z});
        }
    }

    /** The cells the open air reaches from above and from the sides, through no door. */
    private static BitSet outdoors(BitSet airy) {
        BitSet out = new BitSet(airy.size());
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(new int[] {0, HIGH - 1, 0});
        while (!next.isEmpty()) {
            int[] at = next.poll();
            for (Direction way : Direction.values()) {
                int x = at[0] + way.getStepX(), y = at[1] + way.getStepY(), z = at[2] + way.getStepZ();
                if (KarakuraPlan.inTown(x, z) && y >= 0 && y < HIGH && airy.get(cell(x, y, z)) && !out.get(cell(x, y, z))) {
                    out.set(cell(x, y, z));
                    next.add(new int[] {x, y, z});
                }
            }
        }
        return out;
    }

    /** How high the hollow of a pitched roof, where nobody goes, begins over this place. */
    private static int roof(int x, int z) {
        if (x >= KarakuraPlan.STATION_ROAD) {
            return 4;
        }
        return KarakuraPlan.LOTS.stream().filter(lot -> x >= lot.x() && x < lot.x() + lot.width() && z >= lot.z()
                && z < lot.z() + lot.depth()).findFirst().map(lot -> switch (lot.kind()) {
                    case HOUSE, CLINIC -> 8;
                    case DOJO -> 5;
                    case SHRINE -> 4;
                    default -> KarakuraPlan.TOP;
                }).orElse(KarakuraPlan.TOP);
    }

    /** The rooms, of more floor than the top of a shelf, that were not walked to, each by its size and one of its cells. */
    private static List<String> shut(double[] tall, BitSet climbs, BitSet walked, BitSet outdoors) {
        List<String> shut = new ArrayList<>();
        BitSet seen = (BitSet) walked.clone();
        seen.or(outdoors);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                for (int y = 1; y < HIGH - 2; y++) {
                    if (seen.get(cell(x, y, z)) || !stands(tall, climbs, x, y, z) || LOW + y >= roof(x, z)) {
                        continue;
                    }
                    int before = seen.cardinality();
                    ArrayDeque<int[]> next = new ArrayDeque<>();
                    step(tall, climbs, seen, next, x, y, z);
                    while (!next.isEmpty()) {
                        int[] at = next.poll();
                        for (Direction way : Direction.Plane.HORIZONTAL) {
                            if (KarakuraPlan.inTown(at[0] + way.getStepX(), at[2] + way.getStepZ())) {
                                step(tall, climbs, seen, next, at[0] + way.getStepX(), at[1], at[2] + way.getStepZ());
                            }
                        }
                    }
                    int room = seen.cardinality() - before;
                    if (room > 9) {
                        shut.add(room + " at " + x + " " + (LOW + y) + " " + z);
                    }
                }
            }
        }
        return shut;
    }

    /** A chunk of the town is built once it and those beside it are loaded, and never again: what a player changes stays. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void whatIsBuiltIsNeverBuiltAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = land(1);
        ChunkPos middle = new ChunkPos(corner.offset(KarakuraPlan.AVENUE + 5, 0, KarakuraPlan.MAIN_FROM + 4));
        List<ChunkPos> forced = HollowBaitTests.forceAround(level, Vec3.atCenterOf(middle.getWorldPosition().offset(8, 0, 8)), 20.0);
        BlockPos street = corner.offset(KarakuraPlan.AVENUE + 5, -1, KarakuraPlan.MAIN_FROM + 4);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    KarakuraTown.found(level, corner);
                    try {
                        for (int each = 0; each < 12; each++) {
                            KarakuraTown.build(level, corner);
                        }
                    } finally {
                        KarakuraTown.found(level, null);
                    }
                    GateTests.patiently(helper, level.getChunk(middle.x, middle.z).getExistingData(SoulAttachments.KARAKURA)
                            .orElse(0) > 0, "the middle of the town was never built");
                })
                .thenExecute(() -> {
                    helper.assertFalse(level.getBlockState(street).isAir(), "no street lies at the crossing");
                    level.setBlockAndUpdate(street, Blocks.DIAMOND_BLOCK.defaultBlockState());
                    KarakuraTown.found(level, corner);
                    try {
                        for (int each = 0; each < 12; each++) {
                            KarakuraTown.build(level, corner);
                        }
                    } finally {
                        KarakuraTown.found(level, null);
                    }
                    forced.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                    helper.assertTrue(level.getBlockState(street).is(Blocks.DIAMOND_BLOCK), "the street was laid over a player's block");
                })
                .thenSucceed();
    }

    /** By night no monster of the game's comes up in the town, but Hollows do, and so do the monsters beside it. */
    @GameTest(template = "empty")
    public static void monstersKeepOutOfTheTown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = land(2);
        BlockPos in = corner.offset(80, 0, 74), beside = corner.offset(-10, 0, 74), under = corner.offset(80, LOW - 20, 74);
        KarakuraTown.found(level, corner);
        try {
            helper.assertTrue(KarakuraTown.contains(level, in) && !KarakuraTown.contains(level, beside)
                    && !KarakuraTown.contains(level, under), "the town's bounds are wrong");
            helper.assertTrue(refused(level, EntityType.ZOMBIE, in, MobSpawnType.NATURAL), "a zombie came up in the street");
            helper.assertFalse(refused(level, EntityType.ZOMBIE, beside, MobSpawnType.NATURAL), "none may come up beside the town");
            helper.assertFalse(refused(level, EntityType.ZOMBIE, under, MobSpawnType.NATURAL), "none may come up in the caves below");
            helper.assertFalse(refused(level, EntityType.ZOMBIE, in, MobSpawnType.SPAWNER), "a spawner no longer works there");
            helper.assertFalse(refused(level, EntityType.COW, in, MobSpawnType.NATURAL), "a cow may not come up there");
            helper.assertFalse(refused(level, ModEntities.FISHBONE_D.get(), in, MobSpawnType.NATURAL), "a Hollow may not come there");
            for (EntityType<? extends Mob> type : List.of(ModEntities.GILLIAN.get(), EntityType.CREEPER)) {
                helper.assertFalse(breaks(level, type, in) || breaks(level, type, beside), "a " + type + " breaks the town");
                helper.assertTrue(breaks(level, type, corner.offset(-80, 0, 74)), "a " + type + " breaks nothing far from it");
            }
        } finally {
            KarakuraTown.found(level, null);
        }
        helper.succeed();
    }

    private static boolean breaks(ServerLevel level, EntityType<? extends Mob> type, BlockPos at) {
        Mob mob = type.create(level);
        mob.moveTo(at, 0.0F, 0.0F);
        return EventHooks.canEntityGrief(level, mob);
    }

    private static boolean refused(ServerLevel level, EntityType<? extends Mob> type, BlockPos at, MobSpawnType reason) {
        Mob mob = type.create(level);
        mob.moveTo(at, 0.0F, 0.0F);
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, reason, null);
        KarakuraTown.onSpawnCheck(check);
        return check.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL;
    }

    /** The first visit is an advancement and a word of welcome; the name is shown again only after a while away. */
    @GameTest(template = "empty")
    public static void theFirstVisitIsMarked(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 1.0, 1.5));
        helper.assertFalse(Milestones.has(player, Milestones.KARAKURA), "they had been there before they came");
        KarakuraEvents.visit(player);
        helper.assertTrue(Milestones.has(player, Milestones.KARAKURA), "the visit was not marked");
        helper.succeed();
    }
}
