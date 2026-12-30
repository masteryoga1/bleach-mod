package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * Askin Nakk Le Vaar's Deathdealing in a body, one step a level: he has lowered how much of anything it can bear, so that
 * less and less heals it, a quarter less a step, and with the last what would heal it harms it instead. Each step takes a
 * little of its health every second. The steps wear off one by one; milk takes them all.
 */
public final class DoseEffect extends MobEffect {
    public static final int MOST = 5, STEP_LASTS = 100;
    /** What each takes off healing, and of the most health it can have in a second; and what healing harms, of itself, at the last. */
    private static final float HEALS_LESS = 0.25F, TAKES = 0.008F, HEALING_HARMS = 0.5F;
    private static final ResourceKey<DamageType> DOSE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("lethal_dose"));

    public DoseEffect() {
        super(MobEffectCategory.HARMFUL, 0xC85AC8);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel) {
            creature.hurt(source(creature), creature.getMaxHealth() * TAKES * Math.min(MOST, amplifier + 1));
        }
        return true;
    }

    private static DamageSource source(LivingEntity creature) {
        return creature.damageSources().source(DOSE);
    }

    /** How many steps it bears, from 0 to 5. On a client, as the server last told it. */
    public static int of(LivingEntity creature) {
        MobEffectInstance on = creature.getEffect(ModEffects.DOSE);
        return on == null ? 0 : Math.min(MOST, on.getAmplifier() + 1);
    }

    /** One step more, each to last its time from now. How many it bears then. */
    public static int lay(LivingEntity creature) {
        if (!creature.isAlive() || creature instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return 0;
        }
        int had = of(creature), steps = Math.min(MOST, had + 1);
        MobEffectInstance on = null;
        for (int step = 1; step <= steps; step++) {
            on = new MobEffectInstance(ModEffects.DOSE, (steps - step + 1) * STEP_LASTS, step - 1, false, false, true, on);
        }
        // Whole, in the old one's place: added to it, only the uppermost step would be.
        creature.forceAddEffect(on, null);
        if (steps > had && creature instanceof Player player) {
            player.displayClientMessage((steps == MOST ? Component.translatable("message.bleach.dose.full")
                    : Component.translatable("message.bleach.dose", steps, MOST)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return steps;
    }

    /** Less heals a body so dosed, and at the last step it is poison. */
    public static void onHeal(LivingHealEvent event) {
        LivingEntity creature = event.getEntity();
        int steps = creature.level().isClientSide() ? 0 : of(creature);
        if (steps >= MOST) {
            float amount = event.getAmount();
            event.setCanceled(true);
            creature.hurt(source(creature), amount * HEALING_HARMS);
        } else if (steps > 0) {
            event.setAmount(event.getAmount() * (1.0F - HEALS_LESS * steps));
        }
    }
}
