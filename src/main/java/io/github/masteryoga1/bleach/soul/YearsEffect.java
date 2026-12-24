package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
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
 * Baraggan's years on a creature, one a level: each takes a tenth of its greatest health and a twentieth of its pace, on foot
 * and in water. They fall off one by one, each hidden under the next as vanilla keeps a weaker effect under a stronger, all
 * counting down at once, and saved with it. Health over the lowered ceiling is lost, and only the ceiling comes back.
 */
public final class YearsEffect extends MobEffect {
    private static final int MOST = 5;

    public YearsEffect() {
        super(MobEffectCategory.HARMFUL, 0xC9C2B5);
        addAttributeModifier(Attributes.MAX_HEALTH, BleachMod.id("years_health"), -0.1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("years_speed"), -0.05,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("years_swim_speed"), -0.05,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    /** How many of his years it carries. On a client, the ones the server last told it of. */
    public static int of(LivingEntity creature) {
        MobEffectInstance on = creature.getEffect(ModEffects.YEARS);
        return on == null ? 0 : Math.min(on.getAmplifier() + 1, MOST);
    }

    /** Lays so many more on it, one at least and five in all, each to last its time from now. How many it carries then. */
    public static int give(LivingEntity creature, int more, LivingEntity from) {
        int years = Math.min(of(creature) + more, MOST), ticks = BleachConfig.get(BleachConfig.BARAGGAN_YEARS_SECONDS) * 20;
        MobEffectInstance on = null;
        for (int year = 1; year <= years; year++) {
            on = new MobEffectInstance(ModEffects.YEARS, (years - year + 1) * ticks, year - 1, false, false, true, on);
        }
        creature.forceAddEffect(on, from); // Whole, in the old one's place: added to it, only the uppermost year would be.
        creature.setHealth(creature.getHealth()); // Held to its ceiling now, not at the end of its next tick.
        return of(creature);
    }
}
