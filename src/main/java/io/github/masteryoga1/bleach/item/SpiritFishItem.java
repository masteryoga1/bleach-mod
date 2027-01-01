package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A spirit fish that was caught. Raw it fills little, but it is a spirit, so a Hollow can taste it. Nobody eats a king. Those out of lava do not burn. */
public final class SpiritFishItem extends Item {
    /** The soul hunger it stills, of 100: a third of what a bowl of broth does. */
    public static final float SATIETY = 5.0F;
    private final SpiritFish fish;

    public SpiritFishItem(SpiritFish fish) {
        super(properties(fish));
        this.fish = fish;
    }

    private static Properties properties(SpiritFish fish) {
        Properties properties = new Properties().rarity(fish.rank().rarity());
        if (!fish.isKing()) {
            properties.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build());
        }
        return fish.land().bed() == FishLand.Bed.LAVA ? properties.fireResistant() : properties;
    }

    public SpiritFish fish() {
        return fish;
    }

    /** A Hollow's food bar is always full, its hunger being another: it may eat all the same. */
    @Nullable
    @Override
    public FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity eater) {
        FoodProperties food = super.getFoodProperties(stack, eater);
        return food != null && eater instanceof Player player && HollowPlayerLogic.isHollowPlayer(player)
                ? new FoodProperties(food.nutrition(), food.saturation(), true, food.eatSeconds(), food.usingConvertsTo(), food.effects()) : food;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide && eater instanceof Player player && HollowPlayerLogic.isHollowPlayer(player)) {
            HollowBody.addSatiety(SoulLogic.get(player), SATIETY);
        }
        return super.finishUsingItem(stack, level, eater);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.bleach." + fish.getSerializedName() + ".desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("fish.bleach.from", fish.land().title()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
