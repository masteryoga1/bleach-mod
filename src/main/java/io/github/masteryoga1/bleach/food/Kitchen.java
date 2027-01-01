package io.github.masteryoga1.bleach.food;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.FridgeBlockEntity;
import io.github.masteryoga1.bleach.block.HotPotBlock;
import io.github.masteryoga1.bleach.block.HotPotBlockEntity;
import io.github.masteryoga1.bleach.block.StoveBlock;
import io.github.masteryoga1.bleach.block.StoveBlockEntity;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe;
import io.github.masteryoga1.bleach.recipe.KitchenRecipe.Larder;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModRecipes;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cooking: a stove's page says which dishes there are and what each needs, and one click puts the things in the pot, out of the
 * cook's bag and the fridges near. The server's side of that page, what comes of a dish that is done, and of one that is eaten.
 */
public final class Kitchen {
    /** So many times one recipe goes into the pot at once. */
    public static final int MOST = 4;
    /** How much further than a hand reaches a player may step away with the page open. */
    private static final double LEEWAY = 4.0;
    /** How a bowlful of the hot pot fills. */
    private static final int POT_FILLS = 8;
    private static final float POT_SATURATION = 0.8F;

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

    /** The page of the stove here, and whether there is a fridge by it. It is none, and closes, once the stove is gone, or in use. */
    public record Board(BlockPos stove, List<Card> cards, boolean fridge) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Board> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Board::stove,
                Card.STREAM_CODEC.apply(ByteBufCodecs.list()), Board::cards, ByteBufCodecs.BOOL, Board::fridge, Board::new);
    }

    private Kitchen() {
    }

    /** All the mod has to cook, in the order of the page: the dishes, the pot for friends and the cookie for little spirits. */
    public static List<Item> menu() {
        return Stream.<Item>concat(Arrays.stream(Dish.values()).map(dish -> ModItems.DISHES.get(dish).get()), Stream.of(ModItems.HOT_POT.get(), ModItems.STAR_COOKIE.get())).toList();
    }

    /** All that can be cooked: the mod's own in their order, then a pack's. */
    public static List<RecipeHolder<KitchenRecipe>> recipes(Level level) {
        List<Item> menu = menu();
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.KITCHEN.get()).stream()
                .sorted(Comparator.<RecipeHolder<KitchenRecipe>>comparingInt(holder -> Math.floorMod(menu.indexOf(holder.value().result().getItem()), Integer.MAX_VALUE))
                        .thenComparing(RecipeHolder::id)).toList();
    }

    /** What this player can cook with here: all in its bag but what it wears or holds in its other hand, and what is in the fridges near the stove. */
    private static Larder larder(ServerPlayer player, List<FridgeBlockEntity> fridges) {
        List<ItemStack> all = new ArrayList<>(player.getInventory().items);
        fridges.forEach(fridge -> all.addAll(fridge.stacks()));
        return new Larder(all);
    }

    /** How many times this can be cooked: in creative mode as often as fits, for nothing. */
    private static int times(ServerPlayer player, KitchenRecipe recipe, Larder larder) {
        int most = Mth.clamp(recipe.result().getMaxStackSize() / recipe.result().getCount(), 1, MOST);
        return player.hasInfiniteMaterials() ? most : recipe.times(larder, most);
    }

    /** The idle stove here that this player stands by, or null. */
    @Nullable
    private static StoveBlockEntity idle(ServerPlayer player, BlockPos pos) {
        return !player.isSpectator() && player.canInteractWithBlock(pos, LEEWAY) && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof StoveBlockEntity stove
                && stove.phase() == StoveBlock.Phase.IDLE ? stove : null;
    }

    public static Board board(ServerPlayer player, BlockPos pos) {
        if (idle(player, pos) == null) {
            return new Board(pos, List.of(), false);
        }
        CookRecord record = player.getData(SoulAttachments.COOKED);
        List<FridgeBlockEntity> fridges = FridgeBlockEntity.near(player.serverLevel(), pos);
        Larder larder = larder(player, fridges);
        return new Board(pos, recipes(player.level()).stream().map(holder -> {
            KitchenRecipe recipe = holder.value();
            Item made = recipe.result().getItem();
            return new Card(holder.id(), recipe.needs().stream().map(larder::count).toList(), times(player, recipe, larder), record.has(made), record.hasYummy(made));
        }).toList(), !fridges.isEmpty());
    }

    public static void open(ServerPlayer player, BlockPos stove) {
        BleachNetwork.sendKitchen(player, board(player, stove), true);
    }

    /** Cooks this dish so many times, if that is asked for and can be done; else the page is told how things are. */
    public static void act(ServerPlayer player, BlockPos pos, Optional<ResourceLocation> wanted, int times) {
        StoveBlockEntity stove = idle(player, pos);
        KitchenRecipe recipe = stove == null || wanted.isEmpty() ? null : recipes(player.level()).stream().filter(holder -> holder.id().equals(wanted.get())).map(RecipeHolder::value).findFirst().orElse(null);
        List<FridgeBlockEntity> fridges = recipe == null ? List.of() : FridgeBlockEntity.near(player.serverLevel(), pos);
        Larder larder = larder(player, fridges);
        if (recipe != null && times > 0 && times <= times(player, recipe, larder)
                && (player.hasInfiniteMaterials() || recipe.take(larder, times, left -> player.getInventory().placeItemBackInInventory(left)))) {
            player.getInventory().setChanged();
            fridges.forEach(FridgeBlockEntity::setChanged);
            stove.cook(player, recipe.result().copyWithCount(recipe.result().getCount() * times));
        } else if (stove == null) {
            // Its page closes by itself now, so it is told why.
            inUse(player, pos);
        } else if (wanted.isPresent()) {
            player.displayClientMessage(Component.translatable("message.bleach.kitchen.gone").withStyle(ChatFormatting.YELLOW), true);
        }
        BleachNetwork.sendKitchen(player, board(player, pos), false);
    }

    /** Tells a player by a stove on which somebody else cooks that this is so. */
    private static void inUse(ServerPlayer player, BlockPos pos) {
        if (!player.isSpectator() && player.canInteractWithBlock(pos, LEEWAY) && player.level().isLoaded(pos) && player.level().getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            stove.tellBusy(player);
        }
    }

    /** What this player cooked is done. Only the mod's own is noted down. */
    public static void done(ServerPlayer cook, Item made, boolean yummy) {
        List<Item> menu = menu();
        if (!menu.contains(made)) {
            return;
        }
        CookRecord record = cook.getData(SoulAttachments.COOKED).with(made, yummy);
        cook.setData(SoulAttachments.COOKED, record);
        Milestones.grant(cook, Milestones.COOK);
        if (yummy) {
            Milestones.grant(cook, Milestones.COOK_YUMMY);
        }
        if (menu.stream().allMatch(record::has)) {
            Milestones.grant(cook, Milestones.COOK_ALL);
        }
    }

    /** Somebody ate this: it does its good, and broth stills a Hollow's hunger. On the server. */
    public static void eaten(LivingEntity eater, Dish dish, boolean yummy) {
        if (dish == Dish.BONE_BROTH) {
            still(eater);
        }
        if (!dish.meals().isEmpty()) {
            dish.served(eater.getRandom()).give(eater, Meal.ticks(yummy));
        }
    }

    /** Broth of bones stills a Hollow's own hunger by a little. */
    private static void still(LivingEntity eater) {
        if (eater instanceof Player player && HollowPlayerLogic.isHollowPlayer(player)) {
            HollowBody.addSatiety(SoulLogic.get(player), Dish.BROTH_SATIETY);
        }
    }

    /**
     * A bowlful out of the hot pot here for this player, and a bite for the little spirit it has along. All who ate of the pot and are
     * still about have the more of it the more they are. Who has had of it and is full leaves the rest to others.
     */
    public static void share(ServerPlayer guest, BlockPos pos) {
        BlockState state = guest.level().getBlockState(pos);
        if (guest.isSpectator() || !(guest.level().getBlockEntity(pos) instanceof HotPotBlockEntity pot)) {
            return;
        }
        if (pot.hasFed(guest) && !guest.canEat(false)) {
            guest.displayClientMessage(Component.translatable("message.bleach.kitchen.full").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        guest.getFoodData().eat(POT_FILLS, POT_SATURATION);
        still(guest);
        Pets.bite(guest);
        List<ServerPlayer> about = pot.feed(guest, guest.serverLevel());
        if (about.size() > 1) {
            about.forEach(each -> Milestones.grant(each, Milestones.COOK_SHARED));
        }
        guest.serverLevel().sendParticles(about.size() > 1 ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, guest.getX(), guest.getEyeY() + 0.4, guest.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
        guest.level().playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.6F, 0.9F + 0.2F * guest.getRandom().nextFloat());
        HotPotBlock.takeBowl(guest.level(), pos, state);
    }

    /** How much faster this soul's reiryoku comes back for what it ate. */
    public static double refill(LivingEntity soul) {
        return soul.hasEffect(Meal.FOCUS.effect()) ? Meal.REFILL : 1.0;
    }
}
