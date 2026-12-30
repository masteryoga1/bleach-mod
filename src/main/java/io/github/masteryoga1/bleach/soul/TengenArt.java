package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Myoo;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What Kokujō Tengen Myō'ō's wielder learns to do with it. Nigiri Tsubushi, the crushing grip: the giant's hand shuts on whom
 * he looks at, lifts them as high as itself and beats the ground with them. Dangai Jōe, the armour cut away: for a while the
 * giant fights bare, twice as fast and harder, and no wound of its is his; and then he has nothing left.
 */
record TengenArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt GRIP = new TengenArt("nigiri_tsubushi", 0.2, 45), BARE = new TengenArt("dangai_joe", 0.45, 240);
    /** The grip: from how far off, and after how many ticks the hand is shut, is up, beats the ground, and is back. */
    private static final double REACH = 14.0;
    static final int SHUTS = 10, UP = 26, DOWN = 32;
    /** How far before him it holds them, how high it lifts them, and how near to them others share in the blow. */
    private static final double BEFORE = 6.0, HIGH = 7.0, BESIDE = 3.0;
    /** How fast it moves them at most, in blocks a tick; and at what distance it has lost them. */
    private static final double MOVES = 0.9, LOST = 24.0;
    /** What the shutting of the hand does, and the blow to those beside, as shares of the blow itself. */
    private static final double SQUEEZE = 1.0 / 3.0, SPLASH = 0.5;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return Tengen.giant(data) == null || this == GRIP && BankaiArts.lookedAt(wielder, REACH) == null
                ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == GRIP) {
            data.cast = new Grip(BankaiArts.lookedAt(wielder, REACH), now);
            Tengen.giant(data).strike(Myoo.Blow.GRIP);
            return;
        }
        Tengen.bares(data, now + BleachConfig.get(BleachConfig.BANKAI_DANGAI_JOE_SECONDS) * 20L);
        Vec3 at = Tengen.giant(data).position();
        SpiritSenses.particles(level, ParticleTypes.LARGE_SMOKE, at.x, at.y + 6.0, at.z, 120, 2.0, 4.0, 2.0, 0.05);
        SpiritSenses.particles(level, ParticleTypes.LAVA, at.x, at.y + 6.0, at.z, 60, 2.0, 4.0, 2.0, 0.0);
        SpiritSenses.play(wielder, SoundEvents.ANVIL_DESTROY, SoundSource.PLAYERS, 1.6F, 0.5F, false);
        SpiritSenses.play(wielder, SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 2.0F, 0.4F, false);
    }

    /** Whom the giant's hand is after, or has. */
    private record Grip(LivingEntity foe, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long gone = now - from;
            Myoo giant = Tengen.giant(data);
            if (giant == null || !foe.isAlive() || foe.level() != level || foe.distanceTo(wielder) > LOST) {
                Cloud.end(data, now, 0);
                return;
            }
            if (gone < SHUTS) {
                return;
            }
            double share = BleachConfig.get(BleachConfig.BANKAI_NIGIRI_TSUBUSHI_SHARE);
            if (gone == SHUTS) {
                if (!BankaiArts.strikeBeside(level, wielder, foe, Tenken.KIND, foe.position(), harm(data, SQUEEZE * share))) {
                    Cloud.end(data, now, 0); // Whom it cannot hurt, it cannot have either.
                    return;
                }
                SpiritSenses.play(foe, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.6F, 0.5F, false);
            }
            if (gone < UP) {
                double high = Mth.lerp((gone - SHUTS) / (double) (UP - SHUTS), 0.5, HIGH);
                Vec3 way = wielder.position().add(Vec3.directionFromRotation(0.0F, giant.getYRot()).scale(BEFORE))
                        .add(0.0, high, 0.0).subtract(foe.position());
                Kazeshini.pull(foe, way.length() < MOVES ? way : way.normalize().scale(MOVES));
                foe.fallDistance = 0.0F;
            } else if (gone < DOWN) {
                Kazeshini.pull(foe, new Vec3(0.0, -HIGH / (DOWN - UP), 0.0));
                foe.fallDistance = 0.0F;
            } else {
                Cloud.end(data, now, 0);
                beats(level, wielder, data, share);
            }
        }

        private void beats(ServerLevel level, Player wielder, SoulData data, double share) {
            Vec3 at = foe.position();
            // From under them, so that no shield is in the way of the ground.
            BankaiArts.strikeBeside(level, wielder, foe, Tenken.KIND, at, harm(data, share));
            for (LivingEntity each : BankaiArts.within(level, wielder, at.add(0.0, 0.5, 0.0), BESIDE)) {
                if (each != foe && BankaiArts.strikeBeside(level, wielder, each, Tenken.KIND, at, harm(data, SPLASH * share))) {
                    each.knockback(0.6, at.x - each.getX(), at.z - each.getZ());
                }
            }
            SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 6, 1.2, 0.3, 1.2, 0.0);
            SpiritSenses.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.2, at.z, 16, 1.4, 0.1, 1.4, 0.04);
            SpiritSenses.play(foe, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6F, 0.5F, false);
        }

        private static float harm(SoulData data, double share) {
            return ZanpakutoLogic.artDamage(data, share, true);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
