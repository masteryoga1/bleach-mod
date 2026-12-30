package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Tekken Tachikaze, Tachikaze's Bankai: a knuckle blade for each fist, with all the knife's destruction in it. Every blow swung
 * in full explodes on whom it lands. With the Technique key he keeps his fist where it is, and it goes off again and again for
 * as long as it touches; sneaking, the key is Bakudantsuki still. Its arts are {@link TekkenArt}'s.
 */
final class Tekken {
    /** How near one is for a fist to be laid on him, and how far off it loses him, in blocks from the wielder's eyes. */
    private static final double REACH = 4.5, LOST = 5.5;
    /** How far each explosion goes about the place it is at. */
    private static final double WIDE = 2.0;
    /** The ticks from one explosion of a fist that stays to the next, and those for which it can stay. */
    static final int EACH = 4, STAYS = 60;

    private Tekken() {
    }

    /** A blow of his landed: it explodes, if he swung it in full. */
    static void lands(Player wielder, LivingEntity struck) {
        SoulData data = SoulLogic.get(wielder);
        if (BankaiForms.fisted(wielder, data) && SpiritArts.touches(wielder, struck) && wielder.level() instanceof ServerLevel level) {
            explodes(level, wielder, data, struck, BleachConfig.get(BleachConfig.TACHIKAZE_FIST_SHARE), 1.7F);
        }
    }

    /** An explosion of a fist on this body: this share for it, and half of that for who stands by. */
    static void explodes(ServerLevel level, Player wielder, SoulData data, LivingEntity on, double share, float pitch) {
        Vec3 eyes = wielder.getEyePosition(), middle = on.getBoundingBox().getCenter();
        Vec3 at = middle.add(eyes.subtract(middle).multiply(1.0, 0.0, 1.0).normalize().scale(on.getBbWidth() / 2.0));
        float harm = Tachikaze.harm(wielder, data, share);
        for (LivingEntity each : BankaiArts.within(level, wielder, at, WIDE)) {
            if (each != on) {
                BankaiArts.strikeBeside(level, wielder, each, Tachikaze.KIND, at, harm / 2.0F);
            }
        }
        BankaiArts.strikeBeside(level, wielder, on, Tachikaze.KIND, eyes, harm);
        Tachikaze.blast(level, at, pitch);
    }

    /** Whether there is anybody to lay a fist on. */
    static boolean touchesNobody(Player wielder) {
        return BankaiArts.lookedAt(wielder, REACH) == null;
    }

    /** The Technique key in Bankai, with somebody within reach. */
    static void press(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity foe = BankaiArts.lookedAt(wielder, REACH);
        if (foe != null) {
            wielder.swing(InteractionHand.MAIN_HAND, true);
            data.cast = new Contact(foe, now);
            SpiritSenses.play(wielder, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.2F, 0.9F, false);
        }
    }

    /** Whether he can still strike this body, from no further off than this. */
    static boolean reaches(ServerLevel level, Player wielder, LivingEntity foe, double far) {
        return foe.isAlive() && foe.level() == level && CeroBeam.mayStrike(wielder, foe)
                && foe.getBoundingBox().distanceToSqr(wielder.getEyePosition()) <= far * far;
    }

    /** A fist that stays on this body, since this game time, for as long as the key is held. */
    private record Contact(LivingEntity foe, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (into > STAYS || into > 0L && !data.isGathering() || !reaches(level, wielder, foe, LOST)
                    || !BankaiForms.fisted(wielder, data)) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.TACHIKAZE_CONTACT_WAIT_TICKS));
            } else if (into > 0L && into % EACH == 0L) {
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 2, false, false, false), wielder);
                explodes(level, wielder, data, foe, BleachConfig.get(BleachConfig.TACHIKAZE_CONTACT_SHARE), 1.5F + 0.01F * into);
            }
        }
    }
}
