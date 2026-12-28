package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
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
 * The legs or the arms Ashisogi Jizō has cut, which hear nothing more from the head that would move them. The legs carry
 * their bearer at half its pace, on foot and in water, and jump half as well; the arms strike 40% softer and slower and dig
 * at half the pace. Canon's cut stops a limb altogether and leaves it the pain: that some use is left, and that it all comes
 * back, is ours. Ransōtengai's threads move a body all the same, as they did against this very blade.
 */
public final class NumbEffect extends MobEffect {
    public NumbEffect(boolean arms) {
        super(MobEffectCategory.HARMFUL, 0x9A5FC0);
        AttributeModifier.Operation share = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        if (arms) {
            addAttributeModifier(Attributes.ATTACK_DAMAGE, BleachMod.id("numb_arms_damage"), -0.4, share);
            addAttributeModifier(Attributes.ATTACK_SPEED, BleachMod.id("numb_arms_swing"), -0.4, share);
            addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, BleachMod.id("numb_arms_digging"), -0.5, share);
        } else {
            addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("numb_legs_speed"), -0.5, share);
            addAttributeModifier(NeoForgeMod.SWIM_SPEED, BleachMod.id("numb_legs_swim_speed"), -0.5, share);
            addAttributeModifier(Attributes.JUMP_STRENGTH, BleachMod.id("numb_legs_jump"), -0.5, share);
        }
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    /** Whether all four of its limbs are numb. */
    static boolean all(LivingEntity body) {
        return body.hasEffect(ModEffects.NUMB_LEGS) && body.hasEffect(ModEffects.NUMB_ARMS);
    }

    /** Takes the use of a body's arms, or its legs, from now for as long as this wielder can ({@link SpiritArts#lasts}). */
    static void lay(LivingEntity body, boolean arms, LivingEntity from) {
        Holder<MobEffect> limbs = arms ? ModEffects.NUMB_ARMS : ModEffects.NUMB_LEGS;
        boolean had = body.hasEffect(limbs);
        int lasts = SpiritArts.lasts(from, body, BleachConfig.get(BleachConfig.ASHISOGI_JIZO_NUMB_SECONDS));
        // None shorter than what a stronger one left.
        if (lasts > 0 && body.addEffect(new MobEffectInstance(limbs, lasts, 0, false, false, true), from) && !had
                && body instanceof Player cut) {
            cut.displayClientMessage(Component.translatable(arms ? "message.bleach.numb.arms" : "message.bleach.numb.legs")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    /** All its limbs come back to it in this many ticks, no sooner and no later. */
    static void until(LivingEntity body, int ticks) {
        for (Holder<MobEffect> limbs : List.of(ModEffects.NUMB_LEGS, ModEffects.NUMB_ARMS)) {
            body.removeEffect(limbs);
            body.addEffect(new MobEffectInstance(limbs, ticks, 0, false, false, true));
        }
    }

    /** What is numb already stays so as long again; nothing else goes numb. */
    static void renew(LivingEntity body, LivingEntity from) {
        for (boolean arms : List.of(false, true)) {
            if (body.hasEffect(arms ? ModEffects.NUMB_ARMS : ModEffects.NUMB_LEGS)) {
                lay(body, arms, from);
            }
        }
    }
}
