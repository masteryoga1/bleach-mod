package io.github.masteryoga1.bleach.garden;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.food.FoodProperties;

/**
 * What grows in a garden. Each is its own seed, as a carrot is: what is picked can be planted. What they look like is in
 * {@code tools/art/garden.py}, which names the same ones.
 */
public enum GardenPlant implements StringRepresentable {
    /** Grows on a ploughed field, and fastest with its feet in water. */
    RICE("rice", 0, 0),
    /** A long white radish. */
    DAIKON("daikon", 0, 2),
    /** Beans in their pods. */
    EDAMAME("edamame", 0, 1),
    /** Low plants that bear again and again. */
    STRAWBERRY("strawberry", 1, 2),
    /** A bush whose young leaves are picked. */
    TEA("tea_leaves", 1, 0);

    /** So many steps from a seed to a ripe plant. */
    public static final int RIPE = 3;
    private final String item;
    private final int after;
    private final int fills;

    GardenPlant(String item, int after, int fills) {
        this.item = item;
        this.after = after;
        this.fills = fills;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What is planted and picked, by the name of its item. */
    public String item() {
        return item;
    }

    /** The block's name. */
    public String block() {
        return getSerializedName() + "_plant";
    }

    /** How grown it is once it was picked: from nothing, and one of its crop goes back into the ground, or still a bush. */
    public int after() {
        return after;
    }

    public boolean isReplanted() {
        return after == 0;
    }

    /** As food, raw; null for what nobody would eat so. */
    @Nullable
    public FoodProperties food() {
        return fills == 0 ? null : new FoodProperties.Builder().nutrition(fills).saturationModifier(0.3F).build();
    }
}
