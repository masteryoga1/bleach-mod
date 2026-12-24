package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * A leg one of Zommari's eyes has taken: half the pace on foot and in water, no sprint ({@code LivingEntityMixin} too), no
 * jump and no mount ({@link BakudoEffect#register}, where a held body is refused them) and no Shunpo, Sonído or Hirenkyaku
 * ({@link FlashStep#perform}). All else stays the soul's own. The eye that holds it gives ten ticks at a time ({@code
 * Zommari.tick}) and nothing else gives any, so whatever ends the hold, this runs out by itself.
 */
public final class AmorEffect extends MobEffect {
    public AmorEffect() {
        super(MobEffectCategory.HARMFUL, 0xE3B34F);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("amor_leg_speed"), -0.5,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("amor_leg_swim_speed"), -0.5,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, BleachMod.id("amor_leg_jump"), -1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    /** Both sides, as a player's own client runs; and the server sets it down, but from what Negación holds it in. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.setSprinting(false);
        if (!entity.level().isClientSide() && entity.isPassenger() && !Negacion.held(entity)) {
            entity.stopRiding();
        }
        return true;
    }
}
