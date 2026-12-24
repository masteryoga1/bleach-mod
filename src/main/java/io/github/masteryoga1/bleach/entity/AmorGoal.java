package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Zommari's Amor: released, no eye of his open, at a soul he may take ({@link Zommari#mayTake}), one of his great eyes that
 * see it opens, each as likely, for its blade hand if it stands near him then, or else for a leg. He turns with the soul for
 * {@code zommari_amor_wind_up_ticks}, motes running from that eye to the limb, and if his sight has stood to the last tick,
 * and no blow has shut the eye ({@link Zommari#hurt}), the limb is his ({@link Zommari#take}). Public for the tests.
 */
public final class AmorGoal extends WindUpGoal {
    /** How near him, in blocks, a soul's blade hand is taken and not its leg. */
    private static final double NEAR = 6.0;

    private final Zommari zommari;
    /** Whose limb and which, whoever he turns on and however far it goes meanwhile; and by which {@link Zommari#eye}. */
    private Player soul;
    private List<Holder<MobEffect>> limbs;
    private int eye;

    AmorGoal(Zommari zommari) {
        super(zommari, BleachConfig.ZOMMARI_AMOR_SECONDS, BleachConfig.ZOMMARI_AMOR_WIND_UP_TICKS);
        this.zommari = zommari;
    }

    /** From his own eyes, as he has not turned to it yet. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        return BleachConfig.get(BleachConfig.ZOMMARI_AMOR_HOLD_TICKS) > 0 && zommari.eye() == 0
                && target instanceof Player foe && zommari.mayTake(foe, zommari.getEyePosition());
    }

    /** With no eye that sees the soul he shows no pose, and this ends by itself. */
    @Override
    protected void begins() {
        soul = zommari.getTarget() instanceof Player foe ? foe : null;
        // After El Embrión his brow alone, for both limbs, near or far.
        boolean brow = zommari.embrion() == Zommari.SPENT;
        eye = Util.toShuffledList(IntStream.rangeClosed(1, Zommari.Eye.values().length).boxed(), zommari.getRandom()).stream()
                .filter(each -> each > Zommari.Eye.BROW.ordinal() == brow)
                .filter(each -> zommari.mayTake(soul, zommari.eyeSpot(each, 1.0F))).findFirst().orElse(0);
        if (eye > 0) {
            limbs = brow ? List.of(ModEffects.AMOR_LEG, ModEffects.AMOR_ARM)
                    : List.of(zommari.distanceTo(soul) > NEAR ? ModEffects.AMOR_LEG : ModEffects.AMOR_ARM);
            zommari.getEntityData().set(Zommari.DATA_ART, Zommari.AMOR);
            zommari.open(eye);
            zommari.say(zommari.hearers((ServerLevel) zommari.level()), "amor");
            SpiritSenses.play(zommari, ModSounds.ZOMMARI_AMOR_OPENS.get(), zommari.getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && zommari.mayTake(soul, zommari.eyeSpot(eye, 1.0F));
    }

    @Override
    protected void winds(int ticks) {
        relock(soul.position().subtract(zommari.position()));
        if (ticks % 2 == 0) {
            limbs.forEach(limb -> zommari.thread(soul, limb));
        }
    }

    @Override
    protected void loose(Vec3 way) {
        zommari.take(soul, eye, limbs);
    }
}
