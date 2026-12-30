package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.Myoo;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Tenken, Sajin Komamura's: a giant's arm over his own, that does what he does. The Technique key calls its sword arm, which
 * strikes down before him at once, and again at the next two swings of his own blade; sneaking, he calls the other, whose
 * fist goes straight out from him and takes whoever it meets along. In Bankai the whole of it answers ({@link Tengen}).
 */
public final class Tenken implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("tenken"));
    static final SpiritArt ART = new Tenken();
    static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final float SWORD_COST = 0.08F, FIST_COST = 0.06F;
    /** How far before him its blows go, and how far to either side of that line. */
    static final double FAR = 10.0, WIDE = 1.4;
    /** How many blows it stays for, and at most how long, in ticks. */
    private static final int BLOWS = 3, STAYS = 100;
    /** How hard the fist drives a body before it. */
    private static final double DRIVES = 1.5;

    private Tenken() {
    }

    private static float cost(Player wielder) {
        return wielder.isShiftKeyDown() ? FIST_COST : SWORD_COST;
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
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - cost(wielder) * data.maxReiryoku()));
        data.gatherStartedAt = SoulData.NEVER; // It is called, not held.
        boolean fist = wielder.isShiftKeyDown();
        if (fist) {
            data.sneakArtReadyAt = now + BleachConfig.get(BleachConfig.TENKEN_FIST_WAIT_TICKS);
        }
        if (BankaiForms.followed(wielder, data)) {
            Tengen.press(wielder, data, fist, now);
            return;
        }
        if (!fist) {
            ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.tenken.sword"));
        }
        data.cast = new Arm(fist, now);
        wielder.swing(InteractionHand.MAIN_HAND, true);
    }

    /** Whether this is the arm the soul has out: any other is gone. */
    public static boolean holds(Player wielder, Myoo giant) {
        return SoulLogic.get(wielder).cast instanceof Arm arm && arm.giant == giant;
    }

    /** Whether his own arm has just begun to swing, at somebody or at the air. */
    static boolean swings(Player wielder) {
        return wielder.swinging && wielder.swingTime <= 0;
    }

    /** One arm of it, from the call until its blows are done, or nobody has asked it for one in a while. */
    private static final class Arm implements SpiritArt.Cast {
        private final boolean fist;
        private final long from;
        private long blowAt;
        private int blows = 1;
        @Nullable
        private Myoo giant;

        private Arm(boolean fist, long from) {
            this.fist = fist;
            this.from = from;
            blowAt = from;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (giant == null) {
                giant = Myoo.arm(level, wielder);
                giant.strike(fist ? Myoo.Blow.FIST : Myoo.Blow.SWORD);
            }
            boolean rests = now - blowAt >= Myoo.BLOW;
            if (giant.isRemoved() || giant.level() != level || rests && (fist || blows == BLOWS || now - from >= STAYS)) {
                Cloud.end(data, now, BleachConfig.get(BleachConfig.TENKEN_WAIT_TICKS));
                return;
            }
            giant.follow(wielder);
            if (now - blowAt == Myoo.LANDS) {
                lands(level, wielder, data);
            } else if (rests && swings(wielder)) {
                blows++;
                blowAt = now;
                giant.strike(Myoo.Blow.SWORD);
            }
        }

        private void lands(ServerLevel level, Player wielder, SoulData data) {
            Vec3 way = Vec3.directionFromRotation(giant.getXRot(), giant.getYRot()), hand = Hozukimaru.hand(wielder);
            float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(fist ? BleachConfig.TENKEN_FIST_SHARE
                    : BleachConfig.TENKEN_SWORD_SHARE), false);
            for (LivingEntity each : along(level, wielder, hand, way, FAR, WIDE)) {
                if (BankaiArts.strike(level, wielder, each, KIND, hand, harm) && fist) {
                    Kazeshini.pull(each, new Vec3(way.x, Math.max(way.y, 0.0) + 0.25, way.z).scale(DRIVES));
                }
            }
            shakes(level, wielder, hand, way, FAR);
        }

        /** The fist's wait ran from the call. */
        @Override
        public boolean rests() {
            return !fist;
        }
    }

    /** Everybody he may strike along a line this far from here, and so near to it, but nobody behind where it starts. */
    static List<LivingEntity> along(ServerLevel level, Player wielder, Vec3 from, Vec3 way, double far, double wide) {
        Vec3 to = from.add(way.scale(far));
        return BankaiArts.within(level, wielder, from, far + wide).stream()
                .filter(each -> each.getBoundingBox().getCenter().subtract(from).dot(way) > 0.0
                        && (each.getBoundingBox().inflate(wide).contains(from)
                        || each.getBoundingBox().inflate(wide).clip(from, to).isPresent())).toList();
    }

    /** What is seen and heard of such a blow: the air bursts along it, and it thunders. */
    static void shakes(ServerLevel level, Player wielder, Vec3 from, Vec3 way, double far) {
        for (int i = 4; i <= far; i += 3) {
            Vec3 at = from.add(way.scale(i));
            SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y - 0.4, at.z, 1, 0.3, 0.2, 0.3, 0.0);
            SpiritSenses.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y - 0.6, at.z, 3, 0.6, 0.1, 0.6, 0.02);
        }
        SpiritSenses.play(wielder, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.7F, false);
    }
}
