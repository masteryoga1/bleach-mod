package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.BambooFountainBlock;
import io.github.masteryoga1.bleach.block.BonsaiBlock;
import io.github.masteryoga1.bleach.block.FallenLeavesBlock;
import io.github.masteryoga1.bleach.block.GardenCropBlock;
import io.github.masteryoga1.bleach.block.GardenSaplingBlock;
import io.github.masteryoga1.bleach.block.LotusBlock;
import io.github.masteryoga1.bleach.block.RakedSandBlock;
import io.github.masteryoga1.bleach.block.RedBridgeBlock;
import io.github.masteryoga1.bleach.block.RicePlantBlock;
import io.github.masteryoga1.bleach.block.SteppingStoneBlock;
import io.github.masteryoga1.bleach.block.WisteriaBlossomsBlock;
import io.github.masteryoga1.bleach.entity.Koi;
import io.github.masteryoga1.bleach.garden.Bonsai;
import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.garden.GardenPlant;
import io.github.masteryoga1.bleach.garden.GardenRecord;
import io.github.masteryoga1.bleach.garden.GardenTree;
import io.github.masteryoga1.bleach.garden.KoiColour;
import io.github.masteryoga1.bleach.item.KoiBucketItem;
import io.github.masteryoga1.bleach.item.WateringCanItem;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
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

    /** A farmer of a village harvests wheat, but lets the garden's plants stand, which it could not sow again. */
    @GameTest(template = "field")
    public static void farmersLeaveTheGardenAlone(GameTestHelper helper) {
        try {
            lay(helper, Blocks.FARMLAND, Blocks.WHEAT);
            Villager farmer = helper.spawn(EntityType.VILLAGER, SPOT);
            farmer.setNoAi(true);
            farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER));
            farmer.getBrain().setMemory(MemoryModuleType.SECONDARY_JOB_SITE, List.of(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(SPOT))));
            long now = helper.getLevel().getGameTime();
            for (GardenPlant plant : GardenPlant.values()) {
                for (BlockPos at : BlockPos.betweenClosed(SPOT.offset(-2, 0, -2), SPOT.offset(2, 0, 2))) {
                    helper.setBlock(at, block(plant).getStateForAge(block(plant).getMaxAge()));
                }
                helper.assertFalse(new HarvestFarmland().tryStart(helper.getLevel(), farmer, now), "a farmer goes for the " + plant);
            }
            helper.setBlock(SPOT, ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE));
            helper.assertTrue(new HarvestFarmland().tryStart(helper.getLevel(), farmer, now), "a farmer leaves ripe wheat alone");
            farmer.discard();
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

    /** A pond: three blocks by three and two deep, with a rim. */
    private static void dig(GameTestHelper helper) {
        for (BlockPos at : BlockPos.betweenClosed(SPOT.offset(-2, -1, -2), SPOT.offset(2, 1, 2))) {
            boolean edge = Math.max(Math.abs(at.getX() - SPOT.getX()), Math.abs(at.getZ() - SPOT.getZ())) == 2;
            helper.setBlock(at, edge || at.getY() < SPOT.getY() ? Blocks.STONE : Blocks.WATER);
        }
    }

    private static Koi koi(GameTestHelper helper, KoiColour colour, double x) {
        Koi koi = helper.spawn(ModEntities.KOI.get(), new Vec3(x, 3.5, 4.5));
        koi.setColour(colour);
        return koi;
    }

    private static InteractionResult feed(ServerPlayer player, Koi koi, ItemStack food) {
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        return koi.interact(player, InteractionHand.MAIN_HAND);
    }

    /** Two that are fed swim together and have a young one, which a meal helps to grow; all of it goes through a save and a bucket. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void fedKoiHaveAYoungOne(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        dig(helper);
        Koi red = koi(helper, KoiColour.KOHAKU, 3.5), black = koi(helper, KoiColour.SHOWA, 5.5);
        ItemStack rice = new ItemStack(crop(GardenPlant.RICE), 5);
        helper.assertTrue(feed(player, red, rice).consumesAction() && red.isLooking() && rice.getCount() == 4, "the first ate no rice");
        feed(player, red, rice);
        helper.assertTrue(rice.getCount() == 4, "a full one ate again");
        feed(player, black, rice);
        helper.assertTrue(black.isLooking() && Garden.had(player) == 2, "two fed count as " + Garden.had(player));
        helper.succeedWhen(() -> {
            List<Koi> all = helper.getEntities(ModEntities.KOI.get());
            Koi young = all.stream().filter(Koi::isBaby).findFirst().orElse(null);
            helper.assertTrue(all.size() == 3 && young != null, "there are " + all.size() + " koi");
            helper.assertTrue(young.getBbWidth() < 0.5F * red.getBbWidth() && !red.isLooking() && !black.isLooking(), "the young one is as large, or they look on");
            CompoundTag saved = new CompoundTag();
            young.saveWithoutId(saved);
            int left = saved.getInt("Young");
            feed(player, young, rice);
            young.saveWithoutId(saved);
            helper.assertTrue(left > 0 && saved.getInt("Young") < left - 2000, "a meal left it at " + saved.getInt("Young") + " of " + left);
            Koi again = ModEntities.KOI.get().create(helper.getLevel());
            again.load(saved);
            helper.assertTrue(again.isBaby() && again.colour() == young.colour() && again.requiresCustomPersistence() && !again.removeWhenFarAway(1.0E6), "it came back as " + again.colour());
            young.setCustomName(Component.literal("Spot"));
            ItemStack water = new ItemStack(Items.WATER_BUCKET);
            feed(player, young, water);
            ItemStack bucket = player.getMainHandItem();
            helper.assertTrue(young.isRemoved() && bucket.is(ModItems.KOI_BUCKET.get()), "in the hand is " + bucket);
            ((KoiBucketItem) bucket.getItem()).checkExtraContent(player, helper.getLevel(), bucket, helper.absolutePos(SPOT));
            Koi out = helper.getEntities(ModEntities.KOI.get()).stream().filter(Koi::isBaby).findFirst().orElse(null);
            helper.assertTrue(out != null && out.colour() == young.colour() && out.hasCustomName(), "out of the bucket came " + out);
            helper.getEntities(ModEntities.KOI.get()).forEach(Koi::discard);
            clear(helper);
        });
    }

    /** What is thrown in is eaten, one by one, and whoever threw it gets the credit; a full pond has no more young ones. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void koiEatWhatIsThrownIn(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        dig(helper);
        List<Koi> many = new ArrayList<>();
        for (int i = 0; i < Koi.CROWD; i++) {
            many.add(koi(helper, KoiColour.OGON, 3.5 + i % 3));
        }
        ItemEntity bread = helper.spawnItem(Items.BREAD, 4.5F, 4.5F, 4.5F);
        bread.getItem().setCount(3);
        bread.setThrower(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(!bread.isAlive() && player.getData(SoulAttachments.GARDEN).has(KoiColour.OGON.noted()), "the bread lies there");
            helper.assertTrue(many.stream().noneMatch(Koi::isLooking), "a full pond wants more");
            many.forEach(Koi::discard);
            clear(helper);
        });
    }

    /** Every colour can come of others, or out of a bucket just made. */
    @GameTest(template = "empty")
    public static void koiComeInEveryColour(GameTestHelper helper) {
        Set<KoiColour> any = new HashSet<>(), young = new HashSet<>();
        for (int i = 0; i < 600; i++) {
            any.add(KoiColour.any(helper.getLevel().random));
            young.add(KoiColour.young(KoiColour.PLATINUM, KoiColour.GOLDFISH, helper.getLevel().random));
        }
        helper.assertTrue(any.size() == KoiColour.values().length && young.contains(KoiColour.OGON) && young.contains(KoiColour.PLATINUM) && young.contains(KoiColour.GOLDFISH), any + ", " + young);
        for (KoiColour colour : KoiColour.values()) {
            helper.assertTrue(Language.getInstance().has("koi.bleach." + colour.key()) && Garden.all().contains(colour.noted()) && KoiColour.of(colour.key()) == colour, colour + " has no name");
        }
        helper.succeed();
    }

    /** A lotus lies on water alone, is open by day and closes by night. */
    @GameTest(template = "field", batch = "lotus_night")
    public static void theLotusSleepsByNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long time = level.getDayTime();
        try {
            dig(helper);
            BlockPos top = SPOT.above(2);
            BlockState lotus = ModBlocks.PINK_LOTUS.get().defaultBlockState();
            helper.assertTrue(lotus.canSurvive(level, helper.absolutePos(top)) && !lotus.canSurvive(level, helper.absolutePos(top.east(2))), "it lies on stone, or on no water");
            helper.setBlock(top, lotus);
            level.setDayTime(18_000L);
            helper.getBlockState(top).randomTick(level, helper.absolutePos(top), level.random);
            helper.assertFalse(helper.getBlockState(top).getValue(LotusBlock.OPEN), "it is open at midnight");
            level.setDayTime(30_000L);
            helper.getBlockState(top).randomTick(level, helper.absolutePos(top), level.random);
            helper.assertTrue(helper.getBlockState(top).getValue(LotusBlock.OPEN), "it is closed at noon");
            helper.setBlock(top, Blocks.AIR);
        } finally {
            level.setDayTime(time);
            clear(helper);
        }
        helper.succeed();
    }

    /** Pieces of a bridge join by themselves: up at one end, down at the other, handrails on its sides only, however it is turned. */
    @GameTest(template = "field")
    public static void aBridgeJoinsItself(GameTestHelper helper) {
        BlockState piece = ModBlocks.RED_BRIDGE.get().defaultBlockState().setValue(RedBridgeBlock.AXIS, Direction.Axis.X);
        for (int x = 2; x <= 4; x++) {
            for (int z = 3; z <= 4; z++) {
                helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(x, 2, z)), Block.updateFromNeighbourShapes(piece, helper.getLevel(), helper.absolutePos(new BlockPos(x, 2, z))));
            }
        }
        for (int x = 2; x <= 4; x++) {
            for (int z = 3; z <= 4; z++) {
                BlockState state = helper.getBlockState(new BlockPos(x, 2, z));
                // Its front is the west, so its left is the south.
                helper.assertTrue(state.getValue(RedBridgeBlock.FRONT) == x > 2 && state.getValue(RedBridgeBlock.BACK) == x < 4
                        && state.getValue(RedBridgeBlock.LEFT) == (z == 4) && state.getValue(RedBridgeBlock.RIGHT) == (z == 3), x + ", " + z + " is " + state);
                for (Rotation turn : Rotation.values()) {
                    helper.assertTrue(state.rotate(turn).rotate(Rotation.values()[(4 - turn.ordinal()) % 4]) == state, turn + " and back makes another of " + state);
                }
                for (Mirror mirror : Mirror.values()) {
                    helper.assertTrue(state.mirror(mirror).mirror(mirror) == state, mirror + " twice makes another of " + state);
                }
            }
        }
        BlockState corner = helper.getBlockState(new BlockPos(2, 2, 3)).rotate(Rotation.CLOCKWISE_90);
        // The west end with its rail to the north is now the north end with its rail to the east.
        helper.assertTrue(!corner.getValue(RedBridgeBlock.FRONT) && corner.getValue(RedBridgeBlock.BACK) && corner.getValue(RedBridgeBlock.RIGHT) && !corner.getValue(RedBridgeBlock.LEFT), "turned it is " + corner);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 4)).getValue(RedBridgeBlock.RIGHT) && !helper.getBlockState(new BlockPos(2, 2, 3)).getValue(RedBridgeBlock.BACK), "it did not see that a piece is gone");
        for (BlockPos pos : BlockPos.betweenClosed(2, 2, 3, 4, 2, 4)) {
            helper.setBlock(pos, Blocks.AIR);
        }
        helper.succeed();
    }

    /** A hoe rakes sand and turns the lines, shears cut a bonsai, and a click stops the fountain. */
    @GameTest(template = "field")
    public static void handsShapeTheGarden(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        helper.setBlock(SPOT, Blocks.SAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        Set<BlockState> seen = new HashSet<>();
        for (int i = 0; i < RakedSandBlock.Lines.values().length; i++) {
            click(helper, player, SPOT);
            helper.assertTrue(helper.getBlockState(SPOT).is(ModBlocks.RAKED_SAND.get()) && seen.add(helper.getBlockState(SPOT)), "after " + i + " more strokes it is " + helper.getBlockState(SPOT));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        for (Bonsai bonsai : Bonsai.values()) {
            helper.setBlock(SPOT, ModBlocks.BONSAI.get(bonsai).get());
            for (int i = 1; i <= BonsaiBlock.SHAPES; i++) {
                helper.assertTrue(helper.getBlockState(SPOT).getValue(BonsaiBlock.SHAPE) == i, bonsai + " is " + helper.getBlockState(SPOT));
                click(helper, player, SPOT);
            }
            helper.assertTrue(helper.getBlockState(SPOT).getValue(BonsaiBlock.SHAPE) == 1, bonsai + " has too many shapes");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.setBlock(SPOT, ModBlocks.BAMBOO_FOUNTAIN.get());
        helper.assertTrue(helper.getBlockState(SPOT).getValue(BambooFountainBlock.RUNNING), "it stands still");
        click(helper, player, SPOT);
        helper.assertFalse(helper.getBlockState(SPOT).getValue(BambooFountainBlock.RUNNING), "it runs on");
        helper.setBlock(SPOT, Blocks.AIR);
        helper.succeed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        BlockPos pos = helper.absolutePos(at);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), Direction.UP, pos, false));
    }

    /** All there is to have in a garden makes a master gardener, and one thing less does not. */
    @GameTest(template = "field")
    public static void whoHasHadAllIsAMaster(GameTestHelper helper) {
        ServerPlayer player = gardener(helper);
        List<String> all = Garden.all();
        helper.assertTrue(all.size() == 16 && new HashSet<>(all).size() == 16, "there are " + all);
        for (String name : all) {
            helper.assertFalse(Milestones.has(player, Milestones.GARDEN_ALL), "a master before " + name);
            Garden.note(player, name);
        }
        helper.assertTrue(Milestones.has(player, Milestones.GARDEN_ALL) && Garden.had(player) == 16, "no master after all of them");
        helper.succeed();
    }

    /** A shallow pond that freezes does the koi in it no harm, and once it thaws the koi swims again. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void koiSleepInTheIce(GameTestHelper helper) {
        dig(helper);
        Koi koi = koi(helper, KoiColour.SHOWA, 4.5);
        koi.setAirSupply(20);
        BlockPos.betweenClosed(SPOT.offset(-1, 0, -1), SPOT.offset(1, 0, 1)).forEach(at -> helper.setBlock(at, Blocks.ICE));
        // Never harmed, in the ice or after it: checked on every tick, not only at the end.
        helper.onEachTick(() -> helper.assertTrue(koi.isAlive() && koi.getHealth() == koi.getMaxHealth(),
                "at tick " + helper.getTick() + " it has " + koi.getHealth() + " of its health"));
        helper.runAfterDelay(160, () -> BlockPos.betweenClosed(SPOT.offset(-1, 0, -1), SPOT.offset(1, 0, 1))
                .forEach(at -> helper.setBlock(at, Blocks.WATER)));
        helper.runAfterDelay(220, () -> helper.succeedWhen(() -> {
            helper.assertTrue(koi.isInWater(), "after the thaw it is out of the water at " + koi.position());
            koi.discard();
            clear(helper);
        }));
    }

    /** Koi swim with their backs out of the water, and never leap out of it: by the edge they would land on the bank, and die there. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void koiStayInThePond(GameTestHelper helper) {
        dig(helper);
        List<Koi> all = List.of(koi(helper, KoiColour.KOHAKU, 3.5), koi(helper, KoiColour.GOLDFISH, 4.5), koi(helper, KoiColour.ASAGI, 5.5));
        all.get(2).setBaby(true);
        double surface = helper.absoluteVec(new Vec3(0.0, SPOT.getY() + 1.0 + 8.0 / 9.0, 0.0)).y;
        boolean[] back = new boolean[1];
        helper.onEachTick(() -> {
            if (helper.getTick() < 5) {
                return;
            }
            for (Koi koi : all) {
                helper.assertTrue(koi.isInWater() && koi.getY() < surface, "the " + koi.colour() + " leapt to " + (koi.getY() - surface) + " over the water at tick " + helper.getTick());
                back[0] |= koi.getBoundingBox().maxY > surface;
            }
        });
        helper.runAfterDelay(260, () -> {
            helper.assertTrue(back[0], "no back was ever seen");
            all.forEach(Koi::discard);
            clear(helper);
            helper.succeed();
        });
    }

    /** A dispenser lets a koi out of its bucket, as it does any fish. */
    @GameTest(template = "field")
    public static void aDispenserLetsAKoiOut(GameTestHelper helper) {
        dig(helper);
        helper.setBlock(SPOT, Blocks.AIR);
        BlockPos up = SPOT.above();
        helper.setBlock(up, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.DOWN));
        DispenserBlockEntity dispenser = helper.getBlockEntity(up);
        dispenser.setItem(0, new ItemStack(ModItems.KOI_BUCKET.get()));
        helper.setBlock(up.above(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getEntities(ModEntities.KOI.get()).size() == 1 && dispenser.getItem(0).is(Items.BUCKET) && helper.getBlockState(SPOT).is(Blocks.WATER), "there are " + helper.getEntities(ModEntities.KOI.get()).size() + " koi, and in it is " + dispenser.getItem(0));
            helper.getEntities(ModEntities.KOI.get()).forEach(Koi::discard);
            helper.setBlock(up.above(), Blocks.AIR);
            clear(helper);
        });
    }

    /** What walks finds its way over a bridge, and over stones in the water, and round a lantern. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void animalsWalkOverTheBridge(GameTestHelper helper) {
        // A ditch too deep to get out of, from wall to wall.
        for (BlockPos at : BlockPos.betweenClosed(0, 2, 0, 8, 4, 8)) {
            boolean ditch = at.getX() >= 3 && at.getX() <= 5;
            helper.setBlock(at, at.getY() == 4 || ditch ? Blocks.AIR : Blocks.STONE);
        }
        for (int x = 2; x <= 6; x++) {
            BlockPos at = new BlockPos(x, 4, 4);
            helper.getLevel().setBlockAndUpdate(helper.absolutePos(at), Block.updateFromNeighbourShapes(ModBlocks.RED_BRIDGE.get().defaultBlockState().setValue(RedBridgeBlock.AXIS, Direction.Axis.X), helper.getLevel(), helper.absolutePos(at)));
        }
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(1.5, 4.0, 4.5));
        pig.goalSelector.removeAllGoals(goal -> true);
        BlockPos there = helper.absolutePos(new BlockPos(7, 4, 4));
        helper.onEachTick(() -> {
            if (pig.getNavigation().isDone()) {
                pig.getNavigation().moveTo(there.getX() + 0.5, there.getY(), there.getZ() + 0.5, 1.2);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.distanceToSqr(Vec3.atBottomCenterOf(there)) < 1.5, "it is at " + helper.relativeVec(pig.position()));
            pig.discard();
            for (Block block : List.of(ModBlocks.STONE_LANTERN.get(), ModBlocks.BAMBOO_FOUNTAIN.get(), ModBlocks.BONSAI.get(Bonsai.PINE).get())) {
                helper.assertFalse(block.defaultBlockState().isPathfindable(PathComputationType.LAND), block + " is walked through");
            }
            BlockState stone = ModBlocks.STEPPING_STONE.get().defaultBlockState();
            helper.assertTrue(stone.isPathfindable(PathComputationType.LAND) && !stone.setValue(SteppingStoneBlock.WATERLOGGED, true).isPathfindable(PathComputationType.LAND), "stones are no steps");
            BlockPos.betweenClosed(0, 2, 0, 8, 4, 8).forEach(at -> helper.setBlock(at, Blocks.AIR));
        });
    }
}
