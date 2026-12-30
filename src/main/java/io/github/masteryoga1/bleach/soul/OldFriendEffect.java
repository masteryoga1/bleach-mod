package io.github.masteryoga1.bleach.soul;

import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

/** Cut by Shūkurō Tsukishima's Book of the End: he has been there all its life, and its blows do nothing to him ({@code BookOfTheEnd}). */
public final class OldFriendEffect extends MobEffect {
    public OldFriendEffect() {
        super(MobEffectCategory.HARMFUL, 0x8FE0A8);
    }

    /** No milk washes a memory away. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effect) {
    }
}
