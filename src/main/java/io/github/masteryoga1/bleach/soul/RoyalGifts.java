package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * What the palaces of the Royal Guard do for whoever comes, canon's own gifts to Ichigo and his friends. Tenjirō Kirinji's
 * springs heal: the white one mends the body and draws one ill after another out of it, and the red one draws the spent
 * reiatsu out and fresh into its place. In the thick air about Ichibē Hyōsube's dojo all training counts for more.
 */
public final class RoyalGifts {
    /** How often a soul in a spring is looked at, and the share of its reiryoku the red one gives it each time. */
    private static final int CHECK_TICKS = 10;
    private static final float FRESH = 0.04F;
    /** Regeneration III, for as long as {@link HotSpring}'s, and for the same reason. */
    private static final int MENDS = 2;

    private RoyalGifts() {
    }

    /** A living soul's tick in the palace. */
    static void tick(ServerPlayer soul) {
        if (soul.tickCount % CHECK_TICKS == 0 && !soul.isSpectator() && soul.isInWater()) {
            BlockPos at = soul.blockPosition();
            if (ReiokyuPlan.WHITE_SPRING.wets(at)) {
                mend(soul);
            } else if (ReiokyuPlan.BLOOD_SPRING.wets(at)) {
                refresh(soul);
            }
        }
    }

    private static void mend(ServerPlayer soul) {
        MobEffectInstance held = soul.getEffect(MobEffects.REGENERATION);
        if (held == null || held.getAmplifier() < MENDS || held.endsWithin(CHECK_TICKS)) {
            soul.addEffect(new MobEffectInstance(MobEffects.REGENERATION, HotSpring.EFFECT_TICKS, MENDS, true, false, true));
        }
        SoulData data = SoulLogic.get(soul);
        boolean drawn = soul.getActiveEffects().stream().filter(ill -> ill.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .findFirst().map(ill -> soul.removeEffect(ill.getEffect())).orElse(false);
        if (!drawn && data.quincy().poison() > 0.0F) {
            data.setQuincy(data.quincy().withPoison(0.0F));
            drawn = true;
        }
        if (drawn) {
            bubble(soul);
        }
    }

    /** It fills whatever keeps the soul's own from coming back, a release too. */
    private static void refresh(ServerPlayer soul) {
        SoulData data = SoulLogic.get(soul);
        if (data.reiryoku() < data.maxReiryoku()) {
            data.setReiryoku(Math.min(data.maxReiryoku(), data.reiryoku() + data.maxReiryoku() * FRESH));
            if (data.reiryoku() >= data.maxReiryoku()) {
                bubble(soul);
            }
        }
    }

    private static void bubble(ServerPlayer soul) {
        soul.serverLevel().sendParticles(ParticleTypes.CLOUD, soul.getX(), soul.getY() + 1.0, soul.getZ(), 12, 0.4, 0.3, 0.4, 0.03);
        soul.level().playSound(null, soul.getX(), soul.getY(), soul.getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** What this much training comes to where this one trains: more in the thick air about the dojo, as ever elsewhere. */
    public static int lesson(LivingEntity trainee, int points) {
        return points > 0 && trainee.level().dimension() == BleachWorlds.REIOKYU && ReiokyuPlan.thick(trainee.blockPosition())
                ? (int) Math.round(points * BleachConfig.get(BleachConfig.DOJO_TRAINING)) : points;
    }
}
