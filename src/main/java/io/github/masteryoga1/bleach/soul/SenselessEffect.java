package io.github.masteryoga1.bleach.soul;

import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

/**
 * What {@link Enma}'s dome does to whoever is in it, a few ticks at a time: no sight, no hearing and no sense for reiatsu
 * ({@link Pesquisa#senses}). A player's own client puts out its light and its sound by this; what a creature loses is
 * {@link Enma}'s. By itself it changes nothing else.
 */
public final class SenselessEffect extends MobEffect {
    public SenselessEffect() {
        super(MobEffectCategory.HARMFUL, 0x14101F);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }
}
