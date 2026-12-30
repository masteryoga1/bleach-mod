package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.world.phys.Vec3;

/**
 * Tachikaze, Kensei Muguruma's, a combat knife about which the wind turns. The Technique key cuts with it: the wind goes out
 * along a line, through whoever stands there, and half a second later the whole way it went explodes, from the hand outwards.
 * Sneaking, he holds the key for Bakudantsuki: a thrust that is charged first, and bursts on the first thing it meets, worst
 * at arm's length. In Bankai the key without sneaking is {@link Tekken}'s.
 */
public final class Tachikaze implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("tachikaze"));
    /** The colour of its wind. */
    static final int COLOUR = 0xCDBBF2;
    static final SpiritArt ART = new Tachikaze();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /** The thrust goes no further than the first it meets. */
    private static final CeroBeam.Kind THRUST = new CeroBeam.Kind(DAMAGE, true, 1);
    static final DustParticleOptions WIND = new DustParticleOptions(Vec3.fromRGB24(COLOUR).toVector3f(), 0.7F);
    private static final float CUT_COST = 0.07F, THRUST_COST = 0.1F;
    /** How far a cut goes, and how wide it is to either side. */
    private static final double LONG = 12.0;
    private static final float WIDE = 0.6F;
    /** The ticks until its way explodes, how much of it does in one tick, how far that reaches, and how hard it throws. */
    private static final int WAITS = 9;
    private static final double PART = 3.0, REACHES = 2.2, OUT = 0.5, UP = 0.35;
    /** The ticks in which the thrust is charged to the full, those after which it goes by itself, and the least it takes. */
    static final int CHARGES = 30, GOES = 50, LEAST = 3;
    /** How far the thrust goes, how far it bursts, how near arm's length is, and how hard it throws. */
    private static final double THRUSTS = 16.0, BURST = 2.5, ARM = 3.0, DRIVES = 1.5;

    private Tachikaze() {
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? THRUST_COST : CUT_COST;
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
        return wait == null && !wielder.isShiftKeyDown() && BankaiForms.fisted(wielder, data) && Tekken.touchesNobody(wielder)
                ? ShikaiEvents.GatherResult.NOBODY : wait;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        if (!(wielder.level() instanceof ServerLevel level)) {
            return;
        }
        if (wielder.isShiftKeyDown()) {
            data.sneakArtReadyAt = now + 20L * BleachConfig.get(BleachConfig.TACHIKAZE_THRUST_WAIT_SECONDS);
            data.cast = new Bomb(now);
            return;
        }
        if (BankaiForms.fisted(wielder, data)) {
            Tekken.press(level, wielder, data, now);
            return;
        }
        data.gatherStartedAt = SoulData.NEVER; // It is a cut, and over.
        data.artReadyAt = now + BleachConfig.get(BleachConfig.TACHIKAZE_WAIT_TICKS);
        cuts(level, wielder, data, now);
    }

    static float harm(Player wielder, SoulData data, double share) {
        return ZanpakutoLogic.artDamage(data, share, BankaiForms.inBankai(wielder, data));
    }

    // ---- The cut, and what it leaves ----

    private static void cuts(ServerLevel level, Player wielder, SoulData data, long now) {
        wielder.swing(InteractionHand.MAIN_HAND, true);
        Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F);
        CeroBeam.Shot shot = CeroBeam.fire(level, wielder, AaronieroArts.standIn(level, from), from, wielder.getLookAngle(),
                new CeroBeam.Spec(harm(wielder, data, BleachConfig.get(BleachConfig.TACHIKAZE_CUT_SHARE)), LONG, WIDE, 0.0F, 0.0F, 0,
                        0.0F, COLOUR, 1, 0, false), KIND);
        CeroBeam.trace(level, wielder, shot, 0.07F, COLOUR, WAITS + 3);
        Vec3 way = shot.to().subtract(from);
        for (double at = 3.0; at < way.length(); at += 1.5) { // Not in its wielder's eyes.
            Vec3 here = from.add(way.normalize().scale(at));
            SpiritSenses.particles(level, WIND, here.x, here.y, here.z, 3, 0.2, 0.2, 0.2, 0.0);
            SpiritSenses.particles(level, ParticleTypes.SWEEP_ATTACK, here.x, here.y, here.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 1.3F, false);
        SpiritSenses.play(wielder, SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 1.2F, 0.8F, false);
        if (!shot.negated() && way.length() > 0.1) {
            data.cast = new Path(from, way.normalize(), way.length(), new HashSet<>(), now + WAITS);
        }
    }

    /** The way of one cut, which explodes from this game time on; whoever it has met it does not strike again. */
    private record Path(Vec3 from, Vec3 way, double length, Set<LivingEntity> met, long at) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now < at) {
                return;
            }
            double near = PART * (now - at);
            if (near >= length) {
                Cloud.end(data, now, 0);
                return;
            }
            Vec3 here = from.add(way.scale(Math.min(length, near + PART / 2.0)));
            float harm = harm(wielder, data, BleachConfig.get(BleachConfig.TACHIKAZE_BLAST_SHARE));
            for (LivingEntity each : BankaiArts.within(level, wielder, here, REACHES)) {
                if (met.add(each) && BankaiArts.strikeBeside(level, wielder, each, KIND, here, harm)) {
                    Vec3 off = each.getBoundingBox().getCenter().subtract(here);
                    Kazeshini.pull(each, off.subtract(way.scale(off.dot(way))).multiply(1.0, 0.0, 1.0).normalize().scale(OUT)
                            .add(way.x * OUT, UP, way.z * OUT));
                }
            }
            blast(level, here, 1.4F);
        }

        /** Its wait ran from the press. */
        @Override
        public boolean rests() {
            return false;
        }
    }

    /** What an explosion of its wind looks and sounds like. */
    static void blast(ServerLevel level, Vec3 at, float pitch) {
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.4, 0.3, 0.4, 0.0);
        SpiritSenses.particles(level, ParticleTypes.CLOUD, at.x, at.y, at.z, 6, 0.4, 0.4, 0.4, 0.12);
        SpiritSenses.particles(level, WIND, at.x, at.y, at.z, 10, 0.8, 0.6, 0.8, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, pitch, false);
    }

    // ---- Bakudantsuki ----

    /** The thrust, charged since this game time for as long as the key is held. */
    private static final class Bomb implements SpiritArt.Cast {
        private final long from;
        @Nullable
        private CeroBeam orb;

        private Bomb(long from) {
            this.from = from;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (orb == null) {
                orb = CeroBeam.charge(level, wielder, new CeroBeam.Spec(0.0F, 1.0, 0.45F, 0.0F, 0.0F, 0, 0.0F, COLOUR, 2 * GOES, 0,
                        false), THRUST);
            }
            if (orb == null || orb.isRemoved() || orb.level() != level) {
                Cloud.end(data, now, 0);
                return;
            }
            if (into < LEAST || into < GOES && data.isGathering()) {
                if (into % 2L == 0L) { // About the knife, as no wielder sees his own orb.
                    Vec3 look = wielder.getLookAngle();
                    Vec3 at = wielder.getEyePosition().add(look.scale(1.1)).add(look.cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(0.45))
                            .subtract(0.0, 0.3, 0.0);
                    SpiritSenses.particles(level, into >= CHARGES ? ParticleTypes.END_ROD : WIND, at.x, at.y, at.z, 1, 0.08, 0.08, 0.08, 0.0);
                }
                if (into % 6L == 0L) {
                    SpiritSenses.play(wielder, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 0.8F,
                            0.8F + 0.8F * Math.min(1.0F, (float) into / CHARGES), false);
                }
                return;
            }
            Cloud.end(data, now, 0);
            thrusts(level, wielder, data, Math.min(1.0, (double) into / CHARGES));
        }

        @Override
        public void ended() {
            if (orb != null) {
                orb.discard();
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    private static void thrusts(ServerLevel level, Player wielder, SoulData data, double charge) {
        wielder.swing(InteractionHand.MAIN_HAND, true);
        double share = Mth.lerp(charge, BleachConfig.get(BleachConfig.TACHIKAZE_THRUST_SHARE),
                BleachConfig.get(BleachConfig.TACHIKAZE_THRUST_FULL_SHARE));
        if (BankaiArts.lookedAt(wielder, ARM) != null) {
            share *= BleachConfig.get(BleachConfig.TACHIKAZE_ARMS_LENGTH);
        }
        float harm = harm(wielder, data, share);
        Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F), look = wielder.getLookAngle();
        CeroBeam.Shot shot = CeroBeam.fire(level, wielder, AaronieroArts.standIn(level, from), from, look,
                new CeroBeam.Spec(harm, THRUSTS, 0.4F, 0.0F, 0.0F, 0, 0.0F, COLOUR, 1, 0, false), THRUST);
        CeroBeam.trace(level, wielder, shot, 0.25F + 0.25F * (float) charge, COLOUR, 10);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.tachikaze.thrust"));
        SpiritSenses.play(wielder, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 2.0F, 0.7F, false);
        if (shot.negated()) {
            return;
        }
        List<LivingEntity> thrown = new ArrayList<>(shot.struck());
        for (LivingEntity each : BankaiArts.within(level, wielder, shot.to(), BURST)) {
            if (!shot.struck().contains(each) && each != shot.shielded()
                    && BankaiArts.strikeBeside(level, wielder, each, KIND, shot.to(), harm)) {
                thrown.add(each);
            }
        }
        Vec3 away = look.multiply(1.0, 0.0, 1.0).normalize().scale(DRIVES * (0.5 + 0.5 * charge));
        thrown.forEach(each -> Kazeshini.pull(each, away.add(0.0, UP, 0.0)));
        blast(level, shot.to(), 0.8F);
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION_EMITTER, shot.to().x, shot.to().y, shot.to().z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
