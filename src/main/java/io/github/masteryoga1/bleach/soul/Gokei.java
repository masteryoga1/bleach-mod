package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Gōkei, the first art of Senbonzakura Kageyoshi: every petal he has closes up into a ball round the creature its wielder
 * looks at, stays where it was closed, and two seconds later cuts all who are in it from every side at once. The way out
 * is through the petals: who leaves before then is cut on the way, for half as much.
 */
final class Gokei implements BankaiArt {
    static final Gokei ART = new Gokei();
    /** Ticks until it closes, how far off he can call it, how wide it is to each side, and the share that leaving costs. */
    static final int CLOSES = 40;
    static final double REACH = 20.0, RADIUS = 5.0, LEAVING = 0.5;
    /** How far from it its wielder loses it; the share of its width whose box a blast must meet; and its puffs a turn. */
    private static final double LOST = 40.0, CORE = 0.7;
    private static final int PUFFS = 40;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(Petals.DAMAGE, true, 1);

    private Gokei() {
    }

    @Override
    public String id() {
        return "gokei";
    }

    @Override
    public double cost() {
        return 0.2;
    }

    @Override
    public int waitSeconds() {
        return 20;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = new Ball(BankaiArts.lookedAt(wielder, REACH).getBoundingBox().getCenter(), new HashSet<>(), now + CLOSES);
        BankaiForms.keep(wielder, data);
        SpiritSenses.play(wielder, SoundEvents.CHERRY_LEAVES_FALL, SoundSource.PLAYERS, 2.0F, 0.6F, false);
    }

    /** From under their feet, so no shield is in the way of what comes from everywhere. */
    private static void cut(ServerLevel level, Player wielder, SoulData data, LivingEntity each, double share) {
        BankaiArts.strike(level, wielder, each, KIND, each.position(), ZanpakutoLogic.artDamage(data,
                share * BleachConfig.get(BleachConfig.BANKAI_GOKEI_SHARE), true));
    }

    /** The ball about here, with those it has had in it so far, until it closes at this game time. */
    record Ball(Vec3 at, Set<LivingEntity> held, long closesAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (wielder.position().distanceTo(at) > LOST) {
                Cloud.end(data, now, 0);
                return;
            }
            List<LivingEntity> in = BankaiArts.within(level, wielder, at, RADIUS);
            for (LivingEntity each : List.copyOf(held)) {
                if (!each.isAlive() || each.level() != level) {
                    held.remove(each);
                } else if (each.getBoundingBox().distanceToSqr(at) > RADIUS * RADIUS) {
                    held.remove(each);
                    if (each.position().distanceTo(at) <= 3.0 * RADIUS) { // Further, and it did not go through the petals.
                        cut(level, wielder, data, each, LEAVING);
                    }
                }
            }
            held.addAll(in);
            if (now < closesAt) {
                draw(level, now);
                return;
            }
            Cloud.end(data, now, 0);
            SpiritSenses.particles(level, Petals.WHITE, at.x, at.y, at.z, 250, 1.6, 1.6, 1.6, 0.0);
            SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 40, 1.6, 1.6, 1.6, 0.0);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.6F, false);
            in.forEach(each -> cut(level, wielder, data, each, 1.0));
        }

        /** Its shell: puffs a golden angle apart from pole to pole, turned a little on at each draw. */
        private void draw(ServerLevel level, long now) {
            if (now % 2 != 0) {
                return;
            }
            for (int puff = 0; puff < PUFFS; puff++) {
                double high = 1.0 - (2.0 * puff + 1.0) / PUFFS, turn = puff * 2.39996 + now * 0.15;
                double out = Math.sqrt(1.0 - high * high);
                Vec3 on = at.add(new Vec3(Math.cos(turn) * out, high, Math.sin(turn) * out).scale(RADIUS));
                ParticleOptions petal = puff % 10 == now / 2 % 10 ? ParticleTypes.CHERRY_LEAVES : Petals.WHITE;
                SpiritSenses.particles(level, petal, on.x, on.y, on.z, 2, 0.25, 0.25, 0.25, 0.0);
            }
        }

        /** So a Getsuga Tenshō or a Cero blows it apart, from within too. */
        @Override
        public SpiritArt.Cast blown(Player wielder, Predicate<AABB> met) {
            return met.test(new AABB(at, at).inflate(RADIUS * CORE)) ? null : this;
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
