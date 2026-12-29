package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.EffectCure;

/**
 * The fear Äs Nödt's thorns and eyes put into a creature, one step a level: each takes 8% of its pace and of its blow. All
 * of it lasts from the last step. At {@link #MOST} the heart stops for a beat, which harms as nothing else of his does, and
 * the fear is spent. A blow landed on him takes one step off ({@link #brave}); who holds Hakka no Togame, as near to death
 * as a soul can go, is not afraid ({@link #dreads}).
 */
public final class FearEffect extends MobEffect {
    public static final int MOST = 5, LASTS = 240;
    /** What a heart that stops is harmed by, of all the health it has at its best, and at least. */
    private static final float STOPS_SHARE = 0.4F, STOPS_LEAST = 8.0F;

    public FearEffect() {
        super(MobEffectCategory.HARMFUL, 0x3C1E50);
        AttributeModifier.Operation share = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(Attributes.MOVEMENT_SPEED, BleachMod.id("fear_speed"), -0.08, share);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, BleachMod.id("fear_blow"), -0.08, share);
    }

    /** No sickness: neither milk nor a totem lifts it. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    /** A dark purple stain spreads on the body, for all to see. */
    @Override
    public boolean applyEffectTick(LivingEntity creature, int amplifier) {
        if (creature.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, creature.getX(), creature.getY(0.6), creature.getZ(), amplifier + 1,
                    0.3 * creature.getBbWidth(), 0.25 * creature.getBbHeight(), 0.3 * creature.getBbWidth(), 0.0);
        }
        return true;
    }

    /** How afraid it is, from 0 to 4. On a client, as the server last told it. */
    public static int of(LivingEntity creature) {
        MobEffectInstance on = creature.getEffect(ModEffects.FEAR);
        return on == null ? 0 : Math.min(MOST, on.getAmplifier() + 1);
    }

    /** Whether this one can be made afraid at all. */
    public static boolean dreads(LivingEntity creature) {
        return !(creature instanceof Player player && (player.isCreative() || player.isSpectator()
                || SoulLogic.hasSoul(player) && BankaiForms.whiteOut(player, SoulLogic.get(player))));
    }

    /**
     * One step more, by this harm's giver. With the last its heart stops, and it is not afraid any more, if it lives.
     * Returns how afraid it is then.
     */
    public static int lay(LivingEntity creature, DamageSource stops) {
        if (!creature.isAlive() || !dreads(creature)) {
            return 0;
        }
        int now = of(creature) + 1;
        if (now < MOST) {
            set(creature, now);
            tell(creature, "message.bleach.fear", now, MOST);
            return now;
        }
        creature.removeEffect(ModEffects.FEAR);
        creature.invulnerableTime = 0;
        creature.playSound(ModSounds.FEAR_STOPS.get(), 1.5F, 0.6F);
        tell(creature, "message.bleach.fear.stops");
        creature.hurt(stops, Math.max(STOPS_LEAST, creature.getMaxHealth() * STOPS_SHARE));
        return 0;
    }

    /** One step off, for a blow landed on him who laid it. */
    public static void brave(LivingEntity creature) {
        int had = of(creature);
        if (had > 0) {
            creature.removeEffect(ModEffects.FEAR);
            if (had > 1) {
                set(creature, had - 1);
            }
            tell(creature, had > 1 ? "message.bleach.fear.braved" : "message.bleach.fear.gone", had - 1, MOST);
        }
    }

    private static void set(LivingEntity creature, int steps) {
        creature.forceAddEffect(new MobEffectInstance(ModEffects.FEAR, LASTS, steps - 1, false, false, true), null);
    }

    private static void tell(LivingEntity creature, String key, Object... with) {
        if (creature instanceof Player player) {
            player.displayClientMessage(Component.translatable(key, with).withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }
}
