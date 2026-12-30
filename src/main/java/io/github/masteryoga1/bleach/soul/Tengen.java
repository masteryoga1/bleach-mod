package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Myoo;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Kokujō Tengen Myō'ō, Tenken's Bankai: the whole giant, in armour, stands behind its wielder and swings its sword as he
 * swings his. But the two are one, and what wounds the giant wounds him. The Technique key has it sweep the sword all across
 * before him, or, sneaking, strike with its fist; its last art takes the armour off it ({@link TengenArt}).
 */
public final class Tengen {
    /** How far before him its sword falls and how wide, how far it sweeps, and how far and wide the fist goes. */
    static final double FAR = 13.0, WIDE = 2.4, SWEEPS = 12.0, FIST_FAR = 12.0, FIST_WIDE = 2.0;
    /** What each blow that he does not call for by the key costs, as a share of maximum reiryoku. */
    private static final float COST = 0.01F;
    private static final double DRIVES = 2.2, THROWS = 0.8;
    /** Once its armour has been off: the ticks he is worn out for, and the most he has left, as a share of his maximum. */
    private static final int WORN = 200;
    private static final float LEFT = 0.1F;

    private Tengen() {
    }

    /** What he has behind him while he holds the Bankai, when the blow it is in lands and is over, and until when it is bare. */
    static final class Stance {
        @Nullable
        private Myoo giant;
        private long landsAt = SoulData.NEVER;
        private long overAt = SoulData.NEVER;
        private long bareUntil = SoulData.NEVER;

        private boolean isBare() {
            return bareUntil != SoulData.NEVER;
        }
    }

    /** Whether this giant is his, and he holds the Bankai it belongs to. */
    public static boolean has(Player wielder, Myoo giant) {
        SoulData data = SoulLogic.get(wielder);
        return data.stance != null && data.stance.giant == giant && BankaiForms.followed(wielder, data);
    }

    /** One tick of a soul that may hold the Bankai: the giant goes where he goes, and strikes as he strikes. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        Stance stance = data.stance;
        if (stance != null && stance.isBare() && (now >= stance.bareUntil || !data.isBankaiActive())) {
            stance.bareUntil = SoulData.NEVER;
            wearsOut(wielder, data);
        }
        if (!BankaiForms.followed(wielder, data)) {
            data.stance = data.isBankaiActive() ? stance : null; // The giant goes by itself.
            return;
        }
        if (stance == null) {
            data.stance = stance = new Stance();
        }
        if (stance.giant == null || stance.giant.isRemoved() || stance.giant.level() != level) {
            stance.giant = Myoo.whole(level, wielder);
            SpiritSenses.play(wielder, SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.6F, 0.5F, false);
        }
        Myoo giant = stance.giant;
        giant.wear(stance.isBare());
        giant.stand(wielder);
        if (data.cast != null) {
            stance.landsAt = SoulData.NEVER; // What he has called takes the place of the blow it was in.
            return;
        }
        // Once a blow, and as it began: its armour may come off or on in the middle of one.
        if (stance.landsAt != SoulData.NEVER && now >= stance.landsAt) {
            stance.landsAt = SoulData.NEVER;
            falls(level, wielder, data, giant);
        } else if (now >= stance.overAt && Tenken.swings(wielder)
                && data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE) {
            data.setReiryoku(data.reiryoku() - COST * data.maxReiryoku());
            giant.strike(Myoo.Blow.SWORD);
            stance.landsAt = now + giant.lands();
            stance.overAt = now + giant.blowTicks();
        }
    }

    private static float harm(SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share, true)
                * (data.stance.isBare() ? (float) BleachConfig.get(BleachConfig.BANKAI_DANGAI_JOE_FACTOR) : 1.0F);
    }

    /** Its sword comes down along the line it faces. */
    private static void falls(ServerLevel level, Player wielder, SoulData data, Myoo giant) {
        Vec3 way = Vec3.directionFromRotation(giant.getXRot(), giant.getYRot()), hand = Hozukimaru.hand(wielder);
        float harm = harm(data, BleachConfig.get(BleachConfig.TENKEN_GIANT_SHARE));
        for (LivingEntity each : Tenken.along(level, wielder, hand, way, FAR, WIDE)) {
            BankaiArts.strikeBeside(level, wielder, each, Tenken.KIND, hand, harm);
        }
        Tenken.shakes(level, wielder, hand, way, FAR);
    }

    /** The key in Bankai: the sword all across, or the fist. */
    static void press(Player wielder, SoulData data, boolean fist, long now) {
        if (data.stance != null && data.stance.giant != null) {
            Myoo giant = data.stance.giant;
            giant.strike(fist ? Myoo.Blow.FIST : Myoo.Blow.SWEEP);
            data.cast = new Called(fist, now + giant.lands(), now + giant.blowTicks());
            wielder.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    private record Called(boolean fist, long landsAt, long overAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Myoo giant = data.stance == null ? null : data.stance.giant;
            if (giant == null || now >= overAt) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.TENKEN_WAIT_TICKS));
            } else if (now == landsAt) {
                lands(level, wielder, data, giant);
            }
        }

        private void lands(ServerLevel level, Player wielder, SoulData data, Myoo giant) {
            Vec3 way = Vec3.directionFromRotation(fist ? giant.getXRot() : 0.0F, giant.getYRot()), hand = Hozukimaru.hand(wielder);
            float harm = harm(data, BleachConfig.get(fist ? BleachConfig.TENKEN_GIANT_FIST_SHARE : BleachConfig.TENKEN_SWEEP_SHARE));
            List<LivingEntity> met = fist ? Tenken.along(level, wielder, hand, way, FIST_FAR, FIST_WIDE)
                    : BankaiArts.within(level, wielder, hand, SWEEPS).stream()
                    .filter(each -> each.position().subtract(wielder.position()).dot(way) > -0.5).toList();
            for (LivingEntity each : met) {
                if (BankaiArts.strikeBeside(level, wielder, each, Tenken.KIND, hand, harm)) {
                    Vec3 off = fist ? way : each.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0).normalize();
                    Kazeshini.pull(each, new Vec3(off.x, Math.max(off.y, 0.0) + 0.25, off.z).scale(fist ? DRIVES : THROWS));
                }
            }
            for (int turn = fist ? 0 : -60; turn <= (fist ? 0 : 60); turn += 40) {
                Tenken.shakes(level, wielder, hand, Vec3.directionFromRotation(giant.getXRot() * (fist ? 1.0F : 0.0F),
                        giant.getYRot() + turn), SWEEPS);
            }
        }

        /** The fist's wait ran from the call. */
        @Override
        public boolean rests() {
            return !fist;
        }
    }

    // ---- The two are one ----

    /** A blow on the giant: he bears a share of it himself, but for his own, and while it is bare. True if he was hurt. */
    public static boolean shares(Player wielder, DamageSource source, float amount) {
        SoulData data = SoulLogic.get(wielder);
        return data.stance != null && !data.stance.isBare() && source.getEntity() instanceof LivingEntity striker
                && striker != wielder && CeroBeam.mayStrike(wielder, striker)
                && wielder.hurt(source, amount * (float) BleachConfig.get(BleachConfig.TENKEN_SHARED_WOUND));
    }

    // ---- Dangai Jōe ----

    /** The giant's armour is off for so long. */
    static void bares(SoulData data, long until) {
        data.stance.bareUntil = until;
    }

    /** The giant he may have an art of his Bankai begin with, or null. */
    @Nullable
    static Myoo giant(SoulData data) {
        return data.stance == null ? null : data.stance.giant;
    }

    /** He goes while it is bare: he pays for it now, as nothing of it is saved. */
    static void leaves(Player wielder, SoulData data) {
        if (data.stance != null && data.stance.isBare()) {
            data.stance.bareUntil = SoulData.NEVER;
            wearsOut(wielder, data);
        }
    }

    private static void wearsOut(Player wielder, SoulData data) {
        data.setReiryoku(Math.min(data.reiryoku(), LEFT * data.maxReiryoku()));
        wielder.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WORN, 1));
        wielder.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WORN, 1));
        ShikaiEvents.tell(wielder, "message.bleach.tengen.spent");
        SpiritSenses.play(wielder, SoundEvents.RAVAGER_STUNNED, SoundSource.PLAYERS, 1.4F, 0.6F, false);
    }
}
