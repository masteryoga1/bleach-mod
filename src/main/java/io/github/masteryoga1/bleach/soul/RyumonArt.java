package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What Ryūmon Hōzukimaru's wielder learns to do with it. Tsuki Tsuki no Mai, the lucky dance: he whirls all of it about him
 * so fast that nothing shot comes through, and the dragon wakes. Ryūmon Kaika, the crest in bloom: only with the dragon red
 * all over, the axe comes down on everybody before him with all of it, and the crest is grey again.
 */
record RyumonArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt DANCE = new RyumonArt("tsuki_tsuki_no_mai", 0.15, 40),
            BLOOM = new RyumonArt("ryumon_kaika", 0.4, 150);
    /** The dance: its ticks, those between two of its cuts, how wide it goes, and how much of the crest it fills in all. */
    static final int DANCES = 60;
    private static final int CUTS_EACH = 12;
    private static final double DANCE_WIDE = 4.0;
    private static final float WAKES = 0.5F;
    /**
     * The bloom: the ticks the axe is on its way up, and those it lies where it fell, how far before him it breaks the ground,
     * and how far to either side of his look.
     */
    static final int RISES = 20, LIES = 10;
    static final double FAR = 10.0;
    private static final float ASIDE = 35.0F;
    private static final double THROWS = 1.4;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return this == BLOOM && data.ryumon < 1.0F ? ShikaiEvents.Result.NO_CREST : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = this == BLOOM ? new Bloom(now) : new Dance(now);
        SpiritSenses.play(wielder, this == BLOOM ? SoundEvents.ENDER_DRAGON_GROWL : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.2F, this == BLOOM ? 0.6F : 0.7F, false);
    }

    /** The lucky dance. */
    private record Dance(long from) implements Ryumon.Swung {
        @Override
        public Vec3 at(Player wielder, long now) {
            return Ryumon.round(wielder, -45.0F * (now - from), DANCE_WIDE - 1.0);
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long gone = now - from;
            if (gone >= DANCES) {
                Cloud.end(data, now, 0);
                return;
            }
            Katen.throwOff(level, wielder, wielder.position(), DANCE_WIDE);
            if (gone % CUTS_EACH == CUTS_EACH / 2) {
                Ryumon.wake(wielder, data, WAKES * CUTS_EACH / DANCES);
                wielder.swing(InteractionHand.MAIN_HAND, true);
                Ryumon.sweep(level, wielder, data, DANCE_WIDE, BleachConfig.get(BleachConfig.BANKAI_TSUKI_TSUKI_NO_MAI_SHARE), 0.3);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The axe on its way up over him, and down. */
    private record Bloom(long from) implements Ryumon.Swung {
        @Override
        public Vec3 at(Player wielder, long now) {
            float share = (now - from) / (float) RISES;
            return share >= 1.0F ? wielder.position().add(ahead(wielder).scale(FAR / 2.0)).add(0.0, 0.3, 0.0)
                    : Hozukimaru.hand(wielder).add(0.0, 1.0 + 3.0 * share, 0.0);
        }

        private static Vec3 ahead(Player wielder) {
            return Vec3.directionFromRotation(0.0F, wielder.getYRot());
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now - from < RISES) {
                Vec3 at = at(wielder, now);
                SpiritSenses.particles(level, ParticleTypes.CRIMSON_SPORE, at.x, at.y, at.z, 12, 0.6, 0.6, 0.6, 0.0);
                return;
            }
            if (now - from > RISES) {
                if (now - from >= RISES + LIES) {
                    Cloud.end(data, now, 0);
                }
                return;
            }
            Vec3 hand = Hozukimaru.hand(wielder), ahead = ahead(wielder);
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_RYUMON_KAIKA_SHARE), true);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            for (LivingEntity each : BankaiArts.within(level, wielder, hand, FAR)) {
                Vec3 to = each.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0);
                if ((to.length() < 1.5 || to.normalize().dot(ahead) >= Mth.cos(ASIDE * Mth.DEG_TO_RAD))
                        && BankaiArts.strike(level, wielder, each, Hozukimaru.KIND, hand, harm)) {
                    each.knockback(THROWS, -to.x, -to.z);
                }
            }
            data.ryumon = 0.0F; // What this wounds wakes nothing.
            for (int i = 1; i <= FAR; i++) {
                Vec3 at = wielder.position().add(ahead.scale(i));
                SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y + 0.4, at.z, 1 + i / 4, i * 0.2, 0.2, i * 0.2, 0.0);
                SpiritSenses.particles(level, ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 3, i * 0.2, 0.1, i * 0.2, 0.0);
            }
            SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4F, 0.6F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
