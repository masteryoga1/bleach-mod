package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The two arts of Enma Kōrogi, both for whoever is in its dome, and with nobody in it neither comes. Mumyō, "without light":
 * three cuts out of the dark for each of them, each from behind, and nobody is the wiser for them. Tsui no Ne, "the last
 * tone": the dome hums, and then rings, once, as one bell; it breaks with that, and whoever was in it lies where he was.
 */
record EnmaArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt CUTS = new EnmaArt("mumyo", 0.2, 45), TONE = new EnmaArt("tsui_no_ne", 0.4, 180);
    /** When the first of the cuts comes, how long after it the next, and how many there are. */
    static final int FIRST = 6, NEXT = 8, TIMES = 3;
    /** How long the dome hums before it rings. */
    static final int HUMS = 30;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return Enma.in(data).isEmpty() ? ShikaiEvents.Result.NOBODY_IN : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == CUTS) {
            data.cast = new Cuts(now);
            return;
        }
        data.cast = new Tone(now);
        SpiritSenses.play(wielder, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 3.0F, 0.6F, false);
    }

    private record Cuts(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from - FIRST;
            if (into < 0L || into % NEXT != 0L) {
                return;
            }
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_MUMYO_SHARE), true);
            for (LivingEntity each : Enma.in(data)) {
                Vec3 at = each.getBoundingBox().getCenter(), behind = at.subtract(Vec3.directionFromRotation(0.0F, each.getYRot()));
                BankaiArts.strikeBeside(level, wielder, each, Suzumushi.KIND, behind, harm);
                SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0.0);
                SpiritSenses.play(each, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 0.8F, false);
            }
            if (into >= (TIMES - 1) * NEXT) {
                Cloud.end(data, now, 0);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The dome hums for as long as this lasts. */
    record Tone(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now - from < HUMS) {
                return;
            }
            Cloud.end(data, now, 0);
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_TSUI_NO_NE_SHARE), true);
            double seconds = BleachConfig.get(BleachConfig.SUZUMUSHI_FAINT_SECONDS);
            for (LivingEntity each : Enma.in(data)) {
                // From straight above, so that no shield is in the way of a sound.
                BankaiArts.strikeBeside(level, wielder, each, Suzumushi.KIND,
                        new Vec3(each.getX(), each.getEyeY() + 1.0, each.getZ()), harm);
                if (each.isAlive()) {
                    Suzumushi.faints(wielder, each, seconds);
                }
            }
            SpiritSenses.play(wielder, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4.0F, 0.5F, false);
            SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 3.0F, 0.6F, false);
            Enma.falls(wielder, data, null);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
