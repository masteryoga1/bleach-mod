package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.RyumonAxe;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Ryūmon Hōzukimaru: a great blade in either hand and a greater axe on the chain between them, with a dragon for a crest,
 * and no trick to it at all, only strength. It is slow to wake: the dragon fills with red as he strikes and is struck, or as
 * he swings the axe round, and all he strikes with is the harder the redder it is. The crest is kept for as long as the
 * Bankai lasts.
 */
public final class Ryumon {
    /** How far from him the axe goes round on the Technique key, the ticks a round takes, and the rounds of one press. */
    static final double WIDE = 6.0;
    private static final int ROUND = 14, ROUNDS = 3;
    /** How hard it throws a body off. */
    private static final double THROWS = 0.6;
    /** How much of the crest each round fills, whomever it meets; and how much more a wound of his own fills than one he gives. */
    private static final float WAKES = 0.04F, OWN_BLOOD = 2.0F;

    private Ryumon() {
    }

    static void register(IEventBus bus) {
        bus.addListener(Ryumon::onIncomingDamage);
        bus.addListener(Ryumon::onDamaged);
    }

    /** How much harder all he does is for the red in the crest. */
    static float power(SoulData data) {
        return 1.0F + (float) BleachConfig.get(BleachConfig.RYUMON_CREST_BONUS) * data.ryumon;
    }

    /** Fills so much more of the crest, and tells him as it is half red, and red all over. */
    static void wake(Player wielder, SoulData data, float by) {
        float before = data.ryumon;
        data.ryumon = Mth.clamp(before + by, 0.0F, 1.0F);
        boolean full = before < 1.0F && data.ryumon >= 1.0F;
        if (full || before < 0.5F && data.ryumon >= 0.5F) {
            ShikaiEvents.tell(wielder, full ? "message.bleach.ryumon.full" : "message.bleach.ryumon.half");
            SpiritSenses.play(wielder, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, full ? 0.6F : 0.3F, full ? 0.8F : 1.3F,
                    false);
        }
    }

    /** Whether this axe is his, and he holds the Bankai it belongs to. */
    public static boolean has(Player wielder, RyumonAxe axe) {
        SoulData data = SoulLogic.get(wielder);
        return data.axe == axe && BankaiForms.crested(wielder, data);
    }

    /** One tick of a soul that may hold the Bankai: the axe is at his back, or wherever he swings it. */
    static void mind(ServerLevel level, Player wielder, SoulData data, long now) {
        if (!data.isBankaiActive()) {
            data.ryumon = 0.0F;
        }
        if (!BankaiForms.crested(wielder, data)) {
            data.axe = null; // It goes by itself.
            return;
        }
        if (data.axe == null || data.axe.isRemoved() || data.axe.level() != level) {
            data.axe = RyumonAxe.out(level, wielder);
        }
        boolean swung = data.cast instanceof Swung;
        data.axe.show(swung, data.ryumon);
        data.axe.setPos(swung ? ((Swung) data.cast).at(wielder, now) : wielder.position().add(0.0, 1.0, 0.0));
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide() && BakudoEffect.ownBlow(event.getSource())
                && event.getSource().getEntity() instanceof Player wielder && BankaiForms.crested(wielder, SoulLogic.get(wielder))) {
            event.setAmount(event.getAmount() * power(SoulLogic.get(wielder)));
        }
    }

    /** A wound given fills the crest, and one taken twice as much, by what one art of his whole strength would do. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity struck = event.getEntity();
        if (struck.level().isClientSide() || !(event.getNewDamage() > 0.0F)
                || !(event.getSource().getEntity() instanceof LivingEntity striker) || striker == struck) {
            return;
        }
        for (LivingEntity each : new LivingEntity[] {striker, struck}) {
            if (each instanceof Player wielder && CeroBeam.mayStrike(wielder, each == striker ? struck : striker)) {
                SoulData data = SoulLogic.get(wielder);
                if (BankaiForms.crested(wielder, data)) {
                    double whole = BleachConfig.get(BleachConfig.RYUMON_CREST_FILL) * ZanpakutoLogic.artDamage(data, 1.0, true);
                    wake(wielder, data, (float) (event.getNewDamage() / whole) * (each == struck ? OWN_BLOOD : 1.0F));
                }
            }
        }
    }

    /** What has the axe off his back, and where it is then. */
    interface Swung extends SpiritArt.Cast {
        Vec3 at(Player wielder, long now);
    }

    /** So far out from his hands, at this turn from where he faces, in degrees. */
    static Vec3 round(Player wielder, float turn, double far) {
        return Hozukimaru.hand(wielder).add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + turn).scale(far));
    }

    /** All round him, for as long as the key is held: a blow on everybody there at each round. */
    record Whirl(long from) implements Swung {
        /** He swings: the first time as the key goes down, before any tick of this. */
        static void swings(Player wielder) {
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.4F, 0.5F, false);
        }

        @Override
        public Vec3 at(Player wielder, long now) {
            return round(wielder, 90.0F - 360.0F * (now - from) / ROUND, WIDE - 1.0);
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            int gone = (int) (now - from), into = gone % ROUND;
            if (gone >= ROUND * ROUNDS || into == 0 && gone > 0 && !data.isGathering()) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.HOZUKIMARU_WAIT_TICKS));
                return;
            }
            if (into == 0 && gone > 0) {
                swings(wielder);
            } else if (into == ROUND / 2) {
                wake(wielder, data, WAKES);
                sweep(level, wielder, data, WIDE, BleachConfig.get(BleachConfig.RYUMON_WHIRL_SHARE), THROWS);
            }
        }
    }

    /** One blow of it on everybody within so far of him, thrown off so hard. */
    static void sweep(ServerLevel level, Player wielder, SoulData data, double wide, double share, double throwsOff) {
        float harm = ZanpakutoLogic.artDamage(data, share, true) * power(data); // As red as it is before this wounds anybody.
        for (LivingEntity each : BankaiArts.within(level, wielder, Hozukimaru.hand(wielder), wide)) {
            if (BankaiArts.strike(level, wielder, each, Hozukimaru.KIND, Hozukimaru.hand(wielder), harm)) {
                Vec3 to = each.position().subtract(wielder.position());
                each.knockback(throwsOff, -to.x, -to.z);
                SpiritSenses.particles(level, ParticleTypes.CRIT, each.getX(), each.getY(0.6), each.getZ(), 12, 0.3, 0.3, 0.3, 0.3);
            }
        }
        SpiritSenses.play(wielder, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.6F, 0.5F, false);
    }
}
