package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Stamped as cute by Riruka Dokugamine's Dollhouse: as small as a doll, and no stronger than one should be. */
public final class DollEffect extends MobEffect {
    private static final double SMALLER = -0.62, WEAKER = -0.3;

    public DollEffect() {
        super(MobEffectCategory.HARMFUL, 0xFF7FB6);
        addAttributeModifier(Attributes.SCALE, BleachMod.id("doll_size"), SMALLER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, BleachMod.id("doll_strength"), WEAKER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
