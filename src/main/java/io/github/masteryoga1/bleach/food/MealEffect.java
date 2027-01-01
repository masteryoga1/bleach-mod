package io.github.masteryoga1.bleach.food;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;

/** A {@link Meal} in the belly: its numbers. Milk takes it away, as it does any other effect. */
public final class MealEffect extends MobEffect {
    /** The health a Hearty meal adds, and what a Warm one gives back each time. */
    static final float HEARTS = 4.0F;
    private static final float WARMTH = 1.0F;
    private static final int WARMTH_TICKS = 80;
    /** What each who ate of a shared pot adds. */
    private static final double COMPANY_HEART = 2.0;
    /** How long after a blow, given or taken, a fight is over. */
    private static final int FIGHT = 100;
    private final Meal meal;

    public MealEffect(Meal meal) {
        super(MobEffectCategory.BENEFICIAL, meal.colour());
        this.meal = meal;
        switch (meal) {
            case QUICK -> with(Attributes.MOVEMENT_SPEED, 0.08, Operation.ADD_MULTIPLIED_TOTAL);
            case SPRING -> {
                with(Attributes.JUMP_STRENGTH, 0.07, Operation.ADD_VALUE);
                with(Attributes.SAFE_FALL_DISTANCE, 2.0, Operation.ADD_VALUE);
            }
            case SWIM -> {
                with(NeoForgeMod.SWIM_SPEED, 0.25, Operation.ADD_MULTIPLIED_TOTAL);
                with(Attributes.OXYGEN_BONUS, 1.0, Operation.ADD_VALUE);
            }
            case COOL -> with(Attributes.BURNING_TIME, -0.5, Operation.ADD_MULTIPLIED_TOTAL);
            case STRONG -> with(Attributes.BLOCK_BREAK_SPEED, 0.15, Operation.ADD_MULTIPLIED_TOTAL);
            case HEARTY -> with(Attributes.MAX_HEALTH, HEARTS, Operation.ADD_VALUE);
            case COMPANY -> with(Attributes.MAX_HEALTH, COMPANY_HEART, Operation.ADD_VALUE);
            case FOCUS, WARM -> {
            }
        }
    }

    private void with(Holder<Attribute> attribute, double amount, Operation how) {
        addAttributeModifier(attribute, BleachMod.id("meal_" + meal.getSerializedName()), amount, how);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return meal == Meal.WARM && duration % WARMTH_TICKS == 0;
    }

    /** Warmth heals a body at rest, and thaws it. */
    @Override
    public boolean applyEffectTick(LivingEntity eater, int amplifier) {
        eater.setTicksFrozen(0);
        if (!fights(eater)) {
            eater.heal(WARMTH);
        }
        return true;
    }

    private static boolean fights(LivingEntity eater) {
        return eater.getLastDamageSource() != null || eater.getLastHurtByMob() != null && eater.tickCount - eater.getLastHurtByMobTimestamp() < FIGHT
                || eater.getLastHurtMob() != null && eater.tickCount - eater.getLastHurtMobTimestamp() < FIGHT;
    }
}
