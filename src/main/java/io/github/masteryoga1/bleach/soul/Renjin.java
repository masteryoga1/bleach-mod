package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.LongBlade;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Butō: Renjin, the first art of Kamishini no Yari: the hilt held to the chest, the blade goes out and home again too fast to
 * be seen, one thrust after another, each at once at its full length and each where he looks as it goes.
 */
final class Renjin implements BankaiArt {
    static final BankaiArt ART = new Renjin();
    /** The thrusts, and the ticks from the call to the first, and from one to the next. */
    static final int THRUSTS = 5, EVERY = 4;

    private Renjin() {
    }

    @Override
    public String id() {
        return "buto_renjin";
    }

    @Override
    public double cost() {
        return 0.18;
    }

    @Override
    public int waitSeconds() {
        return 20;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = new Thrusts(now);
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.4F, false);
    }

    /** The thrusts still to come since this game time. */
    private record Thrusts(long since) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long age = now - since;
            if (age <= 0 || age % EVERY != 0) {
                return;
            }
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
            CeroBeam.Shot shot = Shinso.thrust(level, wielder, data, from, wielder.getLookAngle(),
                    BleachConfig.get(BleachConfig.SHINSO_BANKAI_REACH), BleachConfig.get(BleachConfig.BANKAI_BUTO_RENJIN_SHARE),
                    0.0F, body -> false);
            shot.struck().forEach(body -> body.invulnerableTime = 0); // The next must hurt as much as this one.
            Korose.leave(wielder, data, shot.struck(), now);
            // It is the soul's no longer as soon as it is out, so it draws back at once.
            LongBlade.out(level, wielder, shot.to());
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 1.8F, false);
            if (age >= THRUSTS * EVERY) {
                Cloud.end(data, now, 0);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
