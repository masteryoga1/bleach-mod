package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.PowerTint;
import io.github.masteryoga1.bleach.soul.PowerLooks;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What one who fights in a {@link io.github.masteryoga1.bleach.soul.Bout} does besides plain blows ({@link BoutArts}). Its
 * {@link Ground} is drawn there while it is told, and who is off it as it lands is spared.
 */
public interface BoutArt<F extends SparringShinigami> {
    /** The ground an art takes: a line ahead, a fan ahead, a round spot where its foe stood, or a round about the fighter. */
    enum Shape { LINE, FAN, SPOT, ABOUT }

    /** The least ticks between one blow of an art that strikes more than once and the next ({@link Ground#every}). */
    int EVERY = 14;

    Ground ground();

    default Shape shape() {
        return ground().shape;
    }

    /** The ticks it is told for before it lands. */
    default int tell() {
        return ground().tell;
    }

    /** Whether this body is on its ground: from the fighter's feet, the way it aims, level and of length 1, and the spot it marked. */
    default boolean strikes(Vec3 from, Vec3 way, Vec3 mark, LivingEntity body) {
        return ground().holds(from, way, mark, body);
    }

    /** Whether it would begin it at a foe this far off, with this share of its health left. */
    default boolean suits(F fighter, double far, float health) {
        return far <= ground().reach * (shape() == Shape.FAN ? 0.85 : 1.0);
    }

    /** What it does to whom it strikes, of a plain blow. */
    default double harm(F fighter) {
        return ground().harm;
    }

    /** Each tick it is told, this many of them before it lands; or lands again, if it does so more than once. */
    default void told(ServerLevel level, F fighter, Vec3 mark, int left) {
    }

    /** What more it does as it lands, to the soul it struck or, if that got away, none. */
    default void landed(ServerLevel level, F fighter, Vec3 way, @Nullable LivingEntity struck) {
    }

    /**
     * What an art takes and does.
     *
     * @param width half a line's width, half a fan's angle in degrees, or a round's radius
     * @param tell  the ticks it is told for
     * @param times how often it strikes after that
     * @param harm  what it does, of a plain blow
     * @param drawn what draws its edge while it is told
     * @param burst what is seen as it lands
     */
    record Ground(Shape shape, double reach, double width, int tell, int times, double harm, ParticleOptions drawn, ParticleOptions burst,
                  SoundEvent sound) {
        /** How far above or below its ground an art reaches a soul, so that a jump alone clears none. */
        private static final double TALL = 3.0;
        /** About how far apart the bursts along a line are, in blocks, how many there are at the most, and how wide any burst is. */
        private static final double LINE_GAP = 3.0;
        private static final int MOST_BURSTS = 6;
        private static final double WIDEST = 4.0;
        /** The ticks a person takes to see a ground and begin to run, how far a soul runs in a tick, and how far from the fighter it mostly is. */
        private static final int SEES = 6;
        private static final double RUNS = 0.27, NEAR = 2.3;

        Ground(Shape shape, double reach, double width, int tell, int times, double harm, int colour, ParticleOptions burst, SoundEvent sound) {
            this(shape, reach, width, tell, times, harm, new DustParticleOptions(Vec3.fromRGB24(colour).toVector3f(), 1.3F), burst, sound);
        }

        boolean holds(Vec3 from, Vec3 way, Vec3 mark, LivingEntity body) {
            Vec3 off = body.position().subtract(shape == Shape.SPOT ? mark : from);
            double flat = off.horizontalDistance(), ahead = off.x * way.x + off.z * way.z, half = body.getBbWidth() / 2.0;
            return Math.abs(off.y) <= TALL && switch (shape) {
                case LINE -> ahead >= -half && ahead <= reach + half && Math.abs(off.x * way.z - off.z * way.x) <= width + half;
                case FAN -> flat <= half * 2.0 || flat <= reach + half && ahead >= flat * Math.cos(Math.toRadians(width));
                case SPOT, ABOUT -> flat <= width + half;
            };
        }

        /**
         * The ticks a soul on this ground needs to see it and run off it: from the middle of a spot or a line, and from a sword's
         * length away off a fan or a round about the fighter. For so long before it lands an art stays where it is ({@link BoutArts}),
         * and none is told for less.
         */
        public int toLeave() {
            double way = switch (shape) {
                case LINE, SPOT -> width;
                case FAN -> Math.min(NEAR * Math.toRadians(width), reach - NEAR);
                case ABOUT -> width - NEAR;
            };
            return SEES + Mth.ceil((way + 0.3) / RUNS);
        }

        /** The ticks between one of its blows and the next: a spot is marked anew for each, and can be left in time as the first can. */
        public int every() {
            return shape == Shape.SPOT ? Math.max(EVERY, toLeave() + 1) : EVERY;
        }

        /** Draws its edge. */
        void draw(ServerLevel level, Vec3 from, Vec3 way, Vec3 mark) {
            edge(from, way, mark, at -> level.sendParticles(drawn, at.x, at.y + 0.15, at.z, 1, 0.05, 0.0, 0.05, 0.0));
        }

        /** The colour its edge is drawn in, as a power's. */
        PowerTint tint() {
            return drawn instanceof DustParticleOptions dust ? PowerTint.of(FastColor.ARGB32.colorFromFloat(0.0F, dust.getColor().x, dust.getColor().y,
                    dust.getColor().z)) : PowerTint.REISHI;
        }

        /** What is seen as the art lands: along a line power bursts out of the ground one place after another, a fan is cut across. */
        void burst(ServerLevel level, Vec3 from, Vec3 way, Vec3 mark) {
            edge(from, way, mark, at -> level.sendParticles(burst, at.x, at.y + 0.5, at.z, 1, 0.1, 0.3, 0.1, 0.02));
            Vec3 middle = shape == Shape.SPOT ? mark : shape == Shape.ABOUT ? from : from.add(way.scale(reach * 0.5));
            double spread = shape == Shape.SPOT ? width * 0.4 : reach * 0.25;
            level.sendParticles(burst, middle.x, middle.y + 0.8, middle.z, 24, spread, 0.6, spread, 0.05);
            PowerTint tint = tint();
            switch (shape) {
                case LINE -> {
                    int bursts = Math.clamp(Math.round(reach / LINE_GAP), 1, MOST_BURSTS);
                    for (int i = 0; i < bursts; i++) {
                        PowerLooks.blast(level, from.add(way.scale(reach * (i + 0.7) / bursts)).add(0.0, 0.7, 0.0), tint,
                                (float) Math.clamp(width, 0.7, 1.4));
                    }
                }
                case FAN -> {
                    PowerLooks.one(level, tint.slash((float) Math.min(reach * 0.5, WIDEST), 8), from.add(way.scale(reach * 0.45)).add(0.0, 1.1, 0.0), Vec3.ZERO);
                    PowerLooks.blast(level, from.add(way.scale(reach * 0.6)).add(0.0, 0.9, 0.0), tint, (float) Math.min(reach * 0.3, WIDEST));
                }
                case SPOT, ABOUT -> PowerLooks.blast(level, middle.add(0.0, 0.6, 0.0), tint, (float) Math.min(width * 0.8, WIDEST));
            }
        }

        private void edge(Vec3 from, Vec3 way, Vec3 mark, Consumer<Vec3> point) {
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            switch (shape) {
                case LINE -> {
                    for (double far = 1.0; far <= reach; far++) {
                        point.accept(from.add(way.scale(far)).add(side.scale(width)));
                        point.accept(from.add(way.scale(far)).add(side.scale(-width)));
                    }
                }
                case FAN -> {
                    float open = (float) Math.toRadians(width);
                    for (double far = 1.0; far < reach; far++) {
                        point.accept(from.add(way.yRot(open).scale(far)));
                        point.accept(from.add(way.yRot(-open).scale(far)));
                    }
                    arc(from, way, reach, -open, open, point);
                }
                case SPOT -> arc(mark, way, width, -Mth.PI, Mth.PI, point);
                case ABOUT -> arc(from, way, width, -Mth.PI, Mth.PI, point);
            }
        }

        private static void arc(Vec3 middle, Vec3 way, double radius, float first, float last, Consumer<Vec3> point) {
            float step = (float) (0.8 / radius);
            for (float turn = first; turn < last; turn += step) {
                point.accept(middle.add(way.yRot(turn).scale(radius)));
            }
        }
    }

    /** Something of this falls on the spot marked, and is there as the art lands. */
    static void fall(ServerLevel level, ParticleOptions of, Vec3 mark, int left) {
        level.sendParticles(of, mark.x, mark.y + 0.3 + left * 0.45, mark.z, 6, 0.25, 0.25, 0.25, 0.0);
    }

    /** Throws the soul it struck so. */
    static void push(@Nullable LivingEntity struck, Vec3 with) {
        if (struck != null) {
            struck.setDeltaMovement(with);
            struck.hurtMarked = true;
        }
    }

    /** The fighter goes with its own blow, the way it aims, this fast. */
    static void lunge(SparringShinigami fighter, Vec3 way, double pace) {
        fighter.setDeltaMovement(way.scale(pace).add(0.0, 0.1, 0.0));
        fighter.hasImpulse = true;
    }

    /** Each tick the fighter is so much nearer to the spot marked, in one leap of so many ticks, and comes down on it. */
    static void leap(ServerLevel level, SparringShinigami fighter, Vec3 mark, int left, int ticks) {
        Vec3 at = fighter.position(), to = at.add(mark.subtract(at).scale(1.0 / (left + 1)));
        double way = 1.0 - (double) left / ticks;
        if (left > 0) {
            fighter.setPos(to.x, mark.y + 7.0 * 4.0 * way * (1.0 - way), to.z);
        } else {
            Vec3 spot = SafeLanding.landingSpot(fighter, level, mark);
            fighter.setPos(spot == null ? mark : spot);
        }
        fighter.setDeltaMovement(Vec3.ZERO);
        fighter.resetFallDistance();
    }

    /** The fighter is behind the back of its foe, if there is room there on its stage, with a puff of this at both ends of the way. */
    static void stepBehind(ServerLevel level, SparringShinigami fighter, @Nullable GameStage stage, ParticleOptions puff, SoundEvent sound) {
        Player foe = fighter.foe();
        if (foe == null) {
            return;
        }
        double behind = 2.2;
        Vec3 at = foe.position().subtract(Vec3.directionFromRotation(0.0F, foe.getYRot()).scale(behind));
        Vec3 spot = stage != null && !stage.room().deflate(1.0, 0.0, 1.0).contains(at.add(0.0, 0.5, 0.0)) ? null
                : SafeLanding.landingSpot(fighter, level, at);
        if (spot != null && spot.distanceTo(foe.position()) < 2.0 * behind) {
            level.sendParticles(puff, fighter.getX(), fighter.getY() + 1.0, fighter.getZ(), 24, 0.3, 0.8, 0.3, 0.0);
            fighter.setPos(spot);
            level.sendParticles(puff, spot.x, spot.y + 1.0, spot.z, 24, 0.3, 0.8, 0.3, 0.0);
            level.playSound(null, spot.x, spot.y, spot.z, sound, SoundSource.PLAYERS, 2.0F, 0.7F);
        }
    }

    /** Lays this on the soul it struck. */
    static void weigh(SparringShinigami fighter, @Nullable LivingEntity struck, Holder<MobEffect> effect, int ticks, int level) {
        if (struck != null) {
            struck.addEffect(new MobEffectInstance(effect, ticks, level), fighter);
        }
    }
}
