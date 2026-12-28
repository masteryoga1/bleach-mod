package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.EffectCure;

/**
 * What {@link Senka} leaves in a body: its Saketsu and Hakusui, which a soul's power comes from, are pierced. Until they close
 * again its blows are a quarter weaker, its reiatsu counts for less ({@link SoulLogic#reiatsu}), so that others get through to
 * it and it less to them, and a player's reiryoku does not refill ({@link SoulEvents#mayRegenerate}). In canon they do not
 * close: that they do, and what is left meanwhile, are ours.
 */
public final class SaketsuEffect extends MobEffect {
    public SaketsuEffect() {
        super(MobEffectCategory.HARMFUL, 0xB8D4F2);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, BleachMod.id("saketsu_strength"), -0.25,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** What is left of this creature's reiatsu, from what it has whole. */
    static float left(LivingEntity creature, float whole) {
        return creature.hasEffect(ModEffects.SAKETSU)
                ? (float) (whole * BleachConfig.get(BleachConfig.SENKA_REIATSU_LEFT)) : whole;
    }

    /** No sickness: neither milk nor a totem closes them. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    /** Its power leaks out as pale motes, for who can see spirits. */
    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, ParticleTypes.END_ROD, creature.getX(), creature.getY() + 0.65 * creature.getBbHeight(),
                    creature.getZ(), 1, 0.3 * creature.getBbWidth(), 0.1, 0.3 * creature.getBbWidth(), 0.02);
        }
        return true;
    }
}
