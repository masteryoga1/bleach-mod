package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.CushionBlock;
import io.github.masteryoga1.bleach.entity.Seat;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What furnishes a house, in use: the sliding door, the cushion and the paper lantern. How each is made is {@link SeireiteiBlocksTests}'. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FurnitureTests {
    private FurnitureTests() {
    }

    /** Uses the block here, as this player's empty hand would. */
    static InteractionResult use(GameTestHelper helper, Player player, BlockPos spot) {
        BlockPos at = helper.absolutePos(spot);
        return helper.getBlockState(spot).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static void hang(GameTestHelper helper, BlockPos spot, Direction facing, DoorHingeSide hinge) {
        BlockState door = ModBlocks.SLIDING_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.HINGE, hinge);
        helper.setBlock(spot, door);
        helper.setBlock(spot.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Shut it bars the way; open it leaves its edge, on the side it slid to. */
    @GameTest(template = "lane")
    public static void aDoorSlidesAside(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos spot = new BlockPos(4, 2, 1);
        BlockPos at = helper.absolutePos(spot);
        try {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (DoorHingeSide hinge : DoorHingeSide.values()) {
                    hang(helper, spot, facing, hinge);
                    Direction to = hinge == DoorHingeSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise();
                    AABB shut = helper.getBlockState(spot).getCollisionShape(helper.getLevel(), at).bounds();
                    // It runs in the half of the block that is nearer to whoever set it down, clear of a pane in the middle.
                    Vec3 off = shut.getCenter().subtract(0.5, 0.5, 0.5);
                    helper.assertTrue(Math.max(shut.getXsize(), shut.getZsize()) == 1.0 && off.dot(Vec3.atLowerCornerOf(facing.getNormal())) == -0.1875,
                            "a shut door facing " + facing + " is " + shut);
                    helper.assertTrue(use(helper, player, spot).consumesAction() && helper.getBlockState(spot.above()).getValue(DoorBlock.OPEN), "a hand did not open both halves");
                    AABB open = helper.getBlockState(spot.above()).getCollisionShape(helper.getLevel(), at).bounds();
                    helper.assertTrue(Math.max(open.getXsize(), open.getZsize()) == 0.125
                            && open.getCenter().subtract(0.5, 0.5, 0.5).dot(Vec3.atLowerCornerOf(to.getNormal())) == 0.4375, "an open door facing " + facing + ", " + hinge + ", is " + open);
                    helper.setBlock(spot, Blocks.AIR);
                    helper.assertTrue(helper.getBlockState(spot.above()).isAir(), "a half was left");
                }
            }
        } finally {
            helper.setBlock(spot, Blocks.AIR);
        }
        helper.succeed();
    }

    /** Two that meet open and shut as one; one that slides the same way as its neighbour is let be. */
    @GameTest(template = "lane")
    public static void twoDoorsOpenTogether(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Seen by one who looks south, east is on the left.
        BlockPos left = new BlockPos(5, 2, 1), right = new BlockPos(4, 2, 1), third = new BlockPos(3, 2, 1);
        try {
            hang(helper, left, Direction.SOUTH, DoorHingeSide.LEFT);
            hang(helper, right, Direction.SOUTH, DoorHingeSide.RIGHT);
            hang(helper, third, Direction.SOUTH, DoorHingeSide.RIGHT);
            for (BlockPos used : List.of(left, right.above())) {
                boolean open = !helper.getBlockState(left).getValue(DoorBlock.OPEN);
                use(helper, player, used);
                for (BlockPos each : List.of(left, left.above(), right, right.above())) {
                    helper.assertTrue(helper.getBlockState(each).getValue(DoorBlock.OPEN) == open, each + " did not go with " + used);
                }
                helper.assertTrue(!helper.getBlockState(third).getValue(DoorBlock.OPEN), "the third went along");
            }
            use(helper, player, third);
            helper.assertTrue(helper.getBlockState(third).getValue(DoorBlock.OPEN) && !helper.getBlockState(right).getValue(DoorBlock.OPEN), "the third took its neighbour along");
        } finally {
            List.of(left, right, third).forEach(each -> helper.setBlock(each, Blocks.AIR));
        }
        helper.succeed();
    }

    /** One player sits on a cushion, is saved with its seat, and stands on the floor's side of things when the cushion goes. */
    @GameTest(template = "field")
    public static void aCushionIsSatOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5);
        BlockPos spot = new BlockPos(5, 2, 6), at = helper.absolutePos(spot);
        helper.setBlock(spot, ModBlocks.CUSHION.get());
        two.setShiftKeyDown(true);
        helper.assertTrue(!use(helper, two, spot).consumesAction(), "one who sneaks sat down");
        two.setShiftKeyDown(false);
        helper.setBlock(spot.above(), Blocks.STONE);
        helper.assertTrue(!use(helper, one, spot).consumesAction() && !one.isPassenger(), "one sat down with the head in a stone");
        helper.setBlock(spot.above(), Blocks.AIR);
        helper.assertTrue(use(helper, one, spot).consumesAction() && one.getVehicle() instanceof Seat, "nobody sat down");
        helper.assertTrue(!use(helper, two, spot).consumesAction() && !two.isPassenger(), "two sat down on one");
        Seat seat = (Seat) one.getVehicle();
        CompoundTag saved = one.saveWithoutId(new CompoundTag()).getCompound("RootVehicle").getCompound("Entity");
        Entity back = EntityType.loadEntityRecursive(saved, level, each -> each);
        helper.assertTrue(back instanceof Seat && back.position().equals(seat.position()) && !seat.shouldBeSaved(), "saved with the player: " + saved);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    // The other comes back into the game on a seat of its own, from before.
                    back.setUUID(Mth.createInsecureUUID());
                    level.addFreshEntity(back);
                    two.startRiding(back, true);
                })
                .thenExecuteAfter(3, () -> helper.assertTrue(one.getVehicle() == seat && back.isRemoved() && !two.isPassenger(), "it was thrown off, or two sit on one"))
                .thenExecute(() -> helper.setBlock(spot, Blocks.AIR))
                .thenExecuteAfter(2, () -> {
                    double over = one.getY() - at.getY();
                    helper.assertTrue(!one.isPassenger() && seat.isRemoved() && over >= -0.01 && over <= CushionBlock.HEIGHT + 0.01, "the cushion went, and it is " + over + " over the floor");
                })
                .thenExecute(() -> {
                    helper.setBlock(spot, ModBlocks.CUSHION.get());
                    use(helper, two, spot);
                    two.stopRiding();
                    helper.assertTrue(Math.abs(two.getY() - at.getY() - CushionBlock.HEIGHT) < 0.01, "it got up at " + two.getY());
                })
                .thenExecuteAfter(2, () -> helper.assertTrue(level.getEntitiesOfClass(Seat.class, new AABB(at).inflate(1.0)).isEmpty(), "a seat was left"))
                .thenExecute(() -> {
                    helper.setBlock(spot.below(), Blocks.AIR);
                    boolean fell = helper.getBlockState(spot).isAir();
                    helper.setBlock(spot.below(), Blocks.STONE);
                    helper.setBlock(spot, Blocks.AIR);
                    helper.assertTrue(fell, "it lies on nothing");
                })
                .thenSucceed();
    }

    /** It hangs under a block or stands on one, bright as a lantern, and falls with what holds it. */
    @GameTest(template = "lane")
    public static void aPaperLanternHangsOrStands(GameTestHelper helper) {
        BlockPos beam = new BlockPos(4, 4, 1), hung = beam.below();
        BlockState lantern = ModBlocks.PAPER_LANTERN.get().defaultBlockState();
        try {
            helper.setBlock(beam, Blocks.DARK_OAK_PLANKS);
            helper.setBlock(hung, lantern.setValue(LanternBlock.HANGING, true));
            BlockState hanging = helper.getBlockState(hung);
            helper.assertTrue(hanging.getValue(LanternBlock.HANGING) && hanging.getLightEmission(helper.getLevel(), helper.absolutePos(hung)) == 15
                    && !lantern.canSurvive(helper.getLevel(), helper.absolutePos(hung)) && lantern.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 1))), "it hangs as " + hanging);
            helper.setBlock(beam, Blocks.AIR);
            helper.assertTrue(helper.getBlockState(hung).isAir(), "it hangs from nothing");
        } finally {
            helper.setBlock(hung, Blocks.AIR);
            helper.setBlock(beam, Blocks.AIR);
        }
        helper.succeed();
    }
}
