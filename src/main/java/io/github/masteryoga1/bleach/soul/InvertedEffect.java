package io.github.masteryoga1.bleach.soul;

import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

/**
 * Sakasama no Sekai, the inverted world, on one who has smelt {@link Sakanade}: before is behind, left is right and up is
 * down. What comes of that is {@link Sakasama}'s, and what a player sees of it its own client's.
 */
public final class InvertedEffect extends MobEffect {
    public InvertedEffect() {
        super(MobEffectCategory.HARMFUL, Sakanade.COLOUR);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }
}
