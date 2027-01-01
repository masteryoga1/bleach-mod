package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.FallenLeavesBlock;
import io.github.masteryoga1.bleach.block.GardenCropBlock;
import io.github.masteryoga1.bleach.block.GardenSaplingBlock;
import io.github.masteryoga1.bleach.block.RicePlantBlock;
import io.github.masteryoga1.bleach.block.WisteriaBlossomsBlock;
import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.garden.GardenRecord;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.item.WateringCanItem;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The garden: what is planted and where, how it is picked, what the watering can does, and the trees. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class GardenTests {
    private static final BlockPos SPOT = new BlockPos(4, 3, 4);

    private GardenTests() {
    }

    private static Item crop(GardenPlant plant) {
        return ModItems.GARDEN_CROPS.get(plant).get();
    }

    private static GardenCropBlock block(GardenPlant plant) {
        return ModBlocks.GARDEN_PLANTS.get(plant).get();
    }

    private static ServerPlayer gardener(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 4.5));
        player.getInventory().clearContent();
        return player;
    }

    /** Lays a field with its edges, or a paddy: earth under one block of water. */
    private static void lay(GameTestHelper helper, Block ground, Block over) {
        for (BlockPos at : BlockPos.betweenClosed(SPOT.offset(-2, -1, -2), SPOT.offset(2, -1, 2))) {
            helper.setBlock(at, ground);
            boolean edge = Math.max(Math.abs(at.getX() - SPOT.getX()), Math.abs(at.getZ() - SPOT.getZ())) == 2;
            helper.setBlock(at.above(), edge && over != Blocks.AIR ? Blocks.STONE : over);
        }
    }

    private static void clear(GameTestHelper helper) {
        for (BlockPos at : BlockPos.betweenClosed(SPOT.offset(-2, -1, -2), SPOT.offset(2, 1, 2))) {
            helper.setBlock(at, Blocks.AIR);
        }
        helper.killAllEntitiesOfClass(ItemEntity.class);
    }

    /** One of what this player holds, used on the top of the block here, as its hand does it. */
    private static void plant(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos ground) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = helper.absolutePos(ground);
        stack.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false)));
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "field")
    public static void everyPlantIsSownAndPickedAndGrowsAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = gardener(helper);
        try {
            lay(helper, Blocks.FARMLAND, Blocks.AIR);
            int known = 0;
            for (GardenPlant plant : GardenPlant.values()) {
                ItemStack seed = new ItemStack(crop(plant), 2);
                plant(helper, player, seed, SPOT.below());
                BlockState sown = helper.getBlockState(SPOT);
                helper.assertTrue(sown.is(block(plant)) && sown.getValue(GardenCropBlock.AGE) == 0 && seed.getCount() == 1, plant + " was sown as " + sown);
                helper.assertTrue(sown.is(BlockTags.CROPS) != (plant == GardenPlant.RICE) && !(plant == GardenPlant.RICE && sown.is(BlockTags.BEE_GROWABLES)) && sown.is(BlockTags.MAINTAINS_FARMLAND), plant + " is no crop to others");
                // Not ripe: a hand does nothing to it.
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                BlockPos at = helper.absolutePos(SPOT);
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
                helper.assertFalse(sown.useWithoutItem(level, player, hit).consumesAction(), plant + " was picked as a seedling");
                for (int i = 0; i < 200 && !block(plant).isMaxAge(helper.getBlockState(SPOT)); i++) {
                    block(plant).performBonemeal(level, level.random, at, helper.getBlockState(SPOT));
                }
                BlockState ripe = helper.getBlockState(SPOT);
                helper.assertTrue(block(plant).isMaxAge(ripe), plant + " never ripened");
                helper.assertTrue(ripe.useWithoutItem(level, player, hit).consumesAction(), plant + " was not picked");
                helper.assertTrue(helper.getBlockState(SPOT).equals(ripe.setValue(GardenCropBlock.AGE, plant.after())), plant + " stands as " + helper.getBlockState(SPOT) + " once picked");
                int got = dropped(helper, crop(plant));
                // Two to five of them, less the one that is planted again.
                int least = plant.isReplanted() ? 1 : 2;
                helper.assertTrue(got >= least && got <= least + 2, "one " + plant + " gave " + got);
                known++;
                GardenRecord record = player.getData(SoulAttachments.GARDEN);
                helper.assertTrue(record.has(plant.getSerializedName()) && Garden.had(player) == known, "it knows " + record + " after " + plant);
                helper.assertTrue(Milestones.has(player, Milestones.GARDEN), "no advancement for a plant picked");
                helper.setBlock(SPOT, Blocks.AIR);
                helper.killAllEntitiesOfClass(ItemEntity.class);
            }
            GardenRecord record = player.getData(SoulAttachments.GARDEN);
            helper.assertTrue(GardenRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).flatMap(tag -> GardenRecord.CODEC.parse(NbtOps.INSTANCE, tag)).getOrThrow().equals(record), "the record came back changed");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "field")
    public static void riceStandsInWaterOneBlockDeep(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        GardenCropBlock rice = block(GardenPlant.RICE);
        try {
            lay(helper, Blocks.DIRT, Blocks.WATER);
            plant(helper, player, new ItemStack(crop(GardenPlant.RICE)), SPOT.below());
            BlockState sown = helper.getBlockState(SPOT);
            helper.assertTrue(sown.is(rice) && sown.getValue(RicePlantBlock.WATERLOGGED) && sown.getFluidState().isSource(), "rice in a paddy stands as " + sown);
            BlockPos at = helper.absolutePos(SPOT);
            for (int i = 0; i < 200 && !rice.isMaxAge(helper.getBlockState(SPOT)); i++) {
                helper.getBlockState(SPOT).randomTick(helper.getLevel(), at, helper.getLevel().random);
            }
            BlockState ripe = helper.getBlockState(SPOT);
            helper.assertTrue(rice.isMaxAge(ripe) && ripe.getValue(RicePlantBlock.WATERLOGGED), "it grew to " + ripe);
            // Its water taken away, it does not stay on earth alone.
            ((RicePlantBlock) ripe.getBlock()).pickupBlock(player, helper.getLevel(), at, ripe);
            helper.assertBlockPresent(Blocks.AIR, SPOT);
            helper.setBlock(SPOT, Blocks.WATER);
            // Nothing else of the garden does, nor rice in deep water, or on dry earth.
            plant(helper, player, new ItemStack(crop(GardenPlant.DAIKON)), SPOT.below().east());
            helper.assertBlockPresent(Blocks.WATER, SPOT.east());
            helper.setBlock(SPOT.above().west(), Blocks.WATER);
            plant(helper, player, new ItemStack(crop(GardenPlant.RICE)), SPOT.below().west());
            helper.assertBlockPresent(Blocks.WATER, SPOT.west());
            helper.setBlock(SPOT.above().west(), Blocks.AIR);
            helper.setBlock(SPOT.south(), Blocks.AIR);
            helper.setBlock(SPOT.above().south(), Blocks.AIR);
            plant(helper, player, new ItemStack(crop(GardenPlant.RICE)), SPOT.below().south());
            helper.assertFalse(helper.getBlockState(SPOT.south()).is(rice) && !helper.getBlockState(SPOT.south()).getValue(RicePlantBlock.WATERLOGGED), "rice grows on dry earth");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    /** A can is filled at water, wets a field, has plants grow faster, puts a fire out, and is empty in the end. */
    @GameTest(template = "field")
    public static void theCanWatersTheGarden(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = gardener(helper);
        WateringCanItem item = ModItems.WATERING_CAN.get();
        try {
            lay(helper, Blocks.FARMLAND, Blocks.AIR);
            ItemStack can = new ItemStack(item);
            player.setItemInHand(InteractionHand.MAIN_HAND, can);
            player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(Vec3.atBottomCenterOf(SPOT)));
            helper.assertFalse(item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction() || player.isUsingItem(), "an empty can pours");
            helper.setBlock(SPOT, Blocks.WATER);
            helper.assertTrue(item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction() && WateringCanItem.water(can) == WateringCanItem.FULL, "water fills no can");
            helper.setBlock(SPOT, block(GardenPlant.DAIKON));
            helper.setBlock(SPOT.below().east(), Blocks.STONE);
            helper.setBlock(SPOT.east(), Blocks.FIRE);
            item.use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.isUsingItem(), "a full can does not pour");
            item.onUseTick(level, player, can, 100);
            helper.assertTrue(WateringCanItem.water(can) == WateringCanItem.FULL - 1, "one splash leaves " + WateringCanItem.water(can));
            helper.assertBlockNotPresent(Blocks.FIRE, SPOT.east());
            helper.assertTrue(helper.getBlockState(SPOT.below()).getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE, "the field is dry");
            // By itself it would do nothing in so little time.
            int cans = 0;
            while (!block(GardenPlant.DAIKON).isMaxAge(helper.getBlockState(SPOT)) && cans < 60) {
                can.set(ModComponents.WATER, WateringCanItem.FULL);
                for (int i = 0; i < WateringCanItem.FULL; i++) {
                    item.onUseTick(level, player, can, 100);
                }
                cans++;
            }
            helper.assertTrue(cans < 60, "it never ripened under the can");
            helper.assertTrue(WateringCanItem.water(can) == 0, "the can still holds " + WateringCanItem.water(can));
            item.onUseTick(level, player, can, 100);
            helper.assertFalse(player.isUsingItem(), "an empty can goes on pouring");
            // With the can in hand a click on a ripe plant waters it and picks nothing.
            BlockPos at = helper.absolutePos(SPOT);
            helper.assertFalse(helper.getBlockState(SPOT).useItemOn(can, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)).consumesAction(), "the can picks");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    /** Cut grass has each of them in it some time; shears cut grass alone. */
    @GameTest(template = "field")
    public static void grassHidesSeeds(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        BlockPos at = helper.absolutePos(SPOT);
        Set<Item> found = new HashSet<>();
        int some = 0;
        for (int i = 0; i < 2000; i++) {
            List<ItemStack> drops = Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), helper.getLevel(), at, null, player, ItemStack.EMPTY);
            for (ItemStack each : drops) {
                if (ModItems.GARDEN_CROPS.values().stream().anyMatch(each::is)) {
                    found.add(each.getItem());
                    some++;
                }
            }
            helper.assertTrue(Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), helper.getLevel(), at, null, player, new ItemStack(Items.SHEARS)).stream().allMatch(stack -> stack.is(Items.SHORT_GRASS)), "shears found a seed");
        }
        helper.assertTrue(found.size() == GardenPlant.values().length && some > 120 && some < 290, "2000 tufts hid " + some + " of " + found);
        helper.succeed();
    }

    /** Each sapling is set by a hand, noted, and grows to a tree of its own leaves, with some of them on the ground about it, and none on a floor. */
    @GameTest(template = "field", skyAccess = true)
    public static void everyTreeGrows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = gardener(helper);
        List<BlockPos> room = new ArrayList<>();
        BlockPos.betweenClosed(SPOT.offset(-8, 0, -8), SPOT.offset(8, 14, 8)).forEach(at -> room.add(at.immutable()));
        try {
            for (GardenTree tree : GardenTree.values()) {
                int trees = 0, leaves = 0, blossoms = 0, fallen = 0;
                for (int i = 0; i < 6; i++) {
                    for (BlockPos at : BlockPos.betweenClosed(SPOT.offset(-3, -1, -3), SPOT.offset(3, -1, 3))) {
                        helper.setBlock(at, at.getX() > SPOT.getX() + 1 ? Blocks.STONE : Blocks.GRASS_BLOCK);
                    }
                    plant(helper, player, new ItemStack(ModItems.SAPLINGS.get(tree).get()), SPOT.below());
                    BlockState sapling = helper.getBlockState(SPOT);
                    helper.assertTrue(sapling.is(ModBlocks.SAPLINGS.get(tree).get()) && sapling.is(BlockTags.SAPLINGS), tree + " was planted as " + sapling);
                    helper.assertTrue(player.getData(SoulAttachments.GARDEN).has(tree.getSerializedName()), tree + " is not noted");
                    BlockPos at = helper.absolutePos(SPOT);
                    GardenSaplingBlock block = ModBlocks.SAPLINGS.get(tree).get();
                    for (int k = 0; k < 20 && helper.getBlockState(SPOT).is(block); k++) {
                        block.advanceTree(level, at, helper.getBlockState(SPOT), level.random);
                    }
                    trees += helper.getBlockState(SPOT).is(BlockTags.LOGS) ? 1 : 0;
                    for (BlockPos each : room) {
                        BlockState state = helper.getBlockState(each);
                        leaves += state.is(ModBlocks.LEAVES.get(tree).get()) ? 1 : 0;
                        blossoms += state.is(ModBlocks.WISTERIA_BLOSSOMS.get()) ? 1 : 0;
                        if (state.is(ModBlocks.FALLEN_LEAVES.get(tree).get())) {
                            fallen++;
                            helper.assertTrue(helper.getBlockState(each.below()).is(BlockTags.DIRT), "leaves fell on " + helper.getBlockState(each.below()));
                        }
                    }
                    room.stream().filter(each -> !helper.getBlockState(each).isAir()).forEach(each -> level.setBlock(helper.absolutePos(each), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
                }
                helper.assertTrue(trees == 6 && leaves > 6 * 40 && fallen > 6 && (blossoms > 12) == (tree == GardenTree.WISTERIA), "six of " + tree + ": " + trees + " grew, " + leaves + " leaves, " + blossoms + " blossoms, " + fallen + " fallen");
            }
            helper.assertTrue(Garden.had(player) == GardenTree.values().length && !Milestones.has(player, Milestones.GARDEN), "planted trees count as " + Garden.had(player) + ", or as a plant picked");
        } finally {
            clear(helper);
            helper.killAllEntitiesOfClass(ItemEntity.class);
        }
        helper.succeed();
    }

    /** Blossoms are made longer by more of them, fall with what they hang from, and give back as many; a sapling goes into a pot and comes out again; leaves lie on a floor, and bone meal makes no more of them. */
    @GameTest(template = "field")
    public static void blossomsHangAndLeavesLie(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = gardener(helper);
        BlockPos beam = SPOT.above(3);
        try {
            helper.setBlock(beam, Blocks.OAK_LOG);
            ItemStack blossoms = new ItemStack(ModItems.WISTERIA_BLOSSOMS.get(), 5);
            player.setItemInHand(InteractionHand.MAIN_HAND, blossoms);
            BlockPos log = helper.absolutePos(beam);
            for (int i = 0; i < 4; i++) {
                BlockPos on = i == 0 ? log : log.below();
                blossoms.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, blossoms, new BlockHitResult(Vec3.atCenterOf(on), i == 0 ? Direction.DOWN : Direction.NORTH, on, false)));
            }
            BlockState hanging = helper.getBlockState(beam.below());
            helper.assertTrue(hanging.is(ModBlocks.WISTERIA_BLOSSOMS.get()) && hanging.getValue(WisteriaBlossomsBlock.LENGTH) == 3 && blossoms.getCount() == 2, "it hangs as " + hanging + ", " + blossoms.getCount() + " left");
            helper.setBlock(beam, Blocks.AIR);
            helper.assertBlockPresent(Blocks.AIR, beam.below());
            helper.assertTrue(dropped(helper, ModItems.WISTERIA_BLOSSOMS.get()) == 3, "three lots gave " + dropped(helper, ModItems.WISTERIA_BLOSSOMS.get()));
            helper.setBlock(SPOT.below(), Blocks.STONE);
            BlockPos at = helper.absolutePos(SPOT);
            for (GardenTree tree : GardenTree.values()) {
                ItemStack lots = new ItemStack(ModItems.FALLEN_LEAVES.get(tree).get(), 2);
                plant(helper, player, lots, SPOT.below());
                plant(helper, player, lots, SPOT.below());
                BlockState lying = helper.getBlockState(SPOT);
                helper.assertTrue(lying.is(ModBlocks.FALLEN_LEAVES.get(tree).get()) && lying.getValue(FallenLeavesBlock.AMOUNT) == 2, tree + "'s leaves lie as " + lying);
                helper.assertFalse(BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, at), "bone meal makes more leaves");
                helper.setBlock(SPOT, Blocks.FLOWER_POT);
                ItemStack sapling = new ItemStack(ModItems.SAPLINGS.get(tree).get());
                player.setItemInHand(InteractionHand.MAIN_HAND, sapling);
                helper.getBlockState(SPOT).useItemOn(sapling, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
                helper.assertBlockPresent(ModBlocks.POTTED_SAPLINGS.get(tree).get(), SPOT);
                helper.setBlock(SPOT, Blocks.AIR);
            }
        } finally {
            helper.setBlock(beam, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }
}
