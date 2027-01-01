package io.github.masteryoga1.bleach.food;

import java.util.List;
import java.util.Locale;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Items;

/**
 * What is cooked on a stove ({@link Kitchen}), in the order of its page: how it fills, what it does ({@link Meal}), and whether it
 * comes in a bowl. What goes into each is a recipe of the data pack's ({@code data/bleach/recipe/kitchen}), and what it looks like is
 * in {@code tools/art/food.py}, which names the same ones.
 */
public enum Dish implements StringRepresentable {
    /** Rice pressed in the hand, in a strip of seaweed: eaten in no time, and good for nothing else. */
    ONIGIRI(6, 0.6F, false),
    /** Three dumplings on a stick. */
    DANGO(4, 0.4F, false, Meal.FOCUS),
    /** A cake in the shape of a fish, sweet inside. */
    TAIYAKI(5, 0.5F, false, Meal.QUICK),
    /** Soft rice cake round a berry. */
    MOCHI(4, 0.4F, false, Meal.SPRING),
    SUSHI(7, 0.7F, false, Meal.SWIM),
    /** A whole fish off the fire, with salt; a furnace or a campfire does it too. */
    GRILLED_FISH(6, 0.8F, false, Meal.QUICK),
    /** Raw fish in slices, as a cook does it. */
    SASHIMI(7, 0.6F, false, Meal.SWIM),
    SHAVED_ICE(3, 0.2F, true, Meal.COOL),
    RAMEN(10, 0.8F, true, Meal.WARM),
    CURRY(10, 0.8F, true, Meal.STRONG),
    /** A box with a whole dinner in it. */
    BENTO(14, 0.8F, false, Meal.HEARTY),
    /** Things boiled in one pot: radish, egg and fish cake. */
    ODEN(9, 0.8F, true, Meal.WARM),
    /** Beans in their pods, boiled, with salt. */
    EDAMAME_BOWL(4, 0.5F, true, Meal.STRONG),
    STRAWBERRY_CAKE(6, 0.5F, false, Meal.SPRING),
    /** To drink. */
    GREEN_TEA(2, 0.4F, true, Meal.FOCUS),
    /** Nobody knows what it does before it is eaten. */
    MYSTERY_STEW(8, 0.6F, true, Meal.alone()),
    /** The one dish that a Hollow can taste; poor fare for anyone else. */
    BONE_BROTH(3, 0.3F, true, Meal.WARM);

    /** The soul hunger that a bowl of broth stills, of 100: half of what a Plus does. */
    public static final float BROTH_SATIETY = 15.0F;
    private final int fills;
    private final float saturation;
    private final boolean bowl;
    private final List<Meal> meals;

    Dish(int fills, float saturation, boolean bowl, Meal... meals) {
        this.fills = fills;
        this.saturation = saturation;
        this.bowl = bowl;
        this.meals = List.of(meals);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What it may do: nothing, one thing, or one of several. */
    public List<Meal> meals() {
        return meals;
    }

    public boolean isDrunk() {
        return this == GREEN_TEA;
    }

    /** What it does this time. Only for a dish that does something. */
    Meal served(RandomSource random) {
        return meals.get(random.nextInt(meals.size()));
    }

    /** As food: what does more than fill is eaten on a full belly too. */
    public FoodProperties food() {
        FoodProperties.Builder food = new FoodProperties.Builder().nutrition(fills).saturationModifier(saturation);
        if (meals.isEmpty()) {
            food.fast();
        } else {
            food.alwaysEdible();
        }
        return (bowl ? food.usingConvertsTo(Items.BOWL) : food).build();
    }
}
