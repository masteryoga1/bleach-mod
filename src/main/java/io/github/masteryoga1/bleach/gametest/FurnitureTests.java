package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.CushionBlock;
import io.github.masteryoga1.bleach.block.DisplayBlock;
import io.github.masteryoga1.bleach.block.DisplayBlockEntity;
import io.github.masteryoga1.bleach.block.LowTableBlock;
import io.github.masteryoga1.bleach.block.TallBlock;
import io.github.masteryoga1.bleach.entity.Seat;
import io.github.masteryoga1.bleach.fullbring.FullbringBond;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.FullbringLogic;
import io.github.masteryoga1.bleach.soul.ShikaiEvents;
import io.github.masteryoga1.bleach.trophy.Trophy;
import io.github.masteryoga1.bleach.trophy.WonBy;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What furnishes a house, in use: the sliding door, the cushion, the paper lantern, the low table, the sword rack, the trophy shelf, the arcade machine and the closet. How each is made is {@link SeireiteiBlocksTests}'. */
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

    /** Uses the block here, where this place of it is seen, with what this player holds: true if that did something. */
    private static boolean useSpot(GameTestHelper helper, Player player, BlockPos at, DisplayBlock.Spot spot) {
        BlockState state = helper.getLevel().getBlockState(at);
        // Where the renderer draws it: the model turned with the block, about its middle.
        Vec3 off = new Vec3(spot.x() / 16.0 - 0.5, spot.y() / 16.0 + 0.1, spot.z() / 16.0 - 0.5)
                .yRot((float) Math.toRadians(180.0F - state.getValue(DisplayBlock.FACING).toYRot()));
        BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(at).add(off), state.getValue(DisplayBlock.FACING), at, false);
        ItemInteractionResult used = state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        return used == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION ? state.useWithoutItem(helper.getLevel(), player, hit).consumesAction() : used.consumesAction();
    }

    private static DisplayBlockEntity shown(GameTestHelper helper, BlockPos at) {
        return (DisplayBlockEntity) helper.getLevel().getBlockEntity(at);
    }

    /** The rack takes two swords and nothing else, puts a released blade to sleep, and gives an empty hand the one it points at. */
    @GameTest(template = "field")
    public static void aRackHoldsTwoSwords(GameTestHelper helper) {
        Player one = ZanpakutoTests.named(helper, ZanpakutoSpirits.ZABIMARU);
        BlockPos spot = new BlockPos(5, 2, 6), at = helper.absolutePos(spot);
        helper.setBlock(spot, ModBlocks.SWORD_RACK.get());
        List<DisplayBlock.Spot> spots = ((DisplayBlock) ModBlocks.SWORD_RACK.get()).spots();
        ItemStack own = one.getMainHandItem();
        helper.assertTrue(ShikaiEvents.release(one) == ShikaiEvents.Result.RELEASED && ZanpakutoItem.blade(own).released(), "no blade was released");
        helper.assertTrue(useSpot(helper, one, at, spots.get(1)) && one.getMainHandItem().isEmpty(), "the rack did not take it");
        ItemStack hung = shown(helper, at).items().get(1);
        helper.assertTrue(ZanpakutoItem.isOwnedBy(hung, one.getUUID()) && !ZanpakutoItem.blade(hung).released(), "it hangs as " + hung.getComponents());
        for (ItemStack other : List.of(new ItemStack(Items.STICK), new ItemStack(Items.IRON_AXE))) {
            one.setItemInHand(InteractionHand.MAIN_HAND, other);
            helper.assertTrue(!useSpot(helper, one, at, spots.get(0)) && one.getMainHandItem() == other, "the rack took " + other);
        }
        // Pointed at a place that is taken, a sword goes to the other; the third stays in the hand.
        ItemStack second = new ItemStack(ModItems.ARRANCAR_BLADE.get());
        second.set(ModComponents.FULLBRING_BOND.get(), new FullbringBond(one.getUUID(), UUID.randomUUID(), 20, true, false));
        one.setItemInHand(InteractionHand.MAIN_HAND, second);
        helper.assertTrue(FullbringLogic.isReleased(second) && useSpot(helper, one, at, spots.get(1)) && shown(helper, at).items().get(0).is(ModItems.ARRANCAR_BLADE), "no room for a second");
        helper.assertTrue(!FullbringLogic.isReleased(shown(helper, at).items().get(0)), "a Fullbringer's sword hangs drawn out");
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_SWORD));
        helper.assertTrue(!useSpot(helper, one, at, spots.get(1)) && one.getMainHandItem().is(Items.STONE_SWORD), "it took a third, or swapped");
        one.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(useSpot(helper, one, at, spots.get(1)) && ZanpakutoItem.isOwnedBy(one.getMainHandItem(), one.getUUID()), "it gave " + one.getMainHandItem());
        helper.setBlock(spot, Blocks.AIR);
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.5));
        helper.assertTrue(dropped.size() == 1 && dropped.get(0).getItem().is(ModItems.ARRANCAR_BLADE), "broken, it dropped " + dropped);
        dropped.forEach(Entity::discard);
        helper.succeed();
    }

    /** Whichever way a shelf faces, a thing goes where it is pointed at; saved, sent to a client and taken down, it is the same. */
    @GameTest(template = "field")
    public static void aShelfHoldsFourTrophies(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5);
        BlockPos spot = new BlockPos(5, 2, 6), at = helper.absolutePos(spot);
        List<DisplayBlock.Spot> spots = ((DisplayBlock) ModBlocks.TROPHY_SHELF.get()).spots();
        List<Item> things = List.of(Items.APPLE, Items.CLOCK, Items.BRICK, Items.STONE);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            helper.setBlock(spot, ModBlocks.TROPHY_SHELF.get().defaultBlockState().setValue(DisplayBlock.FACING, facing));
            for (int i = 3; i >= 0; i--) {
                one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(things.get(i), 5));
                helper.assertTrue(useSpot(helper, one, at, spots.get(i)) && one.getMainHandItem().getCount() == 4, "it took none of " + things.get(i));
            }
            List<Item> held = shown(helper, at).items().stream().map(ItemStack::getItem).toList();
            helper.assertTrue(held.equals(things) && shown(helper, at).items().stream().allMatch(each -> each.getCount() == 1), "facing " + facing + " it holds " + held);
            // As a command that takes it away does: nothing is left of what it held.
            Clearable.tryClear(shown(helper, at));
            helper.setBlock(spot, Blocks.AIR);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.5)).isEmpty(), "cleared, and it dropped something");
        }
        helper.assertTrue(!DangaiTests.earned(one, Milestones.TROPHY), "an apple is no trophy");
        helper.setBlock(spot, ModBlocks.TROPHY_SHELF.get());
        ItemStack trophy = new ItemStack(ModBlocks.TROPHIES.get(Trophy.GRAND_FISHER).get());
        trophy.set(ModComponents.WON_BY, new WonBy("Nova", 1_798_000_000L));
        one.setItemInHand(InteractionHand.MAIN_HAND, trophy.copy());
        helper.assertTrue(useSpot(helper, one, at, spots.get(2)) && DangaiTests.earned(one, Milestones.TROPHY), "put up, and nothing came of it");
        DisplayBlockEntity shelf = shown(helper, at);
        var registries = helper.getLevel().registryAccess();
        DisplayBlockEntity saved = (DisplayBlockEntity) BlockEntity.loadStatic(at, shelf.getBlockState(), shelf.saveWithFullMetadata(registries), registries);
        DisplayBlockEntity seen = new DisplayBlockEntity(at, shelf.getBlockState());
        seen.loadWithComponents(shelf.getUpdateTag(registries), registries);
        helper.assertTrue(ItemStack.matches(saved.items().get(2), trophy) && ItemStack.matches(seen.items().get(2), trophy), "saved as " + saved.items() + ", seen as " + seen.items());
        // A client is told that a place is empty again, too.
        helper.assertTrue(useSpot(helper, one, at, spots.get(0)) && ItemStack.matches(one.getMainHandItem(), trophy), "it gave " + one.getMainHandItem());
        seen.loadWithComponents(shelf.getUpdateTag(registries), registries);
        helper.assertTrue(seen.items().get(2).isEmpty() && useSpot(helper, one, at, spots.get(0)) && one.getMainHandItem().isEmpty(), "it is still seen, or was not put back");
        shelf.clearContent();
        // A client is not told what is in a box; the shelf knows.
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.WRITTEN_BOOK))));
        one.setItemInHand(InteractionHand.MAIN_HAND, box.copy());
        helper.assertTrue(useSpot(helper, one, at, spots.get(0)) && ItemStack.matches(shelf.items().get(0), box), "the shelf holds " + shelf.items());
        CompoundTag told = shelf.getUpdateTag(registries);
        seen.loadWithComponents(told, registries);
        helper.assertTrue(seen.items().get(0).is(Items.SHULKER_BOX) && !told.toString().contains("written_book"), "a client is told " + told);
        shelf.clearContent();
        helper.setBlock(spot, Blocks.AIR);
        helper.succeed();
    }

    /** Tables side by side have legs at the corners of the whole alone; neither fire nor water takes what shows things. */
    @GameTest(template = "field")
    public static void tablesJoin(GameTestHelper helper) {
        BlockPos middle = new BlockPos(5, 2, 5), at = helper.absolutePos(middle);
        BlockState table = ModBlocks.LOW_TABLE.get().defaultBlockState();
        ServerPlayer one = FriendsTests.soul(helper, 2.5, 2.5);
        one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.LOW_TABLE.get(), 2));
        for (BlockPos each : List.of(middle, middle.east())) {
            BlockPos under = helper.absolutePos(each.below());
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(under).add(0.0, 0.5, 0.0), Direction.UP, under, false);
            one.getMainHandItem().useOn(new UseOnContext(one, InteractionHand.MAIN_HAND, hit));
        }
        BlockState west = helper.getBlockState(middle), east = helper.getBlockState(middle.east());
        helper.assertTrue(west.getValue(LowTableBlock.JOINED.get(Direction.EAST)) && east.getValue(LowTableBlock.JOINED.get(Direction.WEST))
                && !west.getValue(LowTableBlock.JOINED.get(Direction.WEST)), west + " and " + east);
        // Two legs less each: under the top there is something at the west end only.
        helper.assertTrue(west.getShape(helper.getLevel(), at).toAabbs().stream().filter(box -> box.minY == 0.0).allMatch(box -> box.maxX < 0.5), "the west one's legs");
        helper.assertTrue(table.getShape(helper.getLevel(), at).toAabbs().stream().filter(box -> box.minY == 0.0).count() == 4, "one alone has not four legs");
        helper.assertTrue(west.rotate(Rotation.CLOCKWISE_90).getValue(LowTableBlock.JOINED.get(Direction.SOUTH))
                && west.mirror(Mirror.FRONT_BACK).getValue(LowTableBlock.JOINED.get(Direction.WEST)), "turned or mirrored, it joins elsewhere");
        helper.setBlock(middle.east(), Blocks.AIR);
        helper.assertTrue(!helper.getBlockState(middle).getValue(LowTableBlock.JOINED.get(Direction.EAST)), "it joins nothing");
        helper.setBlock(middle, Blocks.AIR);
        for (Block each : List.of(ModBlocks.LOW_TABLE.get(), ModBlocks.SWORD_RACK.get(), ModBlocks.TROPHY_SHELF.get())) {
            BlockState state = each.defaultBlockState();
            helper.assertTrue(!state.isFlammable(helper.getLevel(), at, Direction.UP) && !state.ignitedByLava() && !state.canBeReplaced(Fluids.LAVA), "lava takes " + each);
        }
        helper.succeed();
    }

    /** The arcade machine and the closet stand two high, their front towards who set them down; a hand on either half is taken; and either half gone, the other goes too, with one of them to show for it. */
    @GameTest(template = "field")
    public static void whatStandsTwoHigh(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        player.setYRot(0.0F);
        BlockPos spot = new BlockPos(4, 2, 4);
        for (Block each : List.of(ModBlocks.ARCADE_MACHINE.get(), ModBlocks.CLOSET.get())) {
            for (BlockPos broken : List.of(spot, spot.above())) {
                ItemStack item = new ItemStack(each);
                BlockPos floor = helper.absolutePos(spot.below());
                helper.setBlock(spot.below(), Blocks.STONE);
                player.setItemInHand(InteractionHand.MAIN_HAND, item);
                item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
                BlockState lower = helper.getBlockState(spot), upper = helper.getBlockState(spot.above());
                helper.assertTrue(item.isEmpty() && lower.is(each) && upper.is(each) && lower.getValue(TallBlock.HALF) == DoubleBlockHalf.LOWER
                        && upper.getValue(TallBlock.HALF) == DoubleBlockHalf.UPPER && lower.getValue(TallBlock.FACING) == Direction.NORTH
                        && upper.getValue(TallBlock.FACING) == Direction.NORTH && (each != ModBlocks.ARCADE_MACHINE.get() || upper.getLightEmission() > 0), "set down as " + lower + " under " + upper);
                helper.assertTrue(use(helper, player, spot).consumesAction() && use(helper, player, spot.above()).consumesAction(), "a hand on it does nothing");
                helper.getLevel().destroyBlock(helper.absolutePos(broken), true, player);
                helper.assertTrue(helper.getBlockState(spot).isAir() && helper.getBlockState(spot.above()).isAir(), "a half is left");
                List<ItemEntity> left = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(spot)).inflate(2.0), drop -> drop.getItem().is(each.asItem()));
                helper.assertTrue(left.size() == 1 && left.getFirst().getItem().getCount() == 1, "it leaves " + left);
                left.forEach(Entity::discard);
            }
        }
        helper.succeed();
    }
}
