package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.registry.ModEffects;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Gremmy Thoumeaux has imagined these bones to be cookies: a quarter more harm from whatever strikes them. */
public final class BrittleEffect extends MobEffect {
    public static final int LASTS = 160;
    public static final float MORE = 1.25F;

    public BrittleEffect() {
        super(MobEffectCategory.HARMFUL, 0xE0B070);
    }

    public static void lay(LivingEntity creature) {
        creature.addEffect(new MobEffectInstance(ModEffects.BRITTLE, LASTS, 0, false, false, true));
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getEntity().hasEffect(ModEffects.BRITTLE)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * MORE);
        }
    }
}
