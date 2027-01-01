package io.github.masteryoga1.bleach.soul;

import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;

/** A shadow that hangs on whom a sword of a player's own making has struck: all it does to others is a fifth softer. */
public final class ShadeEffect extends MobEffect {
    /** What is left of a harm done by one who wears it. */
    static final float KEEPS = 0.8F;

    public ShadeEffect() {
        super(MobEffectCategory.HARMFUL, 0x2E2440);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    /** Smoke about its head, for who can see spirits. */
    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, ParticleTypes.SMOKE, creature.getX(), creature.getEyeY(), creature.getZ(), 2,
                    0.4 * creature.getBbWidth(), 0.15, 0.4 * creature.getBbWidth(), 0.0);
        }
        return true;
    }
}
