package io.github.masteryoga1.bleach.food;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Arrays;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a cooked dish ({@link Dish}) does for whoever eats it, for some minutes: small comforts, each an effect with an icon
 * ({@link MealEffect}), and one at a time, as the next meal takes the last one's place. None decides a fight.
 */
public enum Meal implements StringRepresentable {
    /** Reiryoku comes back a tenth faster. */
    FOCUS(0xF7A8C4),
    /** A little faster on foot. */
    QUICK(0xE9A650),
    /** Jumps over a fence, and falls two blocks further unhurt. */
    SPRING(0xF4E3EC),
    /** Swims faster, with more breath. */
    SWIM(0x5FB4E8),
    /** Fire goes out in half the time. */
    COOL(0x9FE4FF),
    /** Hearts come back slowly while nobody fights. */
    WARM(0xF2C14E),
    /** Breaks blocks a little faster. */
    STRONG(0xD9702E),
    /** Two hearts more. */
    HEARTY(0xE8405A),
    /** Of a pot that is shared: a heart more for each who ate of it, up to {@link #MOST_COMPANY}. */
    COMPANY(0xFF9A5C);

    /** What of a shared pot is worth more hearts: so many who eat of it. */
    public static final int MOST_COMPANY = 3;
    /** What a Focus is worth. */
    public static final double REFILL = 1.1;
    /** How much longer an extra yummy dish does its good. */
    private static final double YUMMY = 1.5;
    private final int colour;

    Meal(int colour) {
        this.colour = colour;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int colour() {
        return colour;
    }

    public Holder<MobEffect> effect() {
        return ModEffects.MEALS.get(this);
    }

    /** What it is called, as its effect is. */
    public MutableComponent title() {
        return Component.translatable("effect.bleach.meal_" + getSerializedName());
    }

    /** What it does, in words. */
    public MutableComponent words() {
        return Component.translatable("meal.bleach." + getSerializedName());
    }

    /** What a dish may do that is eaten alone. */
    static Meal[] alone() {
        return Arrays.stream(values()).filter(meal -> meal != COMPANY).toArray(Meal[]::new);
    }

    /** For how many ticks a dish does its good; 0 where the server has that off. */
    public static int ticks(boolean yummy) {
        return (int) Math.round(BleachConfig.get(BleachConfig.MEAL_MINUTES) * 1200.0 * (yummy ? YUMMY : 1.0));
    }

    /** That time as a clock shows it. */
    public static String time(boolean yummy) {
        return StringUtil.formatTickDuration(ticks(yummy), 20.0F);
    }

    /** This is what its last dish does for it now; null for none. */
    @Nullable
    public static Meal of(LivingEntity eater) {
        for (Meal meal : values()) {
            if (eater.hasEffect(meal.effect())) {
                return meal;
            }
        }
        return null;
    }

    /** Does it this good, in place of any other meal's, for so many ticks. */
    public void give(LivingEntity eater, int ticks) {
        give(eater, ticks, 0);
    }

    /** The same, so many times as strong and once more. */
    public void give(LivingEntity eater, int ticks, int more) {
        for (Meal other : values()) {
            if (other != this) {
                eater.removeEffect(other.effect());
            }
        }
        if (ticks <= 0) {
            return;
        }
        float before = eater.getMaxHealth();
        eater.addEffect(new MobEffectInstance(effect(), ticks, more, false, false, true));
        switch (this) {
            // The hearts that are more come full, but only once.
            case HEARTY, COMPANY -> eater.heal(Math.max(0.0F, eater.getMaxHealth() - before));
            case COOL -> eater.clearFire();
            default -> {
            }
        }
        if (eater instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.bleach.kitchen.meal", title().withStyle(ChatFormatting.GOLD), this == COMPANY && more > 0 ? Component.translatable("meal.bleach.company.more", more + 1) : words()), true);
        }
    }
}
