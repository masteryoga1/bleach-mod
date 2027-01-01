package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.food.Dish;
import io.github.masteryoga1.bleach.food.Kitchen;
import io.github.masteryoga1.bleach.food.Meal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A cooked dish, to be eaten. */
public final class DishItem extends Item implements Cooked {
    private static final int STACK = 16;
    private final Dish dish;

    public DishItem(Dish dish) {
        super(new Properties().stacksTo(STACK).food(dish.food()));
        this.dish = dish;
    }

    public Dish dish() {
        return dish;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        boolean yummy = Cooked.isYummy(stack);
        ItemStack left = super.finishUsingItem(stack, level, eater);
        if (!level.isClientSide) {
            Kitchen.eaten(eater, dish, yummy);
        }
        return left;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return dish.isDrunk() ? UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Cooked.named(stack, super.getName(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        words(Cooked.isYummy(stack)).forEach(line -> tooltip.add(line.copy().withStyle(ChatFormatting.GRAY)));
    }

    /** What the help is, and for how long. */
    @Override
    public List<Component> words(boolean yummy) {
        Component what = Component.translatable("item.bleach." + dish.getSerializedName() + ".desc");
        if (dish.meals().isEmpty() || Meal.ticks(yummy) <= 0) {
            return List.of(what);
        }
        return List.of(what, dish.meals().size() > 1 ? Component.translatable("item.bleach.dish.help.any", Meal.time(yummy))
                : Component.translatable("item.bleach.dish.help", dish.meals().getFirst().words(), Meal.time(yummy)));
    }
}
