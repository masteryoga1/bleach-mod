package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.IceDragon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Hyōrinmaru's cold: the blows of his released blade lay {@link RimeEffect coats of rime}, and what the Technique key gathers
 * goes out as his {@link IceDragon dragon}. That has a wait of its own, as it is by a Getsuga Tenshō's that a masked soul's
 * Hollow reckons ({@link VisoredLogic#takeoverChance}): a mask makes the dragon stronger, and the Hollow is not called.
 */
public final class Hyorinmaru implements SpiritArt {
    static final SpiritArt ART = new Hyorinmaru();
    /** The share of a swing past which vanilla has it sweep: hurried blows, which land more often, lay nothing. */
    private static final float FULL_SWING = 0.9F;
    /** What a tap costs, of maximum reiryoku, and does, of a Getsuga Tenshō's base; and the charge that lays two coats. */
    private static final float LEAST_COST = 0.08F, LEAST_SHARE = 0.6F, COLDEST = 0.9F;

    private Hyorinmaru() {
    }

    /** A blow of his that did harm lays a coat, if swung in full, and so on each body that its sweep takes along. */
    static void struck(Player wielder, LivingEntity target) {
        if (target.isAlive() && wielder.getAttackStrengthScale(0.5F) > FULL_SWING) {
            RimeEffect.lay(target, 1, wielder);
        }
    }

    /** What a dragon of this charge costs: as a Getsuga Tenshō of it, but never less than its own least. */
    private static float cost(SoulData data, float charge) {
        return Math.max(LEAST_COST * data.maxReiryoku(), ZanpakutoLogic.getsugaCost(data, charge));
    }

    @Override
    public boolean affords(SoulData data) {
        return data.reiryoku() - cost(data, 0.0F) >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public void loose(Player wielder, SoulData data, float charge, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(data, charge)));
        data.artReadyAt = now + BleachConfig.get(BleachConfig.HYORINMARU_DRAGON_WAIT_TICKS);
        wielder.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(wielder, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.6F, 1.7F, false);
        IceDragon.loose((ServerLevel) wielder.level(), wielder, wielder.getEyePosition().subtract(0.0, 0.4, 0.0),
                wielder.getLookAngle(), harm(wielder, data, charge), charge >= COLDEST ? 2 : 1);
    }

    /** What a dragon loosed by this soul here at this charge does to whom it meets: less in the heat of the Nether. */
    public static float harm(Player wielder, SoulData data, float charge) {
        double share = Mth.lerp(charge, LEAST_SHARE, BleachConfig.get(BleachConfig.HYORINMARU_DRAGON_SHARE));
        double heat = RimeEffect.inTheHeat(wielder) ? BleachConfig.get(BleachConfig.HYORINMARU_HEAT_SHARE) : 1.0;
        return ZanpakutoLogic.artDamage(data, share * heat, BankaiForms.inBankai(wielder, data));
    }
}
