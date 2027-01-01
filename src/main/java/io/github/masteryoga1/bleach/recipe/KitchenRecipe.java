package io.github.masteryoga1.bleach.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.registry.ModRecipes;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * A dish cooked on a stove from so many of each thing, out of the cook's own bag and the fridges by it. In a data pack:
 * <pre>
 * {"type": "bleach:kitchen", "ingredients": [{"item": "minecraft:wheat_seeds", "count": 4}, {"item": "minecraft:dried_kelp"}],
 *  "result": {"id": "bleach:onigiri", "count": 2}}
 * </pre>
 */
public record KitchenRecipe(List<SizedIngredient> needs, ItemStack result) implements Recipe<KitchenRecipe.Larder> {
    /** More than this does not fit on the kitchen's page. */
    private static final int MOST_NEEDS = 5;
    public static final MapCodec<KitchenRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.FLAT_CODEC.listOf(1, MOST_NEEDS).fieldOf("ingredients").forGetter(KitchenRecipe::needs),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(KitchenRecipe::result)).apply(instance, KitchenRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, KitchenRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), KitchenRecipe::needs, ItemStack.STREAM_CODEC, KitchenRecipe::result, KitchenRecipe::new);

    /** All there is to cook with: the very stacks, which cooking takes from. */
    public record Larder(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }

        /** How many of these there are that will do for this. */
        public int count(SizedIngredient need) {
            return stacks.stream().filter(need.ingredient()).mapToInt(ItemStack::getCount).sum();
        }
    }

    /** What would be taken from each stack for so many times this, or null if that is more than there is. */
    private int[] taken(Larder larder, int times) {
        int[] taken = new int[larder.size()];
        // What there is least of first, or one need might take the only thing that would do for another.
        for (SizedIngredient need : needs.stream().sorted(Comparator.comparingInt(larder::count)).toList()) {
            int left = need.count() * times;
            for (int i = 0; i < taken.length && left > 0; i++) {
                ItemStack stack = larder.getItem(i);
                if (need.ingredient().test(stack)) {
                    int more = Math.min(left, stack.getCount() - taken[i]);
                    taken[i] += more;
                    left -= more;
                }
            }
            if (left > 0) {
                return null;
            }
        }
        return taken;
    }

    /** How many times it can be cooked of what is there, this often at most. */
    public int times(Larder larder, int most) {
        int times = 0;
        while (times < most && taken(larder, times + 1) != null) {
            times++;
        }
        return times;
    }

    /** Takes what so many times this needs, if there is that much, and hands over what is left of it, such as an empty bucket. */
    public boolean take(Larder larder, int times, Consumer<ItemStack> left) {
        int[] taken = taken(larder, times);
        if (taken == null) {
            return false;
        }
        for (int i = 0; i < taken.length; i++) {
            ItemStack stack = larder.getItem(i);
            if (taken[i] > 0 && stack.hasCraftingRemainingItem()) {
                left.accept(stack.getCraftingRemainingItem().copyWithCount(taken[i]));
            }
            stack.shrink(taken[i]);
        }
        return true;
    }

    @Override
    public boolean matches(Larder larder, Level level) {
        return times(larder, 1) > 0;
    }

    @Override
    public ItemStack assemble(Larder larder, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        needs.forEach(need -> ingredients.add(need.ingredient()));
        return ingredients;
    }

    /** Kept out of the recipe book, which has no tab for a stove. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.KITCHEN_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.KITCHEN.get();
    }

    public static final class Serializer implements RecipeSerializer<KitchenRecipe> {
        @Override
        public MapCodec<KitchenRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, KitchenRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
