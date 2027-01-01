package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.DisplayBlockEntity;
import io.github.masteryoga1.bleach.block.FridgeBlock;
import io.github.masteryoga1.bleach.block.FridgeBlockEntity;
import io.github.masteryoga1.bleach.block.HotPotBlock;
import io.github.masteryoga1.bleach.block.HotPotBlockEntity;
import io.github.masteryoga1.bleach.block.StoveBlock;
import io.github.masteryoga1.bleach.block.StoveBlock.Phase;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import io.github.masteryoga1.bleach.food.CookRecord;
import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.food.Meal;
import io.github.masteryoga1.bleach.item.Cooked;
import io.github.masteryoga1.bleach.item.DishItem;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The kitchen: what is cooked of what, the stirring of it, and what it does for who eats it. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class KitchenTests {
    private static final BlockPos STOVE = new BlockPos(4, 2, 4);

    private KitchenTests() {
    }

    private static Item item(Dish dish) {
        return ModItems.DISHES.get(dish).get();
    }

    private static ResourceLocation id(Dish dish) {
        return BleachMod.id("kitchen/" + dish.getSerializedName());
    }

    private static StoveBlockEntity stove(GameTestHelper helper, BlockPos at) {
        helper.setBlock(at, ModBlocks.STOVE.get());
        return helper.getBlockEntity(at);
    }

    /** A hand on the stove here. */
    private static void use(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        BlockPos pos = helper.absolutePos(at);
        helper.getBlockState(at).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static KitchenRecipe recipe(GameTestHelper helper, Dish dish) {
        return Kitchen.recipes(helper.getLevel()).stream().filter(holder -> holder.id().equals(id(dish))).map(RecipeHolder::value).findFirst().orElseThrow();
    }

    /** What goes into this dish, so many times. */
    private static void fill(ServerPlayer player, KitchenRecipe recipe, int times) {
        player.getInventory().clearContent();
        recipe.needs().forEach(need -> player.getInventory().add(need.getItems()[0].copyWithCount(need.count() * times)));
    }

    private static ItemStack eat(ServerPlayer player, Dish dish, boolean yummy) {
        ItemStack stack = new ItemStack(item(dish));
        if (yummy) {
            stack.set(ModComponents.YUMMY, true);
        }
        return stack.finishUsingItem(player.serverLevel(), player);
    }

    /** Each dish has one recipe, in the page's order, which takes just what it says, and its name is in every list that needs it. */
    @GameTest(template = "field")
    public static void everyDishIsCooked(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        List<RecipeHolder<KitchenRecipe>> recipes = Kitchen.recipes(helper.getLevel());
        helper.assertTrue(recipes.stream().map(holder -> holder.value().result().getItem()).toList().equals(Kitchen.menu()), "the page has " + recipes);
        for (RecipeHolder<KitchenRecipe> holder : recipes) {
            RegistryFriendlyByteBuf sent = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            KitchenRecipe.STREAM_CODEC.encode(sent, holder.value());
            KitchenRecipe read = KitchenRecipe.STREAM_CODEC.decode(sent);
            helper.assertTrue(read.needs().size() == holder.value().needs().size() && ItemStack.matches(read.result(), holder.value().result()), holder.id() + " is sent otherwise");
        }
        BlockPos at = helper.absolutePos(STOVE);
        for (int i = 0; i < recipes.size(); i++) {
            ResourceLocation dish = recipes.get(i).id();
            helper.setBlock(STOVE, Blocks.AIR);
            StoveBlockEntity stove = stove(helper, STOVE);
            fill(player, recipes.get(i).value(), 1);
            Kitchen.Card card = Kitchen.board(player, at).cards().get(i);
            helper.assertTrue(card.recipe().equals(dish) && card.times() == 1 && !card.cooked(), dish + " can be cooked as " + card);
            Kitchen.act(player, at, Optional.of(dish), 2);
            helper.assertTrue(stove.phase() == Phase.IDLE, dish + " was cooked twice of what is for one");
            Kitchen.act(player, at, Optional.of(dish), 1);
            helper.assertTrue(stove.phase() == Phase.COOKS && stove.dish().is(Kitchen.menu().get(i)) && player.getInventory().items.stream().allMatch(stack -> stack.isEmpty() || stack.is(Items.BUCKET)), dish + " left " + player.getInventory().items);
            helper.assertTrue(Kitchen.board(player, at).cards().isEmpty(), "a stove in use has a page");
            // What milk and water came in is the cook's again.
            player.getInventory().clearContent();
        }
        helper.succeed();
    }

    /** The stove obeys who stands by it, for what there is; a creative cook needs nothing. */
    @GameTest(template = "field")
    public static void theStoveObeysWhoStandsByIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        StoveBlockEntity stove = stove(helper, STOVE);
        BlockPos at = helper.absolutePos(STOVE);
        fill(player, recipe(helper, Dish.TAIYAKI), 9);
        helper.assertTrue(Kitchen.board(player, at).cards().get(Dish.TAIYAKI.ordinal()).times() == Kitchen.MOST, "it takes more or less than four times at once");
        for (int times : new int[] {0, -3, Kitchen.MOST + 1}) {
            Kitchen.act(player, at, Optional.of(id(Dish.TAIYAKI)), times);
        }
        Kitchen.act(player, at, Optional.of(BleachMod.id("kitchen/of_tomorrow")), 1);
        Kitchen.act(player, at, Optional.of(id(Dish.RAMEN)), 1);
        Kitchen.act(player, at, Optional.empty(), 1);
        player.setPos(player.position().add(0.0, 0.0, -30.0));
        Kitchen.act(player, at, Optional.of(id(Dish.TAIYAKI)), 1);
        helper.assertTrue(stove.phase() == Phase.IDLE && player.getInventory().countItem(Items.WHEAT) == 18, "it cooked what it should not");
        player.setPos(player.position().add(0.0, 0.0, 30.0));
        player.setGameMode(GameType.SPECTATOR);
        Kitchen.act(player, at, Optional.of(id(Dish.TAIYAKI)), 1);
        helper.assertTrue(stove.phase() == Phase.IDLE, "a spectator cooks");
        player.setGameMode(GameType.SURVIVAL);
        Kitchen.act(player, at, Optional.of(id(Dish.TAIYAKI)), 3);
        helper.assertTrue(stove.dish().getCount() == 6 && player.getInventory().countItem(Items.WHEAT) == 12, "three times taiyaki are " + stove.dish());
        helper.setBlock(STOVE, Blocks.AIR);
        ItemEntity dropped = helper.getEntities(EntityType.ITEM).stream().findFirst().orElse(null);
        helper.assertTrue(dropped != null && dropped.getItem().is(item(Dish.TAIYAKI)) && dropped.getItem().getCount() == 6, "a broken stove loses its dish");
        dropped.discard();
        player.getInventory().clearContent();
        player.setGameMode(GameType.CREATIVE);
        stove(helper, STOVE);
        helper.assertTrue(Kitchen.board(player, at).cards().stream().allMatch(card -> card.times() >= 1), "a creative cook lacks something");
        Kitchen.act(player, at, Optional.of(id(Dish.BENTO)), Kitchen.MOST);
        helper.assertTrue(helper.<StoveBlockEntity>getBlockEntity(STOVE).dish().getCount() == Kitchen.MOST, "a creative cook cooked nothing");
        helper.succeed();
    }

    /** Honey leaves its bottle. */
    @GameTest(template = "empty")
    public static void whatIsLeftComesBack(GameTestHelper helper) {
        List<ItemStack> left = new ArrayList<>();
        List<ItemStack> bag = List.of(new ItemStack(Items.WHEAT, 5), new ItemStack(Items.HONEY_BOTTLE, 3), new ItemStack(Items.SUGAR, 2), new ItemStack(Items.WHEAT, 1));
        KitchenRecipe taiyaki = recipe(helper, Dish.TAIYAKI);
        KitchenRecipe.Larder larder = new KitchenRecipe.Larder(bag);
        helper.assertTrue(taiyaki.times(larder, 9) == 2 && !taiyaki.take(larder, 3, left::add) && left.isEmpty() && bag.getFirst().getCount() == 5, "it takes what is not enough");
        helper.assertTrue(taiyaki.take(larder, 2, left::add) && left.size() == 1 && ItemStack.matches(left.getFirst(), new ItemStack(Items.GLASS_BOTTLE, 2)), "left is " + left);
        // A need that only one thing will do for comes before one that it would do for as well, wherever that lies.
        KitchenRecipe both = new KitchenRecipe(List.of(SizedIngredient.of(ItemTags.FISHES, 1), SizedIngredient.of(Items.COD, 1)), new ItemStack(Items.BOWL));
        helper.assertTrue(both.times(new KitchenRecipe.Larder(List.of(new ItemStack(Items.COD), new ItemStack(Items.SALMON))), 9) == 1, "one need took what only another can use");
        helper.assertTrue(bag.get(0).getCount() == 1 && bag.get(1).getCount() == 1 && bag.get(2).isEmpty() && bag.get(3).getCount() == 1, "the bag holds " + bag);
        helper.succeed();
    }

    /** What this player's action bar said last. */
    private static String said(ServerPlayer player) {
        List<Component> lines = TestPlayers.actionBar(player);
        return !lines.isEmpty() && lines.getLast().getContents() instanceof TranslatableContents line ? line.getKey().replace("message.bleach.kitchen.", "") : "";
    }

    /** Where friends cook at one stove nobody is left without a word, who stirs along is told when, and a dish is for its cook first. */
    @GameTest(template = "field", timeoutTicks = 260)
    public static void friendsCookAtOneStove(GameTestHelper helper) {
        ServerPlayer cook = FriendsTests.soul(helper, 4.5, 1.5), friend = FriendsTests.soul(helper, 5.5, 1.5);
        BlockPos at = helper.absolutePos(STOVE);
        StoveBlockEntity stove = stove(helper, STOVE);
        fill(friend, recipe(helper, Dish.TAIYAKI), 1);
        Kitchen.act(friend, at, Optional.of(id(Dish.RAMEN)), 1);
        helper.assertTrue(said(friend).equals("gone"), "who lacks something by now hears " + said(friend));
        stove.cook(cook, new ItemStack(item(Dish.DANGO), 2));
        Kitchen.act(friend, at, Optional.of(id(Dish.TAIYAKI)), 1);
        helper.assertTrue(said(friend).equals("busy") && friend.getInventory().countItem(Items.WHEAT) > 0, "who is too late hears " + said(friend));
        Kitchen.act(cook, at, Optional.empty(), 0);
        helper.assertTrue(said(cook).equals("cooks"), "the cook hears of itself: " + said(cook));
        use(helper, friend, STOVE);
        helper.runAfterDelay(StoveBlockEntity.FIRST_STIR + 5, () -> helper.assertTrue(said(friend).equals("now") && said(cook).equals("now"), "as it bubbles they hear " + said(friend) + " and " + said(cook)));
        helper.runAfterDelay(StoveBlockEntity.COOKS + 5, () -> {
            use(helper, friend, STOVE);
            helper.assertTrue(stove.phase() == Phase.READY && said(friend).equals("busy.done") && friend.getInventory().countItem(item(Dish.DANGO)) == 0, "a friend takes it at once, and hears " + said(friend));
            // Later on it is anybody's, and so it is at once if its cook has gone.
            CompoundTag saved = stove.saveWithoutMetadata(helper.getLevel().registryAccess());
            saved.putLong("done", helper.getLevel().getGameTime() - StoveBlockEntity.FOR_COOK);
            stove.loadWithComponents(saved, helper.getLevel().registryAccess());
            use(helper, friend, STOVE);
            helper.assertTrue(stove.phase() == Phase.IDLE && friend.getInventory().countItem(item(Dish.DANGO)) == 2 && said(cook).equals("taken"), "nobody else ever gets it, and the cook hears " + said(cook));
            saved.putLong("done", helper.getLevel().getGameTime());
            helper.setBlock(STOVE, ModBlocks.STOVE.get().defaultBlockState().setValue(StoveBlock.PHASE, Phase.READY));
            stove.loadWithComponents(saved, helper.getLevel().registryAccess());
            cook.setPos(cook.position().add(0.0, 0.0, -30.0));
            use(helper, friend, STOVE);
            helper.assertTrue(stove.phase() == Phase.IDLE && friend.getInventory().countItem(item(Dish.DANGO)) == 4, "it waits for a cook who has gone");
            helper.succeed();
        });
    }

    /** Stirred each time it bubbles up, a dish is extra yummy, whoever else has a hand on the pot; not stirred, or with the hand held down all the time, it is done all the same, but plain. */
    @GameTest(template = "field", timeoutTicks = 260)
    public static void stirringMakesItYummy(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5), other = FriendsTests.soul(helper, 5.5, 1.5);
        BlockPos plain = STOVE.east(3), held = STOVE.west(3);
        for (BlockPos at : List.of(STOVE, plain, held)) {
            stove(helper, at).cook(player, new ItemStack(item(Dish.DANGO), 2));
        }
        helper.onEachTick(() -> {
            StoveBlockEntity good = helper.getBlockEntity(STOVE), lazy = helper.getBlockEntity(held);
            // The other one's hand is held down, and never counts nor hinders.
            if (good.phase().isHot()) {
                use(helper, other, STOVE);
            }
            if (good.phase() == Phase.BUBBLES) {
                use(helper, player, STOVE);
            }
            if (lazy.phase().isHot() && helper.getTick() % 4 == 0) {
                use(helper, player, held);
            }
        });
        helper.succeedWhen(() -> {
            for (BlockPos at : List.of(STOVE, plain, held)) {
                helper.assertTrue(helper.getBlockState(at).getValue(StoveBlock.PHASE) == Phase.READY, "it still cooks");
            }
            ItemStack made = helper.<StoveBlockEntity>getBlockEntity(STOVE).dish();
            helper.assertTrue(Cooked.isYummy(made) && made.getCount() == 2, "stirred well it is " + made);
            helper.assertFalse(Cooked.isYummy(helper.<StoveBlockEntity>getBlockEntity(plain).dish()), "it is yummy without a stir");
            helper.assertFalse(Cooked.isYummy(helper.<StoveBlockEntity>getBlockEntity(held).dish()), "it is yummy for a hand held down");
            CookRecord record = player.getData(SoulAttachments.COOKED);
            helper.assertTrue(record.has(item(Dish.DANGO)) && record.hasYummy(item(Dish.DANGO)) && Milestones.has(player, Milestones.COOK) && Milestones.has(player, Milestones.COOK_YUMMY)
                    && !Milestones.has(player, Milestones.COOK_ALL), "it was noted down as " + record);
            use(helper, player, STOVE);
            helper.assertTrue(Cooked.isYummy(player.getMainHandItem()) && helper.getBlockState(STOVE).getValue(StoveBlock.PHASE) == Phase.IDLE, "it was not handed over");
            use(helper, player, plain);
            helper.assertTrue(player.getInventory().countItem(item(Dish.DANGO)) == 4 && player.getMainHandItem().getCount() == 2, "the plain ones are in the bag as " + player.getInventory().items);
        });
    }

    /** What is in the pot is saved with how far it is. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void thePotIsSaved(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        stove(helper, STOVE).cook(player, new ItemStack(item(Dish.CURRY)));
        helper.runAfterDelay(45, () -> {
            StoveBlockEntity stove = helper.getBlockEntity(STOVE);
            helper.assertTrue(stove.phase() == Phase.BUBBLES, "it does not bubble up in time");
            use(helper, player, STOVE);
            BlockEntity read = BlockEntity.loadStatic(stove.getBlockPos(), stove.getBlockState(), stove.saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
            helper.assertTrue(read instanceof StoveBlockEntity other && ItemStack.matches(other.dish(), stove.dish())
                    && other.saveWithoutMetadata(helper.getLevel().registryAccess()).equals(stove.saveWithoutMetadata(helper.getLevel().registryAccess())), "it comes back otherwise");
            helper.assertTrue(stove.getUpdateTag(helper.getLevel().registryAccess()).size() == 1, "clients are told more than what is in it");
            helper.succeed();
        });
    }

    /** Each dish does its one good, and the next takes its place; what comes in a bowl leaves it. */
    @GameTest(template = "field")
    public static void everyDishDoesItsGood(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        float health = player.getMaxHealth();
        double speed = player.getSpeed();
        for (Dish dish : Dish.values()) {
            player.removeAllEffects();
            ItemStack left = eat(player, dish, false);
            boolean bowl = List.of(Dish.SHAVED_ICE, Dish.RAMEN, Dish.CURRY, Dish.ODEN, Dish.EDAMAME_BOWL, Dish.GREEN_TEA, Dish.MYSTERY_STEW, Dish.BONE_BROTH).contains(dish);
            helper.assertTrue(bowl ? left.is(Items.BOWL) : left.isEmpty(), dish + " leaves " + left);
            Meal meal = Meal.of(player);
            helper.assertTrue(dish.meals().isEmpty() ? meal == null : dish.meals().contains(meal) && player.getActiveEffects().size() == 1 && player.getEffect(meal.effect()).getDuration() == Meal.ticks(false),
                    dish + " does " + player.getActiveEffects());
        }
        helper.assertTrue(Arrays.stream(Dish.values()).filter(dish -> dish.meals().isEmpty()).toList().equals(List.of(Dish.ONIGIRI)), "more than rice balls do nothing");
        player.setHealth(10.0F);
        eat(player, Dish.BENTO, true);
        helper.assertTrue(player.getMaxHealth() == health + 4.0F && player.getHealth() == 14.0F && player.getEffect(Meal.HEARTY.effect()).getDuration() == Meal.ticks(false) * 3 / 2, "a bento gives " + player.getHealth());
        eat(player, Dish.BENTO, false);
        helper.assertTrue(player.getHealth() == 14.0F, "a second bento heals");
        eat(player, Dish.DANGO, false);
        helper.assertTrue(player.getMaxHealth() == health && Meal.of(player) == Meal.FOCUS && Kitchen.refill(player) == Meal.REFILL, "two meals do their good at once");
        eat(player, Dish.TAIYAKI, false);
        helper.assertTrue(Kitchen.refill(player) == 1.0 && player.getActiveEffects().size() == 1 && player.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "taiyaki does not quicken");
        player.setRemainingFireTicks(200);
        eat(player, Dish.SHAVED_ICE, false);
        helper.assertTrue(player.getRemainingFireTicks() <= 0, "shaved ice puts no fire out");
        player.igniteForTicks(100);
        helper.assertTrue(player.getRemainingFireTicks() == 50, "it burns on for " + player.getRemainingFireTicks());
        helper.succeed();
    }

    /** A bowl of broth stills a Hollow's hunger by a little. */
    @GameTest(template = "field")
    public static void brothFeedsAHollow(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 300.0F);
        player.setData(SoulAttachments.SOUL, data);
        data.setHollow(data.hollow().withSatiety(40.0F));
        eat(player, Dish.BONE_BROTH, false);
        helper.assertTrue(HollowBody.satiety(SoulLogic.get(player)) == 40.0F + Dish.BROTH_SATIETY && Meal.of(player) == Meal.WARM, "it is as full as " + HollowBody.satiety(SoulLogic.get(player)));
        helper.succeed();
    }

    /** Warmth gives hearts back, but not in a fight. */
    @GameTest(template = "field", timeoutTicks = 260)
    public static void warmthHealsAtRest(GameTestHelper helper) {
        ServerPlayer rests = FriendsTests.soul(helper, 2.5, 1.5), fights = FriendsTests.soul(helper, 6.5, 1.5);
        for (ServerPlayer each : List.of(rests, fights)) {
            each.getFoodData().setFoodLevel(10);
            each.setHealth(8.0F);
            Meal.WARM.give(each, 2000);
        }
        helper.onEachTick(() -> fights.setLastHurtByMob(rests));
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(rests.getHealth() >= 10.0F && rests.getHealth() <= 11.0F, "at rest it has " + rests.getHealth());
            helper.assertTrue(fights.getHealth() == 8.0F, "in a fight it has " + fights.getHealth());
            helper.succeed();
        });
    }

    private static int hearts(ServerPlayer player) {
        return player.hasEffect(Meal.COMPANY.effect()) ? player.getEffect(Meal.COMPANY.effect()).getAmplifier() + 1 : 0;
    }

    /** A pot stands on a low table as on the ground; who eats of it with others has a heart more for each, up to three; who is full leaves the rest; and it feeds the little spirit along. */
    @GameTest(template = "field")
    public static void friendsShareAPot(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 2.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5), three = FriendsTests.soul(helper, 4.5, 6.5), four = FriendsTests.soul(helper, 4.5, 2.5), hollow = FriendsTests.soul(helper, 5.5, 2.5);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 300.0F);
        hollow.setData(SoulAttachments.SOUL, data);
        data.setHollow(data.hollow().withSatiety(40.0F));
        helper.setBlock(STOVE, ModBlocks.LOW_TABLE.get());
        BlockPos pot = STOVE.above();
        ItemStack held = ModItems.HOT_POT.toStack();
        held.set(ModComponents.YUMMY, true);
        BlockPos table = helper.absolutePos(STOVE);
        helper.<DisplayBlockEntity>getBlockEntity(STOVE).items().set(0, new ItemStack(Items.CLOCK));
        one.setItemInHand(InteractionHand.MAIN_HAND, held);
        one.gameMode.useItemOn(one, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
        helper.assertTrue(held.isEmpty() && helper.getBlockState(pot).is(ModBlocks.HOT_POT.get()) && helper.getBlockState(pot).getValue(HotPotBlock.ON_TABLE) && helper.<HotPotBlockEntity>getBlockEntity(pot).isYummy(), "the pot is set down as " + helper.getBlockState(pot));
        helper.assertTrue(helper.<DisplayBlockEntity>getBlockEntity(STOVE).items().getFirst().isEmpty() && helper.getEntities(EntityType.ITEM).stream().anyMatch(each -> each.getItem().is(Items.CLOCK)), "what lay on the table is under the pot");
        Pets.befriend(one, PetKind.CAT, null);
        Pets.look(one);
        Pets.starve(one);
        float health = one.getMaxHealth();
        one.getFoodData().setFoodLevel(4);
        use(helper, one, STOVE);
        helper.assertTrue(hearts(one) == 1 && one.getMaxHealth() == health + 2.0F && one.getFoodData().getFoodLevel() == 12 && one.getEffect(Meal.COMPANY.effect()).getDuration() == Meal.ticks(true), "alone one has " + hearts(one));
        helper.assertFalse(Pets.record(one).pet(PetKind.CAT).isHungry(helper.getLevel().getGameTime()), "the cat got no bite");
        helper.assertFalse(Milestones.has(one, Milestones.COOK_SHARED), "one alone shares");
        use(helper, two, pot);
        helper.assertTrue(hearts(one) == 2 && hearts(two) == 2 && one.getMaxHealth() == health + 4.0F && Milestones.has(one, Milestones.COOK_SHARED) && Milestones.has(two, Milestones.COOK_SHARED), "two have " + hearts(one) + " and " + hearts(two));
        two.getFoodData().setFoodLevel(20);
        use(helper, two, pot);
        helper.assertTrue(helper.getBlockState(pot).getValue(HotPotBlock.BOWLS) == HotPotBlock.FULL - 2, "one who is full took of it again");
        use(helper, three, pot);
        use(helper, hollow, pot);
        // One who has eaten something else since keeps that.
        eat(three, Dish.DANGO, false);
        helper.assertTrue(hearts(one) == Meal.MOST_COMPANY && hearts(hollow) == Meal.MOST_COMPANY && HollowBody.satiety(SoulLogic.get(hollow)) == 40.0F + Dish.BROTH_SATIETY, "four have " + hearts(one));
        BlockEntity read = BlockEntity.loadStatic(helper.absolutePos(pot), helper.getBlockState(pot), helper.getBlockEntity(pot).saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(read instanceof HotPotBlockEntity other && other.isYummy() && other.hasFed(one) && other.hasFed(hollow) && !other.hasFed(four), "it forgets who ate of it");
        four.setGameMode(GameType.SPECTATOR);
        use(helper, four, pot);
        four.setGameMode(GameType.SURVIVAL);
        use(helper, four, pot);
        helper.assertTrue(helper.getBlockState(pot).getValue(HotPotBlock.BOWLS) == 1, "left are " + helper.getBlockState(pot));
        helper.assertTrue(Meal.of(three) == Meal.FOCUS, "the pot took away a dango's good");
        one.getFoodData().setFoodLevel(4);
        use(helper, one, STOVE);
        helper.assertTrue(helper.getBlockState(pot).isAir() && helper.getBlockState(STOVE).is(ModBlocks.LOW_TABLE.get()), "the empty pot stays");
        helper.succeed();
    }

    /** A pot nobody ate of comes back as it was, star and all, also when what it stands on is taken away; one that was begun does not. */
    @GameTest(template = "field")
    public static void onlyAWholePotIsCarriedOff(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 1.5, 1.5);
        BlockPos pot = STOVE.above();
        for (boolean whole : new boolean[] {true, false}) {
            helper.setBlock(STOVE, ModBlocks.LOW_TABLE.get());
            ItemStack held = ModItems.HOT_POT.toStack();
            held.set(ModComponents.YUMMY, true);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            BlockPos table = helper.absolutePos(STOVE);
            player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
            if (!whole) {
                use(helper, player, pot);
            }
            helper.setBlock(STOVE, Blocks.AIR);
            List<ItemStack> dropped = helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.HOT_POT.get())).toList();
            helper.assertTrue(helper.getBlockState(pot).isAir() && dropped.size() == (whole ? 1 : 0) && dropped.stream().allMatch(Cooked::isYummy), (whole ? "a whole" : "a begun") + " pot leaves " + dropped);
            helper.getEntities(EntityType.ITEM).forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    private static FridgeBlockEntity fridge(GameTestHelper helper, BlockPos at) {
        BlockState lower = ModBlocks.FRIDGE.get().defaultBlockState();
        helper.setBlock(at, lower);
        helper.setBlock(at.above(), lower.setValue(FridgeBlock.HALF, DoubleBlockHalf.UPPER));
        return helper.getBlockEntity(at);
    }

    /** A stove cooks of the cook's bag and of every fridge near it, not of one far off. */
    @GameTest(template = "field")
    public static void theFridgeCounts(GameTestHelper helper) {
        ServerPlayer cook = FriendsTests.soul(helper, 4.5, 6.5);
        stove(helper, STOVE);
        BlockPos at = helper.absolutePos(STOVE);
        helper.assertFalse(Kitchen.board(cook, at).fridge(), "a fridge is there before one is");
        cook.getInventory().clearContent();
        List<ItemStack> things = new ArrayList<>(List.of(new ItemStack(Items.WHEAT, 2), new ItemStack(Items.SUGAR), new ItemStack(Items.HONEY_BOTTLE)));
        FridgeBlockEntity near = fridge(helper, STOVE.east(2)), other = fridge(helper, STOVE.west(3));
        near.setItem(5, things.removeFirst());
        helper.assertTrue(Kitchen.board(cook, at).fridge() && times(cook, at, Dish.TAIYAKI) == 0, "half of it is enough");
        for (int i = 0; i < things.size(); i++) {
            other.setItem(i, things.get(i));
        }
        helper.assertTrue(times(cook, at, Dish.TAIYAKI) == 1, "two fridges hold enough for " + times(cook, at, Dish.TAIYAKI));
        Kitchen.act(cook, at, Optional.of(id(Dish.TAIYAKI)), 1);
        helper.assertTrue(helper.<StoveBlockEntity>getBlockEntity(STOVE).dish().is(item(Dish.TAIYAKI)), "nothing is cooked of it");
        helper.assertTrue(near.isEmpty() && other.isEmpty() && cook.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "left are " + near.stacks() + ", " + other.stacks() + " and " + cook.getInventory().items);
        List<FridgeBlockEntity> all = FridgeBlockEntity.near(helper.getLevel(), at.east(2 + FridgeBlockEntity.NEAR)), up = FridgeBlockEntity.near(helper.getLevel(), at.above(FridgeBlockEntity.NEAR_UP + 1));
        helper.assertTrue(all.contains(near) && !all.contains(other) && !up.contains(near), "it reaches too far");
        helper.succeed();
    }

    private static int times(ServerPlayer cook, BlockPos stove, Dish dish) {
        return Kitchen.board(cook, stove).cards().stream().filter(card -> card.recipe().equals(id(dish))).findFirst().orElseThrow().times();
    }

    /** Either half opens both doors, all of it is saved, and it lies there once the fridge is broken. */
    @GameTest(template = "field")
    public static void aFridgeKeepsThings(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 6.5);
        FridgeBlockEntity fridge = fridge(helper, STOVE);
        use(helper, player, STOVE.above());
        helper.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getContainer() == fridge, "it does not open");
        helper.assertTrue(helper.getBlockState(STOVE).getValue(FridgeBlock.OPEN) && helper.getBlockState(STOVE.above()).getValue(FridgeBlock.OPEN), "its doors stay shut");
        player.closeContainer();
        helper.assertFalse(helper.getBlockState(STOVE).getValue(FridgeBlock.OPEN) || helper.getBlockState(STOVE.above()).getValue(FridgeBlock.OPEN), "its doors stay open");
        fridge.setItem(3, new ItemStack(Items.COD, 7));
        BlockEntity read = BlockEntity.loadStatic(helper.absolutePos(STOVE), helper.getBlockState(STOVE), fridge.saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(read instanceof FridgeBlockEntity other && other.getItem(3).is(Items.COD) && other.getItem(3).getCount() == 7, "it forgets what is in it");
        helper.getLevel().destroyBlock(helper.absolutePos(STOVE.above()), true);
        List<ItemStack> lie = helper.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).toList();
        helper.assertTrue(helper.getBlockState(STOVE).isAir() && lie.stream().filter(stack -> stack.is(ModItems.FRIDGE)).count() == 1 && lie.stream().filter(stack -> stack.is(Items.COD)).mapToInt(ItemStack::getCount).sum() == 7, "broken it leaves " + lie);
        helper.succeed();
    }

    /** What a family has in its fridge: food, there for the stove as much as for who opens it. */
    @GameTest(template = "field")
    public static void aFamilysFridgeIsStocked(GameTestHelper helper) {
        for (int i = 1; i <= 20; i++) {
            FridgeBlockEntity fridge = fridge(helper, STOVE);
            fridge.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, BleachMod.id("chests/karakura_fridge")), i);
            List<ItemStack> in = FridgeBlockEntity.near(helper.getLevel(), helper.absolutePos(STOVE)).getFirst().stacks().stream().filter(stack -> !stack.isEmpty()).toList();
            helper.assertTrue(in.size() >= 3 && fridge.getLootTable() == null, "in it are " + in);
            fridge.clearContent();
            helper.setBlock(STOVE, Blocks.AIR);
            helper.setBlock(STOVE.above(), Blocks.AIR);
        }
        helper.succeed();
    }

    /** It makes ice of a bucket of water, and none where there is no room or no water. */
    @GameTest(template = "field", timeoutTicks = FridgeBlockEntity.FREEZES * 2 + 40)
    public static void itMakesIce(GameTestHelper helper) {
        FridgeBlockEntity wet = fridge(helper, STOVE), dry = fridge(helper, STOVE.east(2)), full = fridge(helper, STOVE.west(2));
        wet.setItem(0, new ItemStack(Items.WATER_BUCKET));
        for (int i = 0; i < full.getContainerSize(); i++) {
            full.setItem(i, new ItemStack(Items.WATER_BUCKET));
        }
        helper.succeedWhen(() -> helper.assertTrue(wet.getItem(0).is(Items.WATER_BUCKET) && wet.getItem(1).is(Items.ICE) && wet.getItem(1).getCount() == 2 && wet.getItem(2).isEmpty() && dry.isEmpty() && full.countItem(Items.ICE) == 0,
                "in it are " + wet.stacks()));
    }

    /** One thing stands on a counter, and comes back to an empty hand. */
    @GameTest(template = "field")
    public static void aCounterShowsOneThing(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 6.5);
        helper.setBlock(STOVE, ModBlocks.COUNTER.get());
        ItemStack held = new ItemStack(item(Dish.MOCHI), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = helper.absolutePos(STOVE);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        DisplayBlockEntity counter = helper.getBlockEntity(STOVE);
        helper.assertTrue(held.getCount() == 1 && counter.items().size() == 1 && counter.items().getFirst().is(item(Dish.MOCHI)), "on it stands " + counter.items());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(helper, player, STOVE);
        helper.assertTrue(counter.items().getFirst().isEmpty() && player.getInventory().countItem(item(Dish.MOCHI)) == 1, "it does not come back");
        helper.succeed();
    }

    /** All dishes cooked make a master; names of another version are kept, and nonsense is none. */
    @GameTest(template = "field")
    public static void theCookIsRemembered(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 1.5);
        CookRecord read = CookRecord.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"cooked\": [\"pizza\", \"curry\"], \"yummy\": 7}")).getOrThrow();
        helper.assertTrue(read.equals(new CookRecord(Set.of("pizza", "curry"), Set.of())), "it was read as " + read);
        player.setData(SoulAttachments.COOKED, read);
        Kitchen.done(player, Items.BREAD, true);
        for (Item made : Kitchen.menu()) {
            helper.assertFalse(Milestones.has(player, Milestones.COOK_ALL), "a master before " + made);
            Kitchen.done(player, made, made == item(Dish.MOCHI));
        }
        CookRecord record = player.getData(SoulAttachments.COOKED);
        helper.assertTrue(Milestones.has(player, Milestones.COOK_ALL) && record.cooked().size() == Kitchen.menu().size() + 1 && record.yummy().equals(Set.of("mochi")), "it is remembered as " + record);
        helper.assertTrue(CookRecord.CODEC.encodeStart(JsonOps.INSTANCE, record).flatMap(json -> CookRecord.CODEC.parse(JsonOps.INSTANCE, json)).getOrThrow().equals(record), "it is saved otherwise");
        helper.assertTrue(BuiltInRegistries.ITEM.stream().filter(DishItem.class::isInstance).count() == Dish.values().length && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "a dish has no item");
        helper.succeed();
    }
}
