package io.github.masteryoga1.bleach.festival;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The games of the festival. Each is a round of so many things to hit, and where each of them is depends on nothing but the round's
 * number and the time since it began: so the server, which judges, and every client, which draws, have the same picture without a word
 * between them. All here is in the stall's own terms: x to its left, y up, z the way it looks.
 */
public enum FestivalGame {
    /** Goldfish in a basin, caught with a scoop of paper that tears a little with every miss. */
    GOLDFISH(FestivalThing.GOLDFISH, 4, 3) {
        @Override
        void fill(RandomSource random, List<Target> into) {
            for (int i = 0; i < 20; i++) {
                int kind = i < 13 ? 0 : i < 18 ? 1 : 2;
                float quick = kind == 0 ? 1.0F : kind == 1 ? 1.4F : 2.1F;
                into.add(new Target(-READY, LASTS, kind, random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI, (0.022F + random.nextFloat() * 0.014F) * quick, (0.027F + random.nextFloat() * 0.016F) * quick));
            }
        }

        @Override
        Vec3 where(Target target, float time) {
            // Round and round, never twice the same way: each has its own two rhythms.
            return new Vec3(1.2 * Mth.sin(target.c * time + target.a) + 0.5 * Mth.sin(target.d * time * 0.6F + target.b * 2.0F), WATER, 0.72 + 0.42 * Mth.sin(target.d * time + target.b) + 0.1 * Mth.sin(target.c * time * 1.7F));
        }

        @Override
        public double size(int kind) {
            return kind == 2 ? 0.16 : 0.19;
        }

        @Override
        public int worth(int kind) {
            return kind == 0 ? 1 : kind == 1 ? 2 : 4;
        }
    },
    /** Hollows that look out of their holes, to be bopped; and now and then a cat, which is not. */
    BOP(FestivalThing.BOP, 0, 5) {
        @Override
        void fill(RandomSource random, List<Target> into) {
            int[] free = new int[HOLES.length];
            float at = 4.0F;
            while (at < LASTS - 26 && into.size() < MOST) {
                int hole = random.nextInt(HOLES.length);
                while (free[hole] > at) {
                    hole = (hole + 1) % HOLES.length;
                }
                int roll = random.nextInt(12), kind = roll == 0 ? 2 : roll < 3 ? 1 : 0;
                // They come quicker towards the end.
                int stays = (int) Mth.lerp(at / LASTS, 38.0F, 26.0F) - (kind == 2 ? 8 : 0);
                into.add(new Target((int) at, (int) at + stays, kind, hole, 0.0F, 0.0F, 0.0F));
                free[hole] = (int) at + stays + 6;
                at += Mth.lerp(at / LASTS, 13.0F, 7.0F);
            }
        }

        @Override
        Vec3 where(Target target, float time) {
            float[] hole = HOLES[(int) target.a];
            float up = Math.min(1.0F, Math.min(time - target.from, target.until - time) / 4.0F);
            return new Vec3(hole[0], TABLE - 0.2 + 0.42 * up, hole[1]);
        }

        @Override
        public double size(int kind) {
            return 0.27;
        }

        /** The second is the cat. */
        @Override
        public int worth(int kind) {
            return kind == 0 ? 1 : kind == 1 ? -2 : 3;
        }
    },
    /** Tins, dolls and bells that go by on three shelves, to be shot at with a cork. */
    CORKS(FestivalThing.CORKS, 8, 3) {
        @Override
        void fill(RandomSource random, List<Target> into) {
            for (int row = 0; row < SHELVES; row++) {
                for (int i = 0; i < 5; i++) {
                    into.add(new Target(-READY, LASTS, row, i * SHELF / 5.0F + random.nextFloat() * 0.25F, (row % 2 == 0 ? 1.0F : -1.0F) * (0.011F + 0.006F * row), 0.0F, 0.0F));
                }
            }
        }

        @Override
        Vec3 where(Target target, float time) {
            return new Vec3(SHELF_FROM + Mth.positiveModulo(target.a + target.b * time, SHELF), shelf(target.kind) + 0.02 + size(target.kind), SHELF_Z);
        }

        @Override
        public double size(int kind) {
            return kind == 0 ? 0.2 : kind == 1 ? 0.18 : 0.15;
        }

        @Override
        public int worth(int kind) {
            return kind == 0 ? 1 : kind == 1 ? 2 : 4;
        }
    };

    /** How long everybody has to get ready, and how long it goes on then, in ticks. */
    public static final int READY = 70, LASTS = 400;
    public static final int MOST_TICKETS = 5;
    /** How many things there can be in one round: as many as a long has bits. */
    private static final int MOST = 60;
    /** The water of the basin, the table with the holes, and where those are. */
    public static final float WATER = 0.66F, TABLE = 0.98F;
    public static final float[][] HOLES = {{-1.5F, 1.1F}, {-0.5F, 1.1F}, {0.5F, 1.1F}, {1.5F, 1.1F}, {-1.0F, 0.4F}, {0.0F, 0.4F}, {1.0F, 0.4F}};
    /** The shelves: how many, where they begin, how long they are and how far back. */
    public static final int SHELVES = 3;
    public static final float SHELF_FROM = -2.15F, SHELF = 3.5F, SHELF_Z = -0.72F;

    /** One thing to hit, there from one tick of the round to another, of this kind, and four numbers that say where. */
    public record Target(int from, int until, int kind, float a, float b, float c, float d) {
    }

    private final FestivalThing stall;
    /** How many misses one has, 0 if they cost nothing; or how many corks. */
    private final int tries;
    /** How many points make a ticket more. */
    private final int step;

    FestivalGame(FestivalThing stall, int tries, int step) {
        this.stall = stall;
        this.tries = tries;
        this.step = step;
    }

    abstract void fill(RandomSource random, List<Target> into);

    abstract Vec3 where(Target target, float time);

    /** How big one of this kind is, from its middle. */
    public abstract double size(int kind);

    /** What one of this kind counts. */
    public abstract int worth(int kind);

    /** The game at this stall, or null. */
    @Nullable
    public static FestivalGame at(FestivalThing stall) {
        for (FestivalGame game : values()) {
            if (game.stall == stall) {
                return game;
            }
        }
        return null;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int tries() {
        return tries;
    }

    /** All that is to be hit in the round of this number. */
    public List<Target> targets(int seed) {
        List<Target> targets = new ArrayList<>();
        fill(RandomSource.create(seed * 31L + ordinal()), targets);
        return List.copyOf(targets);
    }

    /** Where one is at this time of the round, or null while it is not there. */
    @Nullable
    public Vec3 place(Target target, float time) {
        return time < target.from || time > target.until ? null : where(target, time);
    }

    public static float shelf(int row) {
        return 1.05F + 0.47F * row;
    }

    /** The tickets so many points bring: none for none, and {@link #MOST_TICKETS} at most. */
    public int tickets(int points) {
        return points <= 0 ? 0 : Math.min(1 + points / step, MOST_TICKETS);
    }

    /** One hit: which, and how far off on the way there. */
    public record Shot(int target, double along) {
    }

    /**
     * What a look from here this way hits of what is still there, at any tick between these two: a click comes a little later than it was
     * made, so the server asks for the moment before as well. The one it points at best, or null.
     */
    @Nullable
    public Shot shoot(List<Target> targets, long gone, Vec3 eye, Vec3 look, int from, int to) {
        Shot best = null;
        double nearest = 1.0;
        for (int i = 0; i < targets.size(); i++) {
            if ((gone >> i & 1L) != 0) {
                continue;
            }
            Target target = targets.get(i);
            for (int time = from; time <= to; time++) {
                Vec3 at = place(target, time);
                if (at == null) {
                    continue;
                }
                double along = at.subtract(eye).dot(look);
                double off = along <= 0.0 ? 2.0 : at.distanceTo(eye.add(look.scale(along))) / (size(target.kind) * 1.15);
                if (off < nearest) {
                    nearest = off;
                    best = new Shot(i, along);
                }
            }
        }
        return best;
    }
}
