package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * What Baraggan's ring does to one who stands in it: a hundredth of its pace, on foot and in water, goes for each level, and
 * no Shunpo, Sonído or Hirenkyaku begins ({@link FlashStep#perform}). Nothing else is taken. Both paces are attributes the
 * server sends, so a player's own client walks at the lower one and is never set back. The ring gives ten ticks at a time
 * and nothing else gives any, so out of it this runs out by itself.
 */
public final class HushEffect extends MobEffect {
    public HushEffect() {
        super(MobEffectCategory.HARMFUL, 0xC9C2B5);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("hush_speed"), -0.01,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("hush_swim_speed"), -0.01,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    /**
     * Ten ticks of it from him, for this creature and for any it rides, whose pace is its own then. At a pace of 1 there is
     * nothing to take, so none is given, and the flash step is free as well.
     */
    public static void give(LivingEntity creature, LivingEntity from) {
        int taken = (int) Math.round(100.0 * (1.0 - BleachConfig.get(BleachConfig.BARAGGAN_RING_PACE)));
        for (Entity each = creature; taken > 0 && each instanceof LivingEntity body; each = each.getVehicle()) {
            body.addEffect(new MobEffectInstance(ModEffects.HUSH, 10, taken - 1, false, false, false), from);
        }
    }
}
