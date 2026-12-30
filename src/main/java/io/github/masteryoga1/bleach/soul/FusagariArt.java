package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The two arts of Sakashima Yokoshima Happō Fusagari, for whoever is in its mist. Tomogui, "eating each other": every creature
 * in there is upon its fellow at one leap, and strikes it with all it has. Rakka, "falling blossom": the flower trembles, and
 * flies apart; its petals cut whoever was in the mist, and leave them in the inverted world.
 */
record FusagariArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt MAUL = new FusagariArt("tomogui", 0.2, 45), FALL = new FusagariArt("rakka", 0.4, 180);
    /** When the creatures leap, and when they strike. */
    static final int LEAPS = 2, STRIKES = 12;
    /** How long the flower trembles. */
    static final int TREMBLES = 24;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        List<LivingEntity> in = Fusagari.in(data);
        if (this == FALL) {
            return in.isEmpty() ? ShikaiEvents.Result.NOBODY_MISTED : null;
        }
        return in.size() < 2 || in.stream().noneMatch(Mob.class::isInstance) ? ShikaiEvents.Result.NO_FELLOWS : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = this == MAUL ? new Maul(now) : new Fall(now);
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 3.0F, this == MAUL ? 1.2F : 0.5F, false);
    }

    /** One creature and whom it takes for its foe. */
    private record Pair(Mob mob, LivingEntity fellow) {
    }

    private static List<Pair> pairs(SoulData data) {
        List<LivingEntity> in = Fusagari.in(data);
        return in.stream().filter(Mob.class::isInstance).map(Mob.class::cast)
                .map(mob -> new Pair(mob, Fusagari.fellow(in, mob))).filter(pair -> pair.fellow != null).toList();
    }

    private record Maul(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (into == LEAPS) {
                pairs(data).forEach(pair -> leaps(pair.mob, pair.fellow));
            }
            if (into < STRIKES) {
                return;
            }
            double share = BleachConfig.get(BleachConfig.BANKAI_TOMOGUI_SHARE);
            // All of them at once: one that falls now has struck as well.
            pairs(data).forEach(pair -> {
                Fusagari.strikes(level, wielder, data, pair.mob, pair.fellow, share);
                Vec3 at = pair.fellow.getBoundingBox().getCenter();
                SpiritSenses.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.4, 0.5, 0.4, 0.3);
            });
            Cloud.end(data, now, 0);
        }

        private static void leaps(Mob mob, LivingEntity fellow) {
            Vec3 way = fellow.position().subtract(mob.position()).multiply(1.0, 0.0, 1.0);
            if (way.lengthSqr() > 1.0 && !BakudoEffect.held(mob)) {
                Vec3 leap = way.scale(Math.min(1.4, 0.18 * way.length()) / way.length());
                mob.setDeltaMovement(leap.x, 0.35, leap.z);
                mob.hasImpulse = true;
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The flower trembles for as long as this lasts. */
    record Fall(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now - from < TREMBLES) {
                return;
            }
            Cloud.end(data, now, 0);
            List<LivingEntity> in = Fusagari.in(data);
            Fusagari.wilts(wielder, data, null);
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_RAKKA_SHARE), true);
            double seconds = BleachConfig.get(BleachConfig.SAKANADE_INVERTED_SECONDS);
            for (LivingEntity each : in) {
                Vec3 at = each.getBoundingBox().getCenter();
                SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.0, at.z, 20, 0.6, 0.6, 0.6, 0.1);
                SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0.0);
                BankaiArts.strikeBeside(level, wielder, each, Sakanade.KIND, at.add(wielder.position().subtract(at).normalize()), harm);
                if (each.isAlive()) {
                    Sakasama.turn(wielder, each, seconds, now);
                }
            }
            SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 3.0F, 0.6F, false);
            SpiritSenses.play(wielder, SoundEvents.CHERRY_LEAVES_BREAK, SoundSource.PLAYERS, 3.0F, 0.6F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
