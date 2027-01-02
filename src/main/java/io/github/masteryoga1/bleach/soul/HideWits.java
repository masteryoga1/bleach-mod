package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Contender;
import io.github.masteryoga1.bleach.entity.HidePal;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideView.Part;
import io.github.masteryoga1.bleach.soul.HideGame.Member;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a computer player does in a game of hide-and-seek ({@link HideGame}), from the first tick to the last. It plays by the rules
 * of all: one that hides is as loud as it goes and has only so much breath, and one that seeks knows nothing but what it sees,
 * before it and not through walls or leaves, and what it feels as its power goes out.
 *
 * <p>How good it is goes from 1 to {@link #BEST}. What it is like is its own: one giggles in its hiding place, one snores there.
 */
final class HideWits {
    static final int BEST = 3;

    /** What one can't help doing. */
    private enum Habit {
        NONE, GIGGLES, SNORES, RUNS, HOLDS, FIDGETS;

        private static Habit of(Contender who) {
            return switch (who) {
                case RAIKO, MILO, DOT, GRUMM -> GIGGLES;
                case GORO, BARNACLE -> SNORES;
                case GRETA, VESPER -> RUNS;
                case SNIK, PIP -> HOLDS;
                case KAEDE, BRUNO -> FIDGETS;
                default -> NONE;
            };
        }
    }

    /** How far off it is there, flat and up, where it was to go. */
    private static final double THERE = 0.8, THERE_UP = 1.3;
    /** How often it looks for its way anew, and how often it is looked at whether it gets on, and how many times it may not. */
    private static final int WAY_TICKS = 12, STUCK_TICKS = 40, STUCK_MOST = 3;
    /** How near one is that it has caught, and how near one that it sees but can't get nearer to, for so long. */
    private static final double CATCHES = 1.7, REACHES = 8.0;
    private static final int REACH_TICKS = 35;
    /** How wide it sees to either side, as the cosine of that, and how near one is that it notices anyhow. */
    private static final double WIDE = Math.cos(Math.toRadians(62.0)), BESIDE = 2.2;
    /** How long it runs on to where it last saw one, and how long it looks about. */
    private static final int LOST_TICKS = 50, LOOK_TICKS = 34;
    /** How long one that hides keeps in mind where a seeker was near it. */
    private static final int DREAD_TICKS = 160;
    /** How near it has to be to see whether there is one at a place to hide. */
    private static final double CHECKS = 3.5, PEERS = 5.5;

    final HidePal pal;
    private final HideGame game;
    private final Member self;
    private final int level;
    private final Habit habit;
    private final RandomSource random;

    // Where it goes, and whether it gets on.
    private long wayAt, stuckAt;
    private int stuck;
    private Vec3 stood = Vec3.ZERO;

    // As one that hides.
    @Nullable
    private HidePlace.Spot spot;
    private boolean there, runs;
    /** Where it knew a seeker to be, for a while, or null. */
    @Nullable
    private Vec3 dreads;
    private long dreadsUntil;
    private long holdsFrom, holdsUntil, leavesAt = Long.MAX_VALUE, fearsAt, habitAt;

    // As one that seeks.
    private final Map<Member, Float> noticed = new HashMap<>();
    private final Set<HidePlace.Spot> checked = new HashSet<>();
    @Nullable
    private Member quarry;
    private Vec3 lastSeen = Vec3.ZERO;
    private long seenAt, looksUntil, sensesAt, nearerAt;
    private double nearest;
    @Nullable
    private Vec3 hunch;
    @Nullable
    private HidePlace.Spot goal;

    HideWits(HideGame game, Member self, HidePal pal, int level) {
        this.game = game;
        this.self = self;
        this.pal = pal;
        this.level = Mth.clamp(level, 1, BEST);
        habit = Habit.of(pal.who());
        random = pal.getRandom();
    }

    void tick(Part part, long now) {
        if (part == Part.WAIT || part == Part.HIDE && self.role.seeks()) {
            pal.getNavigation().stop();
        } else if (part == Part.OVER || self.rests()) {
            cheers(now);
        } else if (self.role.seeks()) {
            seeks(now);
        } else {
            hides(part, now);
        }
    }

    // ---- On its feet ----

    private boolean isAt(Vec3 to) {
        Vec3 off = to.subtract(pal.position());
        return off.horizontalDistanceSqr() < THERE * THERE && Math.abs(off.y) < THERE_UP;
    }

    /** On it goes, so fast; where it does not get on for long, a quick step takes it there. */
    private void goes(Vec3 to, double speed, long now) {
        pal.paces(speed);
        if (now >= wayAt) {
            wayAt = now + WAY_TICKS;
            pal.getNavigation().moveTo(pal.getNavigation().createPath(BlockPos.containing(to), 0), 1.0);
        }
        if (now >= stuckAt) {
            stuck = pal.position().distanceToSqr(stood) < 1.0 ? stuck + 1 : 0;
            stood = pal.position();
            stuckAt = now + STUCK_TICKS;
        }
    }

    private boolean isStuck() {
        return stuck >= STUCK_MOST;
    }

    private void stands() {
        pal.getNavigation().stop();
        stuck = 0;
        stood = Vec3.ZERO;
    }

    /** As a Shinigami's flash step: it is there. */
    private void steps(Vec3 to) {
        ServerLevel level = (ServerLevel) pal.level();
        level.sendParticles(ParticleTypes.CLOUD, pal.getX(), pal.getY() + 0.8, pal.getZ(), 8, 0.2, 0.4, 0.2, 0.02);
        level.playSound(null, pal.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.4F);
        pal.moveTo(to.x, to.y, to.z, pal.getYRot(), 0.0F);
        self.at = to;
        stands();
    }

    private void sounds(SoundEvent sound, float pitch) {
        pal.level().playSound(null, pal.blockPosition(), sound, SoundSource.PLAYERS, 0.9F, pitch);
    }

    /** Found, or at the end of the game: it goes back to the den, and is as glad as the others. */
    private void cheers(long now) {
        Vec3 home = game.place().start(self.start);
        pal.crouches(false);
        if (!isAt(home)) {
            goes(home, 3.6, now);
            if (isStuck()) {
                steps(home);
            }
            return;
        }
        pal.getNavigation().stop();
        LivingEntity near = pal.level().getNearestPlayer(pal, 24.0);
        if (near != null) {
            pal.getLookControl().setLookAt(near, 20.0F, 20.0F);
        }
        if (pal.onGround() && random.nextInt(50) == 0) {
            pal.getJumpControl().jump();
        }
    }

    // ---- It hides ----

    private void hides(Part part, long now) {
        if (spot == null) {
            picks(null);
            runs = true;
        }
        if (!there) {
            goes(spot.at(), runs ? 4.4 + 0.3 * level : 3.2 + 0.35 * level, now);
            if (isStuck()) {
                steps(spot.at());
            }
            if (isAt(spot.at())) {
                there = true;
                runs = false;
                stands();
                pal.moveTo(spot.at().x, spot.at().y, spot.at().z, spot.yaw(), 0.0F);
                pal.setDeltaMovement(Vec3.ZERO);
                pal.faces(spot.yaw());
                habitAt = now + 100 + random.nextInt(300);
            }
            return;
        }
        if (part != Part.SEEK) {
            habitAt = Math.max(habitAt, now + HideGame.START_TICKS);
            return;
        }
        Member seeker = game.members().stream().filter(Member::seeks).min(Comparator.comparingDouble(each -> each.at.distanceToSqr(self.at))).orElse(null);
        double far = seeker == null ? 100.0 : seeker.at.distanceTo(self.at);
        // Of a seeker it knows what a player does: its own heart beats where one is near.
        if (far < HideGame.HEART) {
            dreads = seeker.at;
            dreadsUntil = now + DREAD_TICKS;
        } else if (now >= dreadsUntil) {
            dreads = null;
        }
        boolean careful = (level > 1 || habit == Habit.HOLDS) && far < 4.0 + level;
        pal.crouches(now >= holdsFrom && now < holdsUntil || careful && self.breath > HideGame.BREATH / 5);
        if (seeker != null && far < 8.0 && now >= fearsAt && looksAt(game.body(seeker)) && game.sees(game.body(seeker), pal)) {
            fearsAt = now + 30;
            if (random.nextFloat() < (habit == Habit.RUNS ? 0.9F : habit == Habit.SNORES ? 0.0F : 0.25F * level)) {
                leaves(seeker.at, true);
                return;
            }
        }
        if (now >= leavesAt) {
            leaves(dreads, false);
        } else if (now >= habitAt) {
            habitAt = now + 160 + random.nextInt(240);
            does(now);
        }
    }

    /** Whether that one looks this way. */
    private boolean looksAt(LivingEntity seeker) {
        return seeker.getViewVector(1.0F).dot(pal.getEyePosition().subtract(seeker.getEyePosition()).normalize()) > 0.5;
    }

    private void leaves(@Nullable Vec3 from, boolean running) {
        picks(from);
        there = false;
        runs = running;
        leavesAt = Long.MAX_VALUE;
        pal.crouches(false);
        if (running) {
            sounds(SoundEvents.ALLAY_HURT, 1.3F);
        }
    }

    /** Looks for somewhere to hide, a good one the better it is at this, or far from there. */
    private void picks(@Nullable Vec3 from) {
        HidePlace place = game.place();
        HidePlace.Spot best = null;
        double most = -1.0;
        for (HidePlace.Spot each : place.spots()) {
            if (!each.roomy() || each == spot || game.members().stream().anyMatch(other -> other != self && other.hides() && (other.at.distanceToSqr(each.at()) < 2.0 || other.wits != null && other.wits.spot == each))) {
                continue;
            }
            double worth = random.nextDouble() * 16.0 + (from == null ? Math.min(18.0, each.at().distanceTo(place.den())) * 0.3 * level : each.at().distanceTo(from) * 0.8 - each.at().distanceTo(self.at) * 0.3) + 100.0;
            if (worth > most) {
                most = worth;
                best = each;
            }
        }
        spot = best == null ? place.spots().getFirst() : best;
        wayAt = 0L;
    }

    /** What it can't help doing. */
    private void does(long now) {
        ServerLevel level = (ServerLevel) pal.level();
        switch (habit) {
            case GIGGLES -> {
                sounds(SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.5F);
                level.sendParticles(ParticleTypes.NOTE, pal.getX(), pal.getY() + pal.getBbHeight() + 0.2, pal.getZ(), 2, 0.2, 0.1, 0.2, 1.0);
                self.loudUntil = now + 24;
            }
            case SNORES -> {
                habitAt = now + 90;
                sounds(SoundEvents.FOX_SLEEP, 0.7F);
            }
            case FIDGETS -> leavesAt = now;
            default -> {
            }
        }
    }

    /** A seeker is about to feel for it, at this time: it holds its power in, if it is quick and does not sleep. */
    void warned(long now, long pulseAt) {
        if (there && habit != Habit.SNORES && random.nextFloat() < (habit == Habit.HOLDS ? 0.95F : 0.1F + 0.25F * level)) {
            holdsFrom = now + 4 + random.nextInt(5 * (BEST + 1 - level) + 1);
            holdsUntil = pulseAt + 8;
        }
    }

    /** It was felt, or not: it may not stay where it is. */
    void wasFelt(boolean felt, long now) {
        if (felt && there && habit != Habit.SNORES && random.nextFloat() < 0.15F + 0.2F * level) {
            leavesAt = now + 10 + random.nextInt(40);
        }
    }

    // ---- It seeks ----

    private void seeks(long now) {
        watches(now);
        if (quarry != null) {
            chases(now);
            return;
        }
        if (self.pulseAt > now) {
            pal.getNavigation().stop();
            return;
        }
        if (sensesAt == 0L) {
            sensesAt = self.readyAt + random.nextInt(80);
        }
        if (now >= Math.max(self.readyAt, sensesAt)) {
            stands();
            game.press(self, now);
            sensesAt = self.readyAt + (BEST - level) * 60L + random.nextInt(60);
            return;
        }
        if (now < looksUntil) {
            pal.getNavigation().stop();
            glances(now, pal.getYRot(), 75.0F, 0.13);
            return;
        }
        if (hunch != null) {
            goes(hunch, searches(), now);
            glances(now, heading(), 40.0F, 0.1);
            if (isAt(hunch) || isStuck() || pal.getNavigation().isDone() && pal.position().distanceToSqr(hunch) < CHECKS * CHECKS) {
                hunch = null;
                stands();
                looksUntil = now + LOOK_TICKS;
            }
            return;
        }
        if (goal == null) {
            goal = game.place().spots().stream().filter(each -> !checked.contains(each)).min(Comparator.comparingDouble(each -> each.at().distanceTo(self.at) * (0.5 + random.nextDouble()))).orElse(null);
            if (goal == null) {
                checked.clear();
                return;
            }
            // One that is not so good at it thinks that nobody would hide there.
            if (random.nextFloat() < 0.3F * (BEST - level)) {
                checked.add(goal);
                goal = null;
                return;
            }
        }
        goes(goal.at(), searches(), now);
        glances(now, heading(), 40.0F, 0.1);
        double far = pal.position().distanceTo(goal.at());
        if (far < (goal.roomy() ? THERE + 0.4 : CHECKS) || far < CHECKS && game.clear(pal.getEyePosition(), goal.at().add(0.0, 0.9, 0.0)) || isStuck() || far < PEERS && pal.getNavigation().isDone()) {
            checked.add(goal);
            Vec3 in = goal.at().subtract(pal.position());
            if (far > 1.0) {
                pal.faces((float) Math.toDegrees(Math.atan2(-in.x, in.z)));
            }
            goal = null;
            stands();
            looksUntil = now + LOOK_TICKS * (BEST + 1 - level) / 2;
        }
    }

    private double searches() {
        return 2.6 + 0.6 * level;
    }

    private float heading() {
        Vec3 way = pal.getDeltaMovement();
        return way.horizontalDistanceSqr() < 1.0E-3 ? pal.getYRot() : (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /** It looks to both sides of there, and back. */
    private void glances(long now, float yaw, float wide, double quick) {
        Vec3 way = Vec3.directionFromRotation(4.0F, yaw + wide * Mth.sin((float) (now * quick)));
        Vec3 to = pal.getEyePosition().add(way.scale(6.0));
        pal.getLookControl().setLookAt(to.x, to.y, to.z, 24.0F, 24.0F);
    }

    /** What it sees: nobody at once, and one that sneaks or sits still later than one that runs about. */
    private void watches(long now) {
        double sight = 10.0 + 4.0 * level;
        Vec3 eye = pal.getEyePosition(), ahead = Vec3.directionFromRotation(0.0F, pal.getYHeadRot());
        for (Member each : game.members()) {
            if (!each.hides()) {
                noticed.remove(each);
                continue;
            }
            LivingEntity body = game.body(each);
            Vec3 off = body.getBoundingBox().getCenter().subtract(eye);
            double far = off.length();
            boolean sees = far < sight && (far < BESIDE || off.multiply(1.0, 0.0, 1.0).normalize().dot(ahead) > WIDE) && game.sees(pal, body);
            float had = noticed.getOrDefault(each, 0.0F);
            if (sees) {
                had += (float) ((0.015 + 0.03 * level) * (1.7 - far / sight) * (body.isShiftKeyDown() ? 0.5 : 1.0) * (each.speed > 0.1 ? 1.6 : 1.0) * (far < BESIDE ? 3.0 : 1.0));
                if (each == quarry) {
                    lastSeen = body.position();
                    seenAt = now;
                }
            } else {
                had -= 0.015F;
            }
            noticed.put(each, Mth.clamp(had, 0.0F, 1.0F));
            if (had >= 1.0F && quarry == null) {
                quarry = each;
                lastSeen = body.position();
                seenAt = nearerAt = now;
                nearest = far;
                wayAt = 0L;
                hunch = null;
                goal = null;
                looksUntil = 0L;
                sounds(SoundEvents.NOTE_BLOCK_BIT.value(), 1.6F);
                game.spotted(each, self);
            }
        }
    }

    private void chases(long now) {
        if (!quarry.hides() || !game.members().contains(quarry)) {
            quarry = null;
            return;
        }
        LivingEntity body = game.body(quarry);
        boolean sees = now == seenAt;
        double far = body.position().distanceTo(pal.position());
        if (sees && (far < CATCHES || far < REACHES && now - nearerAt > REACH_TICKS)) {
            Member caught = quarry;
            quarry = null;
            stands();
            looksUntil = now + LOOK_TICKS;
            game.found(caught, self);
            return;
        }
        if (far < nearest - 0.4) {
            nearest = far;
            nearerAt = now;
        } else if (far > nearest + 2.0) {
            // It gets away: that is not what is out of reach.
            nearest = far;
            nearerAt = now;
        }
        goes(lastSeen, 4.7 + 0.4 * level, now);
        pal.getLookControl().setLookAt(lastSeen.x, lastSeen.y + 1.2, lastSeen.z, 40.0F, 30.0F);
        if (!sees && (now - seenAt > LOST_TICKS || isAt(lastSeen)) || isStuck()) {
            noticed.put(quarry, 0.3F);
            quarry = null;
            stands();
            looksUntil = now + LOOK_TICKS;
        }
    }

    /** What it felt for has reached them: it goes to the nearest that it felt, about where that was, or else looks near by if it is hot there. */
    void feels(List<Member> felt, boolean hot) {
        Member near = felt.stream().min(Comparator.comparingDouble(each -> each.at.distanceToSqr(self.at))).orElse(null);
        if (near != null) {
            double off = 1.5 * (BEST - level);
            hunch = near.at.add((random.nextDouble() - 0.5) * 2.0 * off, 0.0, (random.nextDouble() - 0.5) * 2.0 * off);
            goal = null;
        } else if (hot) {
            checked.removeIf(each -> each.at().distanceTo(self.at) < 9.0);
            goal = null;
        }
    }
}
