package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.DisplayBlock;
import io.github.masteryoga1.bleach.block.FishTankBlock;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What becomes of a caught fish: a tank to look at it in, and the fire. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FishTankTests {
    private static final BlockPos SPOT = new BlockPos(5, 2, 6);

    private FishTankTests() {
    }

    private static ItemStack fish(SpiritFish kind, int count) {
        return ModItems.SPIRIT_FISH.get(kind).toStack(count);
    }

    /** It takes four, one at a time, of what this mod's rod catches and nothing else; a fifth is neither taken nor eaten; all come out as they went in. */
    @GameTest(template = "field")
    public static void aTankHoldsFourFish(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5);
        BlockPos at = helper.absolutePos(SPOT);
        List<DisplayBlock.Spot> spots = ((DisplayBlock) ModBlocks.FISH_TANK.get()).spots();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            helper.setBlock(SPOT, ModBlocks.FISH_TANK.get().defaultBlockState().setValue(DisplayBlock.FACING, facing));
            for (int i = 3; i >= 0; i--) {
                one.setItemInHand(InteractionHand.MAIN_HAND, fish(SpiritFish.values()[i], 2));
                helper.assertTrue(FurnitureTests.useSpot(helper, one, at, spots.get(i)) && one.getMainHandItem().getCount() == 1, "facing " + facing + " it took none of " + SpiritFish.values()[i]);
                helper.assertTrue(FurnitureTests.shown(helper, at).items().get(i).is(ModItems.SPIRIT_FISH.get(SpiritFish.values()[i])), "facing " + facing + " it swims elsewhere: " + FurnitureTests.shown(helper, at).items());
            }
            helper.assertTrue(Milestones.has(one, Milestones.FISH_TANK), "nothing came of it");
            FurnitureTests.shown(helper, at).clearContent();
        }
        for (ItemStack other : List.of(new ItemStack(Items.COD), new ItemStack(Items.STICK))) {
            one.setItemInHand(InteractionHand.MAIN_HAND, other);
            helper.assertTrue(!FurnitureTests.useSpot(helper, one, at, spots.get(0)) && FurnitureTests.shown(helper, at).items().stream().allMatch(ItemStack::isEmpty), "it took " + other);
        }
        one.setItemInHand(InteractionHand.MAIN_HAND, fish(SpiritFish.KING_CATFISH, 5));
        one.setGameMode(GameType.ADVENTURE);
        helper.assertTrue(!FurnitureTests.useSpot(helper, one, at, spots.get(0)) && one.getMainHandItem().getCount() == 5, "one who may not build is told that it is full");
        one.setGameMode(GameType.SURVIVAL);
        for (int i = 0; i < 5; i++) {
            helper.assertTrue(FurnitureTests.useSpot(helper, one, at, spots.get(0)), "a click at " + i + " did nothing, and the fish would be eaten");
        }
        helper.assertTrue(one.getMainHandItem().getCount() == 1 && TestPlayers.actionBar(one).stream().anyMatch(line -> GateTests.says(line, "message.bleach.fish.tank_full", -1)), "a fifth went in, or nothing was said");
        one.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(FurnitureTests.useSpot(helper, one, at, spots.get(2)) && one.getMainHandItem().is(ModItems.SPIRIT_FISH.get(SpiritFish.KING_CATFISH)), "it gave " + one.getMainHandItem());
        helper.setBlock(SPOT, Blocks.AIR);
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.5));
        helper.assertTrue(dropped.stream().mapToInt(item -> item.getItem().getCount()).sum() == 3, "broken, it dropped " + dropped);
        dropped.forEach(Entity::discard);
        helper.succeed();
    }

    /** Tanks that touch have no glass between them, and have it again once one is gone; turned as part of a building, they still fit. */
    @GameTest(template = "field")
    public static void tanksSideBySideAreOne(GameTestHelper helper) {
        for (Direction side : Direction.values()) {
            BlockPos middle = SPOT.above(), beside = middle.relative(side);
            helper.setBlock(middle, ModBlocks.FISH_TANK.get());
            helper.assertTrue(joins(helper.getBlockState(middle)).isEmpty(), "alone it is open to a side");
            helper.setBlock(beside, ModBlocks.FISH_TANK.get());
            BlockState one = helper.getBlockState(middle);
            helper.assertTrue(joins(one).equals(List.of(side)) && joins(helper.getBlockState(beside)).equals(List.of(side.getOpposite())), "to " + side + " it is " + one);
            for (Rotation turn : Rotation.values()) {
                helper.assertTrue(joins(one.rotate(helper.getLevel(), helper.absolutePos(middle), turn)).equals(List.of(turn.rotate(side))), "turned by " + turn + " it is open elsewhere than " + turn.rotate(side));
            }
            for (Mirror mirror : Mirror.values()) {
                helper.assertTrue(joins(one.mirror(mirror)).equals(List.of(mirror.mirror(side))), "mirrored by " + mirror + " it is open elsewhere than " + mirror.mirror(side));
            }
            helper.setBlock(beside, Blocks.GLASS);
            helper.assertTrue(joins(helper.getBlockState(middle)).isEmpty(), "it is open to what is no tank");
            helper.setBlock(beside, Blocks.AIR);
            helper.setBlock(middle, Blocks.AIR);
        }
        helper.succeed();
    }

    private static List<Direction> joins(BlockState tank) {
        return List.of(Direction.values()).stream().filter(side -> tank.getValue(FishTankBlock.JOINS.get(side))).toList();
    }

    /** All but the kings can be grilled, over any fire; the kings are for the tank. */
    @GameTest(template = "field")
    public static void anyButAKingIsCooked(GameTestHelper helper) {
        for (SpiritFish kind : SpiritFish.values()) {
            SingleRecipeInput input = new SingleRecipeInput(fish(kind, 1));
            var recipes = helper.getLevel().getRecipeManager();
            List<ItemStack> made = List.of(recipes.getRecipeFor(RecipeType.SMELTING, input, helper.getLevel()).map(found -> found.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY),
                    recipes.getRecipeFor(RecipeType.SMOKING, input, helper.getLevel()).map(found -> found.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY),
                    recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, helper.getLevel()).map(found -> found.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY));
            helper.assertTrue(made.stream().allMatch(each -> kind.isKing() ? each.isEmpty() : each.is(ModItems.DISHES.get(Dish.GRILLED_FISH))), kind + " over a fire is " + made);
            helper.assertTrue(fish(kind, 1).is(BleachTags.SPIRIT_FISH), kind + " does not go into a tank");
        }
        helper.succeed();
    }
}
