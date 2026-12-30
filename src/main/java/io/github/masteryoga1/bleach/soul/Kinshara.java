package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.GoldenWhip;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kinshara, Rōjūrō Ōtoribashi's, a golden whip with a flower at its tip, which is played. The Technique key throws the flower:
 * it takes hold of the first body or wall it meets, and for as long as the key is held the string is tuned; let go, it is
 * struck, and the sound that runs along it bursts out of the flower: Izayoi Bara. Sneaking, he plays an arpeggio on a wire
 * about whoever he looks at, which draws closer with each note. In Bankai the key is {@link Butodan}'s.
 */
public final class Kinshara implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("kinshara"));
    /** The colour of the whip and of its wire. */
    public static final int COLOUR = 0xF2C24A;
    static final SpiritArt ART = new Kinshara();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    static final DustParticleOptions GOLD = new DustParticleOptions(Vec3.fromRGB24(COLOUR).toVector3f(), 1.0F);
    private static final float ROSE_COST = 0.08F, WIRE_COST = 0.09F;
    /** How far the flower goes, in blocks and in blocks a tick, how far from its middle it takes hold, and when it slips off. */
    private static final double LONG = 14.0, FLIES = 1.6, TAKES = 0.9, SLIPS = 22.0;
    /** The ticks in which the string is tuned to its fullest, after which it sounds by itself, and the least it sounds after. */
    private static final int TUNES = 30, SOUNDS = 60, LEAST = 3;
    /** How far the sound bursts, and how hard it throws, away and up. */
    private static final double BURST = 3.5, AWAY = 0.9, UP = 0.35;
    /** When the arpeggio's first note comes, how long after it the next, and how many there are before the last. */
    private static final int FIRST = 5, NEXT = 10, NOTES = 4;
    private static final String WARY = "kinshara";

    private Kinshara() {
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? WIRE_COST : ROSE_COST;
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - cost(wielder) * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public long readyAt(Player wielder, SoulData data) {
        return wielder.isShiftKeyDown() ? data.sneakArtReadyAt : data.artReadyAt;
    }

    @Override
    @Nullable
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        ShikaiEvents.GatherResult wait = SpiritArt.super.waits(wielder, data, now);
        return wait == null && wielder.isShiftKeyDown() && BankaiArts.lookedAt(wielder, LONG) == null
                ? ShikaiEvents.GatherResult.NOBODY : wait;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        if (wielder.isShiftKeyDown()) {
            data.gatherStartedAt = SoulData.NEVER; // It is played by itself.
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.KINSHARA_WIRE_WAIT_SECONDS);
            data.cast = new Wire(BankaiArts.lookedAt(wielder, LONG), now);
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.kinshara.wire"));
            return;
        }
        if (BankaiForms.conducts(wielder, data)) {
            data.gatherStartedAt = SoulData.NEVER;
            Butodan.press(level, wielder, data, now);
            return;
        }
        wielder.swing(InteractionHand.MAIN_HAND, true);
        Vec3 eyes = wielder.getEyePosition(), look = wielder.getLookAngle();
        Vec3 seen = way(level, wielder, eyes, eyes.add(look.scale(LONG))).block().getLocation();
        data.cast = new Rose(hand(wielder), seen.subtract(look.scale(0.2)));
        SpiritSenses.play(wielder, SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1.0F, 0.8F, false);
        plucks(wielder, 0.8F);
    }

    /** Whether this is the whip the soul has out: one that is not runs back to his hand. */
    public static boolean holds(Player wielder, GoldenWhip whip) {
        return SoulLogic.get(wielder).cast instanceof Rose rose && rose.whip == whip;
    }

    private static Vec3 hand(Player wielder) {
        return wielder.getEyePosition().subtract(0.0, 0.4, 0.0);
    }

    private static SpiritClip.Hit way(ServerLevel level, Player wielder, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wielder));
    }

    static float harm(Player wielder, SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share, BankaiForms.inBankai(wielder, data));
    }

    /** One string of it plucked, at this pitch. */
    private static void plucks(LivingEntity at, float pitch) {
        SpiritSenses.play(at, SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.PLAYERS, 1.5F, pitch, false);
    }

    // ---- Izayoi Bara ----

    /** The flower on its way out, and where it has taken hold until it is played. */
    private static final class Rose implements SpiritArt.Cast {
        private final Vec3 goal;
        private Vec3 at;
        /** Game time it took hold, or never yet; whom it holds, if anybody, and where on him. */
        private long heldAt = SoulData.NEVER;
        @Nullable
        private LivingEntity on;
        private Vec3 place = Vec3.ZERO;
        @Nullable
        private GoldenWhip whip;

        private Rose(Vec3 from, Vec3 goal) {
            this.at = from;
            this.goal = goal;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (whip == null) {
                whip = GoldenWhip.out(level, wielder, at);
            }
            if (heldAt == SoulData.NEVER) {
                if (!flies(level, wielder, data, now)) {
                    Cloud.end(data, now, rest());
                    return;
                }
            } else if (on != null && on.isAlive() && on.level() == level) {
                at = on.position().add(place);
            } else {
                on = null; // It stays where he fell.
            }
            if (whip.isRemoved() || whip.level() != level || at.distanceTo(hand(wielder)) > SLIPS) {
                Cloud.end(data, now, rest());
                return;
            }
            whip.setPos(at);
            if (heldAt == SoulData.NEVER) {
                return;
            }
            long tuned = now - heldAt;
            whip.tune(Math.min(1.0F, (float) tuned / TUNES));
            if (tuned >= LEAST && !data.isGathering() || tuned >= SOUNDS) {
                bursts(level, wielder, data, Math.min(1.0, (double) tuned / TUNES));
                Cloud.end(data, now, rest());
            } else if (tuned % 5L == 0L && tuned <= TUNES) {
                plucks(wielder, 0.7F + 0.9F * tuned / TUNES);
            }
        }

        /** One tick of the way out. False if there is nothing more of it. */
        private boolean flies(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 left = goal.subtract(at), to = left.length() <= FLIES ? goal : at.add(left.normalize().scale(FLIES));
            SpiritClip.Hit hit = way(level, wielder, at, to);
            if (hit.negated()) {
                SpiritClip.fizzle(level, hit.block().getLocation(), SoundSource.PLAYERS);
                return false;
            }
            if (DankuWall.shelters(level, at, to, wielder, DankuWall.Art.GETSUGA)) {
                return false;
            }
            boolean stops = hit.block().getType() != HitResult.Type.MISS;
            at = stops ? hit.block().getLocation() : to;
            Vec3 here = at;
            LivingEntity first = BankaiArts.within(level, wielder, here, TAKES).stream()
                    .min(Comparator.comparingDouble(each -> each.distanceToSqr(here))).orElse(null);
            if (first != null) {
                if (!BankaiArts.strike(level, wielder, first, KIND, here, harm(wielder, data,
                        BleachConfig.get(BleachConfig.KINSHARA_FLOWER_SHARE)))) {
                    return false; // It glances off a shield, or off whom nothing hurts.
                }
                on = first;
                // On the side of him that is towards the hand, or nobody would see it.
                Vec3 middle = first.getBoundingBox().getCenter(), hither = hand(wielder).subtract(middle).multiply(1.0, 0.0, 1.0);
                place = middle.subtract(first.position()).add(hither.normalize().scale(first.getBbWidth() / 2.0));
                at = first.position().add(place);
                SpiritSenses.play(first, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8F, 1.6F, false);
            }
            if (first != null || stops || to == goal) {
                heldAt = now;
            }
            return true;
        }

        /** The string is struck, and what it sounds comes out of the flower. */
        private void bursts(ServerLevel level, Player wielder, SoulData data, double tuned) {
            float harm = harm(wielder, data, Mth.lerp(tuned, BleachConfig.get(BleachConfig.KINSHARA_ROSE_SHARE),
                    BleachConfig.get(BleachConfig.KINSHARA_ROSE_FULL_SHARE)));
            for (LivingEntity each : BankaiArts.within(level, wielder, at, BURST)) {
                if (BankaiArts.strikeBeside(level, wielder, each, KIND, at, harm)) {
                    Vec3 away = each.position().subtract(each == on ? wielder.position() : at).multiply(1.0, 0.0, 1.0).normalize();
                    Kazeshini.pull(each, away.scale(AWAY).add(0.0, UP, 0.0));
                }
            }
            SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 4, 1.0, 0.8, 1.0, 0.0);
            SpiritSenses.particles(level, ParticleTypes.NOTE, at.x, at.y, at.z, 16, 1.6, 1.2, 1.6, 1.0);
            SpiritSenses.particles(level, GOLD, at.x, at.y, at.z, 60, 1.4, 1.2, 1.4, 0.0);
            plucks(wielder, 0.5F);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.PLAYERS, 3.0F, 0.5F, false);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 1.5F, false);
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.kinshara.rose"));
        }

        private static int rest() {
            return BleachConfig.get(BleachConfig.KINSHARA_WAIT_TICKS);
        }
    }

    // ---- Arpeggio ----

    /** A wire about one body, since this game time, that draws closer with each note. */
    private record Wire(LivingEntity foe, long from) implements SpiritArt.Cast {
        /** The notes of it, as pitches: a chord broken upwards, and its end. */
        private static final float[] PITCHES = {0.707F, 0.891F, 1.059F, 1.414F, 0.707F};

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from - FIRST;
            if (!foe.isAlive() || foe.level() != level || foe.distanceTo(wielder) > SLIPS || !CeroBeam.mayStrike(wielder, foe)) {
                Cloud.end(data, now, 0);
                return;
            }
            Vec3 at = foe.getBoundingBox().getCenter();
            double wide = foe.getBbWidth() * 0.9 + 0.2, turn = now * 0.7;
            for (int i = 0; i < 3; i++) {
                double angle = turn + i * Math.PI * 2.0 / 3.0;
                SpiritSenses.particles(level, GOLD, at.x + Math.cos(angle) * wide, at.y + Math.sin(turn * 0.6 + i) * foe.getBbHeight() * 0.4,
                        at.z + Math.sin(angle) * wide, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (into < 0L || into % NEXT != 0L) {
                return;
            }
            int note = (int) (into / NEXT);
            if (note == 0) {
                SpiritArts.hold(wielder, foe, WARY, BleachConfig.get(BleachConfig.KINSHARA_WIRE_SECONDS), COLOUR);
            }
            boolean last = note >= NOTES;
            BankaiArts.strikeBeside(level, wielder, foe, KIND, wielder.getEyePosition(), harm(wielder, data,
                    BleachConfig.get(last ? BleachConfig.KINSHARA_WIRE_LAST_SHARE : BleachConfig.KINSHARA_WIRE_SHARE)));
            SpiritSenses.play(foe, SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 2.0F, PITCHES[Math.min(note, NOTES)], false);
            SpiritSenses.particles(level, ParticleTypes.NOTE, at.x, at.y + foe.getBbHeight() * 0.6, at.z, 1, 0.3, 0.2, 0.3, 1.0);
            if (last) {
                SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 3, 0.4, 0.5, 0.4, 0.0);
                SpiritSenses.play(foe, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2F, 0.7F, false);
                Cloud.end(data, now, 0);
            }
        }

        /** Its wait ran from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }
}
