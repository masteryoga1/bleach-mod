package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import java.util.HashSet;
import java.util.Set;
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
 * The two arts of Tekken Tachikaze. Sandbag Beat: he is upon his foe, holds him where he is, and gives him twelve blows, left
 * and right, each of which explodes; the last throws him. Danchi: both fists into the ground, and the ground goes off about
 * him in one ring after another.
 */
record TekkenArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt BEAT = new TekkenArt("sandbag_beat", 0.2, 45), RINGS = new TekkenArt("danchi", 0.4, 180);
    /** How far off one may be whom he is upon, how near he goes, and how far off he loses him. */
    private static final double REACH = 7.0, NEAR = 2.0, LOST = 8.5;
    /** When the first of the blows comes, how long after it the next, how many there are, and how long they hold, in seconds. */
    private static final int FIRST = 6, NEXT = 3, BLOWS = 12;
    private static final double HOLDS = 2.2, THROWS = 1.8;
    /** When the ground goes off, how wide each ring of it is, how many there are, two ticks apart, and how hard it throws up. */
    private static final int WINDS = 14, RING = 2, COUNT = 6;
    private static final double UP = 0.9;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return this == BEAT && BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == BEAT) {
            LivingEntity foe = BankaiArts.lookedAt(wielder, REACH);
            data.cast = new Beat(foe, now, SpiritArts.hold(wielder, foe, id, HOLDS, Tachikaze.COLOUR));
        } else {
            data.cast = new Rings(now, new HashSet<>());
        }
        SpiritSenses.play(wielder, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.5F, this == BEAT ? 1.2F : 0.6F, false);
    }

    /** Twelve blows for this body, since this game time, and whether it is he that holds it. */
    private record Beat(LivingEntity foe, long from, boolean holds) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from - FIRST;
            if (!Tekken.reaches(level, wielder, foe, LOST)) {
                Cloud.end(data, now, 0);
                return;
            }
            Vec3 way = foe.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0);
            double gap = way.length() - foe.getBbWidth() / 2.0 - NEAR;
            if (gap > 0.3) { // He is upon him, and stays there.
                wielder.setDeltaMovement(way.normalize().scale(Math.min(1.2, 0.5 * gap)).add(0.0, wielder.getDeltaMovement().y, 0.0));
                wielder.hurtMarked = true;
            }
            if (into < 0L || into % NEXT != 0L) {
                return;
            }
            long blow = into / NEXT;
            wielder.swing(blow % 2L == 0L ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            Tekken.explodes(level, wielder, data, foe, BleachConfig.get(BleachConfig.BANKAI_SANDBAG_BEAT_SHARE), 1.3F + 0.05F * blow);
            if (blow >= BLOWS - 1L) {
                if (holds) {
                    foe.removeEffect(ModEffects.BAKUDO_HELD);
                }
                Kazeshini.pull(foe, way.normalize().scale(THROWS).add(0.0, 0.5, 0.0));
                SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.7F, false);
                Cloud.end(data, now, 0);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The rings about him, since this game time, and whom they have met. */
    private record Rings(long from, Set<LivingEntity> met) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from - WINDS;
            Vec3 at = wielder.position().add(0.0, 0.5, 0.0);
            if (into < 0L) {
                Vec3 in = Vec3.directionFromRotation(0.0F, 40.0F * into);
                SpiritSenses.particles(level, Tachikaze.WIND, at.x + 1.5 * in.x, at.y, at.z + 1.5 * in.z, 3, 0.1, 0.3, 0.1, 0.0);
                return;
            }
            if (into % 2L != 0L) {
                return;
            }
            int ring = (int) into / 2 + 1;
            if (ring == 1) {
                wielder.swing(InteractionHand.MAIN_HAND, true);
                wielder.swing(InteractionHand.OFF_HAND, true);
                SpiritSenses.play(wielder, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 2.0F, 0.6F, false);
            }
            float harm = Tachikaze.harm(wielder, data, BleachConfig.get(BleachConfig.BANKAI_DANCHI_SHARE));
            for (LivingEntity each : BankaiArts.within(level, wielder, at, RING * ring)) {
                if (met.add(each) && BankaiArts.strikeBeside(level, wielder, each, Tachikaze.KIND, at, harm)) {
                    Vec3 away = each.position().subtract(wielder.position()).multiply(1.0, 0.0, 1.0).normalize();
                    Kazeshini.pull(each, away.scale(0.4).add(0.0, UP, 0.0));
                }
            }
            int places = 5 * ring;
            for (int i = 0; i < places; i++) {
                float angle = Mth.TWO_PI * i / places;
                double x = at.x + (RING * ring - 1.0) * Mth.cos(angle), z = at.z + (RING * ring - 1.0) * Mth.sin(angle);
                SpiritSenses.particles(level, ParticleTypes.EXPLOSION, x, at.y, z, 1, 0.2, 0.2, 0.2, 0.0);
                SpiritSenses.particles(level, ParticleTypes.CLOUD, x, at.y, z, 2, 0.3, 0.2, 0.3, 0.1);
            }
            SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 1.2F - 0.1F * ring, false);
            if (ring >= COUNT) {
                Cloud.end(data, now, 0);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
