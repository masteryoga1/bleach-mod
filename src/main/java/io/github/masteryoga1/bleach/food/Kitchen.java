package io.github.masteryoga1.bleach.food;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.StoveBlock;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import io.github.masteryoga1.bleach.item.DishItem;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe.Larder;
import io.github.masteryoga1.bleach.registry.ModRecipes;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * Cooking: a stove's page says which dishes there are and what each needs, and one click puts the things in the pot, out of the
 * cook's bag. The server's side of that page, what comes of a dish that is done, and of one that is eaten.
 */
public final class Kitchen {
    /** So many times one recipe goes into the pot at once. */
    public static final int MOST = 4;
    /** How much further than a hand reaches a player may step away with the page open. */
    private static final double LEEWAY = 4.0;

    /**
     * One dish of the page.
     *
     * @param have   how many there are of each thing it needs, in the recipe's order
     * @param times  how many times it can be cooked of that
     * @param cooked whether this player ever cooked it
     * @param yummy  and whether it ever was extra yummy
     */
    public record Card(ResourceLocation recipe, List<Integer> have, int times, boolean cooked, boolean yummy) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Card> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, Card::recipe,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Card::have, ByteBufCodecs.VAR_INT, Card::times, ByteBufCodecs.BOOL, Card::cooked,
                ByteBufCodecs.BOOL, Card::yummy, Card::new);
    }

    /** The page of the stove here. It is none, and closes, once the stove is gone, or in use. */
    public record Board(BlockPos stove, List<Card> cards) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Board::stove,
                Card.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::cards, Board::new);
    }

    private Kitchen() {
    }

    /** All that can be cooked: the mod's own dishes in their order, then a pack's. */
    public static List<RecipeHolder<KitchenRecipe>> recipes(Level level) {
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.KITCHEN.get()).stream()
                .sorted(Comparator.<RecipeHolder<KitchenRecipe>>comparingInt(holder -> holder.value().result().getItem() instanceof DishItem dish ? dish.dish().ordinal() : Integer.MAX_VALUE)
                        .thenComparing(RecipeHolder::id)).toList();
    }

    /** What this player can cook with: all in its bag but what it wears or holds in its other hand. */
    private static Larder larder(ServerPlayer player) {
        return new Larder(player.getInventory().items);
    }

    /** How many times this can be cooked: in creative mode as often as fits, for nothing. */
    private static int times(ServerPlayer player, KitchenRecipe recipe) {
        int most = Mth.clamp(recipe.result().getMaxStackSize() / recipe.result().getCount(), 1, MOST);
        return player.hasInfiniteMaterials() ? most : recipe.times(larder(player), most);
    }

    /** The idle stove here that this player stands by, or null. */
    @Nullable
    private static StoveBlockEntity idle(ServerPlayer player, BlockPos pos) {
        return !player.isSpectator() && player.canInteractWithBlock(pos, LEEWAY) && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof StoveBlockEntity stove
                && stove.phase() == StoveBlock.Phase.IDLE ? stove : null;
    }

    public static Board board(ServerPlayer player, BlockPos pos) {
        if (idle(player, pos) == null) {
            return new Board(pos, List.of());
        }
        CookRecord record = player.getData(SoulAttachments.COOKED);
        Larder larder = larder(player);
        return new Board(pos, recipes(player.level()).stream().map(holder -> {
            KitchenRecipe recipe = holder.value();
            Dish dish = recipe.result().getItem() instanceof DishItem item ? item.dish() : null;
            return new Card(holder.id(), recipe.needs().stream().map(larder::count).toList(), times(player, recipe), dish != null && record.has(dish), dish != null && record.hasYummy(dish));
        }).toList());
    }

    public static void open(ServerPlayer player, BlockPos stove) {
        BleachNetwork.sendKitchen(player, board(player, stove), true);
    }

    /** Cooks this dish so many times, if that is asked for and can be done; else the page is told how things are. */
    public static void act(ServerPlayer player, BlockPos pos, Optional<ResourceLocation> wanted, int times) {
        StoveBlockEntity stove = idle(player, pos);
        KitchenRecipe recipe = stove == null || wanted.isEmpty() ? null : recipes(player.level()).stream().filter(holder -> holder.id().equals(wanted.get())).map(RecipeHolder::value).findFirst().orElse(null);
        if (recipe != null && times > 0 && times <= times(player, recipe)
                && (player.hasInfiniteMaterials() || recipe.take(larder(player), times, left -> player.getInventory().placeItemBackInInventory(left)))) {
            player.getInventory().setChanged();
            stove.cook(player, recipe.result().copyWithCount(recipe.result().getCount() * times));
        }
        BleachNetwork.sendKitchen(player, board(player, pos), false);
    }

    /** This player's dish is done. */
    public static void done(ServerPlayer cook, Dish dish, boolean yummy) {
        CookRecord record = cook.getData(SoulAttachments.COOKED).with(dish, yummy);
        cook.setData(SoulAttachments.COOKED, record);
        Milestones.grant(cook, Milestones.COOK);
        if (yummy) {
            Milestones.grant(cook, Milestones.COOK_YUMMY);
        }
        if (List.of(Dish.values()).stream().allMatch(record::has)) {
            Milestones.grant(cook, Milestones.COOK_ALL);
        }
    }

    /** Somebody ate this: it does its good, and broth stills a Hollow's hunger. On the server. */
    public static void eaten(LivingEntity eater, Dish dish, boolean yummy) {
        if (dish == Dish.BONE_BROTH && eater instanceof Player player && HollowPlayerLogic.isHollowPlayer(player)) {
            HollowBody.addSatiety(SoulLogic.get(player), Dish.BROTH_SATIETY);
        }
        if (!dish.meals().isEmpty()) {
            dish.served(eater.getRandom()).give(eater, Meal.ticks(yummy));
        }
    }

    /** How much faster this soul's reiryoku comes back for what it ate. */
    public static double refill(LivingEntity soul) {
        return soul.hasEffect(Meal.FOCUS.effect()) ? Meal.REFILL : 1.0;
    }
}
