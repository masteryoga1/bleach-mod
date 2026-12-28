package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.AaronieroArts;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.LongBlade;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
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
 * Shinsō's blade, which shoots out to a hundred times its length. The Technique key levels it, and a moment later it runs
 * out where he looks, through all in its way, and drives them back. While the key is held it stays out and swings after his
 * look, no faster than so long a blade can be swung, and cuts each it meets once. A wall is as far as it goes; a raised
 * shield, or a Dankū that holds, sends it back into the hilt, as does letting go or turning away from it. Kamishini no
 * Yari, his Bankai, is the same blade: it goes sooner, is out four times as fast and twice as far, and swings twice as fast.
 */
public final class Shinso implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("shinso"));
    static final SpiritArt ART = new Shinso();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, Integer.MAX_VALUE);
    /** Ticks it is levelled before it goes, and can be held out from then on. */
    public static final int LEVELLED = 5, GOD_LEVELLED = 2, HELD = 34;
    /** Its cost, of maximum reiryoku; how far to its side it strikes, in blocks; and how hard it drives a body back. */
    private static final float COST = 0.08F, WIDE = 0.2F, DRIVES = 0.9F;
    /** Blocks it grows in a tick, and degrees it swings in one, in Shikai and in Bankai. */
    private static final double GROWS = 6.0, GOD_GROWS = 24.0, SWINGS = 6.0, GOD_SWINGS = 12.0;
    /** The blocks between the tips of two of the lines it is asked along as it swings: under a body's breadth. */
    private static final double APART = 0.6;
    /** The cosine between it and his look past which he has turned away from it: a little over a right angle. */
    private static final double TURNED = -0.2;

    private Shinso() {
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COST * data.maxReiryoku()));
        boolean god = BankaiForms.godSpear(wielder, data);
        data.cast = new Out(now + (god ? GOD_LEVELLED : LEVELLED), god);
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.8F, false);
    }

    /** Whether this is the blade the soul has out: one that is not draws back into the hilt. */
    public static boolean holds(Player wielder, LongBlade blade) {
        return SoulLogic.get(wielder).cast instanceof Out out && out.blade == blade;
    }

    /** This direction turned towards another by so many degrees at most, both of length 1. */
    static Vec3 turned(Vec3 from, Vec3 to, double degrees) {
        double angle = Math.acos(Mth.clamp(from.dot(to), -1.0, 1.0));
        double share = angle < 1.0E-4 ? 1.0 : Math.min(1.0, Math.toRadians(degrees) / angle);
        return share >= 1.0 ? to : from.scale(Math.sin((1.0 - share) * angle)).add(to.scale(Math.sin(share * angle)))
                .scale(1.0 / Math.sin(angle)).normalize();
    }

    /** The blade along this line from here, so long, for this share of a Getsuga Tenshō, through all but whom it spares. */
    static CeroBeam.Shot thrust(ServerLevel level, Player wielder, SoulData data, Vec3 from, Vec3 way, double length,
                                double share, float drives, Predicate<LivingEntity> spares) {
        float harm = ZanpakutoLogic.artDamage(data, share, BankaiForms.inBankai(wielder, data));
        return CeroBeam.fire(level, wielder, AaronieroArts.standIn(level, from), from, way,
                new CeroBeam.Spec(harm, length, WIDE, 0.0F, 0.0F, 0, drives, 0, 1, 0, false), KIND, spares);
    }

    /** The one a soul has out, from the press until it draws back. What it has struck it strikes no more. */
    private static final class Out implements SpiritArt.Cast {
        private final long goesAt;
        /** Whether it is Kamishini no Yari's. */
        private final boolean god;
        private final Set<LivingEntity> met = new HashSet<>();
        private Vec3 way = Vec3.ZERO;
        private double length;
        /** Whether this thrust has left its sliver, which is the first body's it meets, however far it goes on. */
        private boolean slivered;
        @Nullable
        private LongBlade blade;

        private Out(long goesAt, boolean god) {
            this.goesAt = goesAt;
            this.god = god;
        }

        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F), look = wielder.getLookAngle();
            if (now < goesAt) {
                SpiritSenses.particles(level, ParticleTypes.CRIT, from.x, from.y - 0.2, from.z, 2, 0.1, 0.1, 0.1, 0.0);
                return;
            }
            if (blade == null) {
                way = look;
                blade = LongBlade.out(level, wielder, from);
                wielder.swing(InteractionHand.MAIN_HAND, true);
                SpiritSenses.play(wielder, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.2F, 1.7F, false);
            }
            if (blade.isRemoved() || blade.level() != level) { // He has gone where it cannot follow.
                drawBack(wielder, data, now);
                return;
            }
            double reach = BleachConfig.get(god ? BleachConfig.SHINSO_BANKAI_REACH : BleachConfig.SHINSO_REACH);
            double grows = god ? GOD_GROWS : GROWS;
            boolean thrusts = now - goesAt < Mth.ceil(reach / grows), stopped = false;
            if (!thrusts && (!data.isGathering() || now - goesAt >= HELD || way.dot(look) < TURNED)) {
                drawBack(wielder, data, now);
                return;
            }
            length = Math.min(length + grows, reach);
            if (thrusts) {
                stopped = strikes(level, wielder, data, from, BleachConfig.get(BleachConfig.SHINSO_THRUST_SHARE), DRIVES);
            } else {
                Vec3 goal = turned(way, look, god ? GOD_SWINGS : SWINGS);
                double apart = Math.toDegrees(APART / reach);
                do {
                    way = turned(way, goal, apart);
                    stopped = strikes(level, wielder, data, from, BleachConfig.get(BleachConfig.SHINSO_SWING_SHARE), 0.0F);
                } while (!stopped && way != goal);
            }
            blade.setPos(from.add(way.scale(length)));
            if (stopped) {
                drawBack(wielder, data, now);
            }
        }

        private static void drawBack(Player wielder, SoulData data, long now) {
            Cloud.end(data, now, BleachConfig.get(BleachConfig.SHINSO_WAIT_TICKS));
            SpiritSenses.play(wielder, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 1.8F, false);
        }

        /** Strikes along the line it lies on now, up to a wall. True if a shield or a Dankū turned it back. */
        private boolean strikes(ServerLevel level, Player wielder, SoulData data, Vec3 from, double share, float drives) {
            CeroBeam.Shot shot = thrust(level, wielder, data, from, way, length, share, drives, met::contains);
            met.addAll(shot.struck());
            if (god && drives > 0.0F && !slivered) {
                slivered = Korose.leave(wielder, data, shot.struck(), level.getGameTime());
            }
            length = Math.min(length, shot.to().distanceTo(from));
            return shot.blocked();
        }
    }
}
