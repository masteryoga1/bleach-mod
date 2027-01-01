package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.FireworkTubeBlock;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import io.github.masteryoga1.bleach.item.SparklerItem;
import io.github.masteryoga1.bleach.network.FireworkPayload;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

/** The festival's fireworks as things to have: how they are made, the tube they go up from, and sparklers. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FireworkTests {
    private static final BlockPos TUBE = new BlockPos(2, 2, 2);

    private FireworkTests() {
    }

    private static ItemStack put(GameTestHelper helper, ServerPlayer player, ItemStack held) {
        BlockPos pos = helper.absolutePos(TUBE);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        return held;
    }

    private static int rocket(GameTestHelper helper) {
        return helper.getBlockState(TUBE).getValue(FireworkTubeBlock.ROCKET);
    }

    private static List<ItemStack> lying(GameTestHelper helper) {
        return helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).toList();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void fireworkGoesUpFromItsTube(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        helper.setBlock(TUBE, ModBlocks.FIREWORK_TUBE.get());
        helper.setBlock(TUBE.above(2), Blocks.STONE);
        ItemStack held = put(helper, player, FireworkShellItem.of(Firework.HEART, 3));
        helper.assertTrue(held.getCount() == 3 && rocket(helper) == 0 && !Milestones.has(player, Milestones.FIREWORK), "one is lit under a roof");
        helper.setBlock(TUBE.above(2), Blocks.AIR);
        put(helper, player, held);
        helper.assertTrue(held.getCount() == 2 && rocket(helper) == Firework.HEART.ordinal() + 1 && Milestones.has(player, Milestones.FIREWORK), "none is lit under the sky: " + rocket(helper));
        put(helper, player, held);
        helper.assertTrue(held.getCount() == 2 && rocket(helper) == Firework.HEART.ordinal() + 1, "a second one went in on top of the first");
        helper.runAfterDelay(FireworkTubeBlock.FUSE + 3, () -> {
            helper.assertTrue(rocket(helper) == 0 && lying(helper).isEmpty(), "it has not gone up");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void fireworkIsNotLostWithItsTube(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        helper.setBlock(TUBE, ModBlocks.FIREWORK_TUBE.get());
        put(helper, player, FireworkShellItem.of(Firework.CAT, 1));
        helper.assertTrue(rocket(helper) == Firework.CAT.ordinal() + 1, "it is not in: " + rocket(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(TUBE), true);
        List<ItemStack> lying = lying(helper);
        helper.assertTrue(lying.size() == 2 && lying.stream().anyMatch(stack -> stack.is(ModItems.FIREWORK_TUBE)) && lying.stream().anyMatch(stack -> stack.is(ModItems.FIREWORK_SHELL)
                && FireworkShellItem.kind(stack) == Firework.CAT), "of a broken tube is left " + lying);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.setBlock(TUBE, ModBlocks.FIREWORK_TUBE.get());
        put(helper, player, FireworkShellItem.of(Firework.CAT, 1));
        helper.setBlock(TUBE.above(3), Blocks.STONE);
        helper.runAfterDelay(FireworkTubeBlock.FUSE + 3, () -> {
            helper.assertTrue(rocket(helper) == 0 && lying(helper).size() == 1 && FireworkShellItem.kind(lying(helper).getFirst()) == Firework.CAT, "a roof in its way swallowed it: " + lying(helper));
            helper.succeed();
        });
    }

    /** Each kind has a recipe of its own, which no other recipe is in the way of. */
    @GameTest(template = "empty")
    public static void everyFireworkCanBeMade(GameTestHelper helper) {
        for (Firework kind : Firework.values()) {
            RecipeHolder<?> made = helper.getLevel().getRecipeManager().byKey(BleachMod.id("firework_shell_" + kind.getSerializedName())).orElse(null);
            helper.assertTrue(made != null && made.value() instanceof CraftingRecipe, "no recipe for " + kind);
            List<ItemStack> of = made.value().getIngredients().stream().map(each -> each.getItems()[0].copy()).toList();
            CraftingInput grid = CraftingInput.of(of.size(), 1, of);
            List<RecipeHolder<CraftingRecipe>> all = helper.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, grid, helper.getLevel());
            ItemStack result = all.getFirst().value().assemble(grid, helper.getLevel().registryAccess());
            helper.assertTrue(all.size() == 1 && result.is(ModItems.FIREWORK_SHELL) && result.getCount() == 3 && FireworkShellItem.kind(result) == kind, kind + " is made as " + result + ", by " + all);
            helper.assertTrue(kind.picture().stream().map(String::length).distinct().count() <= 1 && kind.picture().stream().allMatch(row -> row.matches("[.#o]+")), "the picture of " + kind + " is crooked");
            FireworkPayload told = new FireworkPayload(new Vector3f(1.0F, 2.0F, 3.0F), new Vector3f(4.0F, 50.0F, 6.0F), kind, 30, 1.5F, -7);
            var wire = Unpooled.buffer();
            FireworkPayload.STREAM_CODEC.encode(wire, told);
            helper.assertTrue(FireworkPayload.STREAM_CODEC.decode(wire).equals(told), kind + " is not sent as it is");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sparklerBurnsAwayOnceLit(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        ItemStack held = new ItemStack(ModItems.SPARKLER.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.onStopUsing(player, SparklerItem.BURNS - 3);
        helper.assertTrue(held.getCount() == 3, "a tap burns one");
        held.onStopUsing(player, SparklerItem.BURNS - 40);
        helper.assertTrue(held.getCount() == 2, "one that burnt is whole again");
        player.gameMode.useItem(player, helper.getLevel(), held, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.isUsingItem() && player.getUseItem() == held && held.getUseDuration(player) == SparklerItem.BURNS, "it is not held up");
        player.stopUsingItem();
        helper.assertTrue(held.getCount() == 2, "one that was not lit yet is gone");
        helper.succeed();
    }
}
