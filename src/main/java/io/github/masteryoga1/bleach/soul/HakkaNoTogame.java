package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The two arts of a mastered Hakka no Togame. The first is the white-out its call begins with, called again. The last is
 * Zettai Reido, absolute zero: for four seconds her own body is so cold that all who are near it freeze, wave upon wave, and
 * then it thaws for twice as long as after a white-out.
 */
final class HakkaNoTogame {
    /** The white-out once more, just as it comes with the call ({@link Dances.WhiteOut}), with the thaw after it. */
    static final BankaiArt WHITE_OUT = new Art("hakka_no_togame", 0.25, 30) {
        @Override
        public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
            Dances.whiteOut(level, wielder, data);
        }
    };
    static final BankaiArt ZETTAI_REIDO = new Art("zettai_reido", 0.35, 90) {
        @Override
        public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
            data.cast = new Zero(now);
            SpiritSenses.play(wielder, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.5F, 0.5F, false);
        }
    };
    /** Ticks the cold lasts, and from one wave to the next, the last as it ends; and how far from her middle each goes. */
    static final int LASTS = 80, EVERY = 20;
    static final double RADIUS = 3.5;

    private HakkaNoTogame() {
    }

    /** Neither while she thaws from what the other did. */
    private abstract static class Art implements BankaiArt {
        private final String id;
        private final double cost;
        private final int wait;

        private Art(String id, double cost, int wait) {
            this.id = id;
            this.cost = cost;
            this.wait = wait;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public double cost() {
            return cost;
        }

        @Override
        public int waitSeconds() {
            return wait;
        }

        @Override
        @Nullable
        public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
            return wielder.level().getGameTime() < data.thawsAt ? ShikaiEvents.Result.RESTING : null;
        }
    }

    /** Her body at absolute zero since this game time. What ends it before its time takes its last wave, and the thaw. */
    record Zero(long since) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long age = now - since;
            Vec3 at = wielder.getBoundingBox().getCenter();
            SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 6, RADIUS * 0.4, 0.8, RADIUS * 0.4, 0.0);
            if (age > 0 && age % EVERY == 0) {
                float harm = Hyorinmaru.harmOf(wielder, data, BleachConfig.get(BleachConfig.BANKAI_ZETTAI_REIDO_SHARE));
                BankaiArts.within(level, wielder, at, RADIUS)
                        .forEach(each -> Dances.freeze(level, wielder, each, each.position(), harm, 3));
                SpiritSenses.particles(level, ParticleTypes.CLOUD, at.x, at.y, at.z, 60, RADIUS * 0.5, 0.5, RADIUS * 0.5, 0.0);
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.4F, false);
            }
            if (age >= LASTS) {
                Cloud.end(data, now, 0);
                Dances.thaw(wielder, data, now, 2);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
