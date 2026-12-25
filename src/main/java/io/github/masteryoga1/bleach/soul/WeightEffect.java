package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * Wabisuke's weights on a creature, one a level: each takes 15% of its pace, on foot and in water, a tenth of a player's
 * swing and a quarter of its jump. They are one count, whoever laid them, and go all at once, so long after the last touch.
 * Canon's blade doubles what a thing weighs at each touch: that weights add, and end, is ours.
 */
public final class WeightEffect extends MobEffect {
    public WeightEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A93A6);
        AttributeModifier.Operation share = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("weight_speed"), -0.15, share);
        addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("weight_swim_speed"), -0.15, share);
        addAttributeModifier(Attributes.ATTACK_SPEED, BleachMod.id("weight_swing"), -0.10, share);
        addAttributeModifier(Attributes.JUMP_STRENGTH, BleachMod.id("weight_jump"), -0.25, share);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    /** The ground gives off dust under its feet, more with each weight, for who can see spirits. */
    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, ParticleTypes.DUST_PLUME, creature.getX(), creature.getY() + 0.1, creature.getZ(),
                    2 * (amplifier + 1), 0.5 * creature.getBbWidth(), 0.05, 0.5 * creature.getBbWidth(), 0.0);
        }
        return true;
    }

    /** How many it bears. On a client, the ones the server last told it of. */
    public static int of(LivingEntity creature) {
        MobEffectInstance on = creature.getEffect(ModEffects.WEIGHT);
        return on == null ? 0 : on.getAmplifier() + 1;
    }

    /** Lays one more on a body, if it bears more from this wielder, and has them all last anew: how many it bears then. */
    public static int lay(LivingEntity creature, LivingEntity from) {
        int had = of(creature), most = BleachConfig.get(BleachConfig.WABISUKE_MOST);
        int lasts = 20 * BleachConfig.get(BleachConfig.WABISUKE_LASTS_SECONDS);
        int weights = Math.max(had, Math.min(had + 1, SpiritArts.grip(from, creature, most)));
        creature.forceAddEffect(new MobEffectInstance(ModEffects.WEIGHT, lasts, weights - 1, false, false, true), from);
        // Behind a shield no harm would tell him.
        if (weights != had && creature instanceof Player bowed && SoulLogic.seesSpirits(bowed)) {
            bowed.displayClientMessage(Component.translatable("message.bleach.weight", weights, most)
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return of(creature);
    }
}
