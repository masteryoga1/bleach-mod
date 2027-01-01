package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * A soul's life as a Hollow: its soul hunger, the souls it has devoured and what they were, whether it
 * sees in the dark, when it last fed, whether the blow that killed it purified it, how far it has come
 * as a Menos Grande, its road out of the mask as an Arrancar, the parts its body has grown, its late powers and the Hollow it made up itself. The last of {@link SoulData}'s sixteen
 * saved fields, so every later Hollow field goes in here or in a record nested in it, as {@link Evolution},
 * {@link Arrancar}, {@link Mutations} and {@link HollowPowers} do.
 * Saved with the soul and sent to its owner's client. The rules are in {@link HollowPlayerLogic}, and
 * what they do to the body in {@link HollowBody}. Times are game times in ticks; {@link #NEVER} means
 * it never happened.
 *
 * @param satiety         soul hunger, from 0 (starving) to {@link #MAX_SATIETY}, or {@link #UNSET} before
 *                        the hunger starts (every soul that is not a Hollow, and a Hollow before its first tick)
 * @param souls           souls devoured and held within, which a death thins out
 * @param pluses          Plus spirits and Plus players devoured
 * @param hollows         Hollow mobs devoured, by kind
 * @param players         players devoured
 * @param sight           whether the soul wants its Hollow sight (night vision) while a Hollow
 * @param lastMealAt      when it last devoured a soul
 * @param purifiedOnDeath whether the blow that killed it purified it, from that death until the respawn it
 *                        comes back as a soul for, so logging out on the death screen does not lose it
 * @param evolution       its road through the Menos forms (see {@link MenosEvolution})
 * @param arrancar        its road out of the mask: the tries at tearing it, the blade and the release (see
 *                        {@link ArrancarEvents}), kept whatever the soul becomes
 * @param mutations       the body parts it has grown from the Hollows it devoured (see {@link HollowMutations})
 * @param powers          what it can do as one that stays a Hollow (see {@link HollowPowers})
 * @param design          the Hollow it made up itself, kept whatever the soul becomes, if it did (see {@link OwnHollows})
 */
public record HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                             boolean sight, long lastMealAt, boolean purifiedOnDeath, Evolution evolution,
                             Arrancar arrancar, Mutations mutations, HollowPowers powers, Optional<HollowDesign> design) {
    public static final float UNSET = -1.0F;
    public static final float MAX_SATIETY = 100.0F;
    public static final long NEVER = Long.MIN_VALUE / 2;

    public static final HollowProgress NONE = new HollowProgress(UNSET, 0, 0, Map.of(), 0, true, NEVER, false);

    // Read leniently, as the soul's own maps are: a kind this version does not know is dropped.
    private static final Codec<Map<HollowKind, Integer>> KIND_MAP =
            SoulData.enumKeyedMap(HollowKind.class, HollowKind.values());

    // Every field is read leniently, so one bad value falls back to its default on its own, and a save
    // from before Hollow players has no "hollow" at all and reads as NONE. Thirteen of the builder's sixteen.
    // The mutations are always written, so that a Hollow with none is a save from before them, whose meals still count. One that
    // starts anew has no hunger yet, and keeps its count of meals but no part.
    public static final Codec<HollowProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.lenientOptionalFieldOf("satiety", UNSET).forGetter(HollowProgress::satiety),
            Codec.INT.lenientOptionalFieldOf("souls", 0).forGetter(HollowProgress::souls),
            Codec.INT.lenientOptionalFieldOf("pluses", 0).forGetter(HollowProgress::pluses),
            KIND_MAP.lenientOptionalFieldOf("hollows", Map.of()).forGetter(HollowProgress::hollows),
            Codec.INT.lenientOptionalFieldOf("players", 0).forGetter(HollowProgress::players),
            Codec.BOOL.lenientOptionalFieldOf("sight", true).forGetter(HollowProgress::sight),
            Codec.LONG.lenientOptionalFieldOf("last_meal_at", NEVER).forGetter(HollowProgress::lastMealAt),
            Codec.BOOL.lenientOptionalFieldOf("purified_on_death", false).forGetter(HollowProgress::purifiedOnDeath),
            Evolution.CODEC.lenientOptionalFieldOf("evolution", Evolution.NONE).forGetter(HollowProgress::evolution),
            Arrancar.CODEC.lenientOptionalFieldOf("arrancar", Arrancar.NONE).forGetter(HollowProgress::arrancar),
            Mutations.CODEC.lenientOptionalFieldOf("mutations").forGetter(hollow -> Optional.of(hollow.mutations())),
            HollowPowers.CODEC.lenientOptionalFieldOf("powers", HollowPowers.NONE).forGetter(HollowProgress::powers),
            HollowDesign.CODEC.lenientOptionalFieldOf("design").forGetter(HollowProgress::design)
    ).apply(instance, (satiety, souls, pluses, hollows, players, sight, lastMealAt, purified, evolution, arrancar, mutations,
                       powers, design) -> new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purified,
            evolution, arrancar, mutations.orElseGet(() -> satiety < 0.0F ? Mutations.NONE : Mutations.before(hollows)),
            powers, design)));

    /** The record on its own, for a payload that needs it; the soul itself travels whole (see SyncSoulPayload). */
    public static final StreamCodec<ByteBuf, HollowProgress> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /**
     * Keeps every value in range. Satiety that is not a number or is below zero means the hunger has not
     * started, and is exactly {@link #UNSET}, so equal records compare equal (a record compares -0.0 and
     * 0.0 as different); otherwise it is at most {@link #MAX_SATIETY}. Counts are never negative, and the
     * kinds keep only real counts. A missing evolution or Arrancar record is none yet.
     */
    public HollowProgress {
        if (Float.isNaN(satiety) || satiety < 0.0F) {
            satiety = UNSET;
        } else {
            satiety = satiety == 0.0F ? 0.0F : Math.min(satiety, MAX_SATIETY);
        }
        souls = Math.max(0, souls);
        pluses = Math.max(0, pluses);
        players = Math.max(0, players);
        hollows = cleanKinds(hollows);
        evolution = evolution == null ? Evolution.NONE : evolution;
        arrancar = arrancar == null ? Arrancar.NONE : arrancar;
        mutations = mutations == null ? Mutations.NONE : mutations;
        powers = powers == null ? HollowPowers.NONE : powers;
        design = design == null ? Optional.empty() : design;
    }

    /** A soul that has made up no Hollow of its own, as every save from before that reads. */
    public HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                          boolean sight, long lastMealAt, boolean purifiedOnDeath, Evolution evolution, Arrancar arrancar,
                          Mutations mutations, HollowPowers powers) {
        this(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution, arrancar, mutations,
                powers, Optional.empty());
    }

    /** A soul with no late power used yet, as every save from before them reads. */
    public HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                          boolean sight, long lastMealAt, boolean purifiedOnDeath, Evolution evolution, Arrancar arrancar,
                          Mutations mutations) {
        this(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution, arrancar, mutations,
                HollowPowers.NONE);
    }

    /** A soul whose body has grown no part, as every save from before the mutations reads. */
    public HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                          boolean sight, long lastMealAt, boolean purifiedOnDeath, Evolution evolution, Arrancar arrancar) {
        this(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution, arrancar,
                Mutations.NONE);
    }

    /** A soul with no road as a Menos yet, as every save from before the Menos reads. */
    public HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                          boolean sight, long lastMealAt, boolean purifiedOnDeath) {
        this(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, Evolution.NONE);
    }

    /** A soul that has never torn at its mask, as every save from before the Arrancar reads. */
    public HollowProgress(float satiety, int souls, int pluses, Map<HollowKind, Integer> hollows, int players,
                          boolean sight, long lastMealAt, boolean purifiedOnDeath, Evolution evolution) {
        this(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution, Arrancar.NONE);
    }

    /** An unmodifiable copy without empty keys or counts of zero or less, in kind order. */
    private static Map<HollowKind, Integer> cleanKinds(Map<HollowKind, Integer> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        EnumMap<HollowKind, Integer> clean = new EnumMap<>(HollowKind.class);
        raw.forEach((kind, count) -> {
            if (kind != null && count != null && count > 0) {
                clean.put(kind, count);
            }
        });
        return clean.isEmpty() ? Map.of() : Collections.unmodifiableMap(clean);
    }

    /** Whether the soul hunger has started: false for every soul that is not a Hollow. */
    public boolean hungerStarted() {
        return satiety >= 0.0F;
    }

    /** Hollows of this kind devoured. */
    public int hollows(HollowKind kind) {
        return hollows.getOrDefault(kind, 0);
    }

    /** Hollows of every kind devoured. */
    public int totalHollows() {
        int total = 0;
        for (int count : hollows.values()) {
            total += count;
        }
        return total;
    }

    /** The Hollows devoured that count towards a Gillian: every kind but the sand lizards of Hueco Mundo. */
    public int risingHollows() {
        return totalHollows() - hollows(HollowKind.LIZARD);
    }

    /** Souls of every sort devoured: Pluses, Hollows and players. */
    public int meals() {
        return pluses + totalHollows() + players;
    }

    public HollowProgress withSatiety(float value) {
        return new HollowProgress(value, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withSouls(int value) {
        return new HollowProgress(satiety, value, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withPluses(int value) {
        return new HollowProgress(satiety, souls, value, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    /** The count for one kind; zero or less takes the kind off. */
    public HollowProgress withHollows(HollowKind kind, int count) {
        // Built on an empty EnumMap: copying an empty map that is not one would throw.
        EnumMap<HollowKind, Integer> next = new EnumMap<>(HollowKind.class);
        next.putAll(hollows);
        next.put(kind, count);
        return new HollowProgress(satiety, souls, pluses, next, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withPlayers(int value) {
        return new HollowProgress(satiety, souls, pluses, hollows, value, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withSight(boolean value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, value, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withLastMealAt(long time) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, time, purifiedOnDeath, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withPurifiedOnDeath(boolean purified) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purified, evolution,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withEvolution(Evolution value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, value,
                arrancar, mutations, powers, design);
    }

    public HollowProgress withArrancar(Arrancar value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                value, mutations, powers, design);
    }

    public HollowProgress withMutations(Mutations value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, value, powers, design);
    }

    public HollowProgress withPowers(HollowPowers value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, value, design);
    }

    public HollowProgress withDesign(Optional<HollowDesign> value) {
        return new HollowProgress(satiety, souls, pluses, hollows, players, sight, lastMealAt, purifiedOnDeath, evolution,
                arrancar, mutations, powers, value);
    }

    /**
     * No longer a Hollow: the hunger unset, the souls within gone, the purified mark cleared, the parts its body grew
     * and its late powers gone and the road as a Menos begun again. What it devoured, its sight, its last meal, the highest form it ever
     * reached, its Arrancar record (so an old blade never counts as current again) and the Hollow it made up stay on the record.
     */
    public HollowProgress restarted() {
        return new HollowProgress(UNSET, 0, pluses, hollows, players, sight, lastMealAt, false, evolution.restarted(),
                arrancar, Mutations.NONE, HollowPowers.NONE, design);
    }

    /**
     * A Hollow's road through the Menos forms: what it has devoured since its present form began, how long
     * an Adjuchas has gone without a Hollow, how often it has sunk back, and why it may grow no further.
     * Saved with the rest, read leniently key by key, so a save from before the Menos reads as {@link #NONE}.
     *
     * @param atTier        the form the counts below belong to; when the form changes any other way (a
     *                      command, sinking back), the counts start again (see MenosEvolution#tick)
     * @param peakTier      the highest form ever reached, which a purification or sinking back keeps, so the
     *                      reiryoku a form gives the first time is never given twice
     * @param tierHollows   Hollows (mobs, Menos and Hollow players) devoured since the form began
     * @param tierMenos     Menos of the soul's own class or above devoured since the form began
     * @param hungerMinutes whole minutes of play an Adjuchas has gone without devouring a Hollow
     * @param regressions   how often an Adjuchas has sunk back into a Gillian
     * @param stall         why an Adjuchas grows no further: {@link #STALL_NONE}, {@link #STALL_UNDESTINED}
     *                      or {@link #STALL_FULL}
     */
    public record Evolution(int atTier, int peakTier, int tierHollows, int tierMenos, int hungerMinutes,
                            int regressions, int stall) {
        /** Nothing holds it back. */
        public static final int STALL_NONE = 0;
        /** The soul is not destined to become a Vasto Lorde. */
        public static final int STALL_UNDESTINED = 1;
        /** The server holds as many Vasto Lorde as it allows. */
        public static final int STALL_FULL = 2;

        public static final Evolution NONE = new Evolution(1, 1, 0, 0, 0, 0, STALL_NONE);

        public static final Codec<Evolution> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("at_tier", 1).forGetter(Evolution::atTier),
                Codec.INT.lenientOptionalFieldOf("peak_tier", 1).forGetter(Evolution::peakTier),
                Codec.INT.lenientOptionalFieldOf("tier_hollows", 0).forGetter(Evolution::tierHollows),
                Codec.INT.lenientOptionalFieldOf("tier_menos", 0).forGetter(Evolution::tierMenos),
                Codec.INT.lenientOptionalFieldOf("hunger_minutes", 0).forGetter(Evolution::hungerMinutes),
                Codec.INT.lenientOptionalFieldOf("regressions", 0).forGetter(Evolution::regressions),
                Codec.INT.lenientOptionalFieldOf("stall", STALL_NONE).forGetter(Evolution::stall)
        ).apply(instance, Evolution::new));

        /** Keeps every value in range: both forms real, the highest never below the present, and no count below zero. */
        public Evolution {
            atTier = HollowTier.byTier(atTier).tier();
            peakTier = Math.max(atTier, HollowTier.byTier(peakTier).tier());
            tierHollows = Math.max(0, tierHollows);
            tierMenos = Math.max(0, tierMenos);
            hungerMinutes = Math.max(0, hungerMinutes);
            regressions = Math.max(0, regressions);
            stall = Mth.clamp(stall, STALL_NONE, STALL_FULL);
        }

        /** A form just begun: the counts and stall cleared, the highest form raised to it, the times it sank back kept. */
        public Evolution startedAt(int tier) {
            return new Evolution(tier, Math.max(peakTier, tier), 0, 0, 0, regressions, STALL_NONE);
        }

        /** No longer a Hollow: all of it gone but the highest form it ever reached. */
        public Evolution restarted() {
            return new Evolution(1, peakTier, 0, 0, 0, 0, STALL_NONE);
        }

        public Evolution withTierHollows(int value) {
            return new Evolution(atTier, peakTier, value, tierMenos, hungerMinutes, regressions, stall);
        }

        public Evolution withTierMenos(int value) {
            return new Evolution(atTier, peakTier, tierHollows, value, hungerMinutes, regressions, stall);
        }

        public Evolution withHungerMinutes(int value) {
            return new Evolution(atTier, peakTier, tierHollows, tierMenos, value, regressions, stall);
        }

        public Evolution withRegressions(int value) {
            return new Evolution(atTier, peakTier, tierHollows, tierMenos, hungerMinutes, value, stall);
        }

        public Evolution withStall(int value) {
            return new Evolution(atTier, peakTier, tierHollows, tierMenos, hungerMinutes, regressions, value);
        }
    }

    /**
     * The road out of the mask: never torn, or torn naturally (perfected false) or by the Hōgyoku (true).
     * Saved with the rest, read leniently key by key, so a save from before the Arrancar reads as
     * {@link #NONE}, one from before the Gran Rey Cero as having no wait for it, one from before the ranks
     * as having no rank, and one from before the second release as having come nowhere on its road. The form the
     * Arrancar rose from is not kept here: it is the soul's Hollow tier.
     *
     * @param perfected          whether the Hōgyoku made it, which a later natural road never takes away
     * @param failures           tries at tearing the mask that failed, each making the next likelier
     * @param lastTearAt         when it last tried and failed, for the wait before the next try
     * @param releaseReadyAt     no Resurrección before this game time: the wait after the last one ended
     * @param forging            how many times its blade has been forged; only a blade of this forging is its own,
     *                           so every older copy crumbles, and 0 means it never had one
     * @param granReyCeroReadyAt no Gran Rey Cero before this game time: the wait after the last one fired, kept
     *                           across a relog as the release's is (see {@link GranReyCero})
     * @param rank               its rank as the server's roster last said (see {@link ArrancarRank}); a cache, put
     *                           right each second
     * @param espada             how far it has come on the Espada's road (see {@link EspadaRecord})
     */
    public record Arrancar(boolean perfected, int failures, long lastTearAt, long releaseReadyAt, int forging,
                           long granReyCeroReadyAt, ArrancarRank rank, EspadaRecord espada) {
        public static final Arrancar NONE = new Arrancar(false, 0, NEVER, NEVER, 0, NEVER, ArrancarRank.NONE);

        public static final Codec<Arrancar> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.lenientOptionalFieldOf("perfected", false).forGetter(Arrancar::perfected),
                Codec.INT.lenientOptionalFieldOf("failures", 0).forGetter(Arrancar::failures),
                Codec.LONG.lenientOptionalFieldOf("last_tear_at", NEVER).forGetter(Arrancar::lastTearAt),
                Codec.LONG.lenientOptionalFieldOf("release_ready_at", NEVER).forGetter(Arrancar::releaseReadyAt),
                Codec.INT.lenientOptionalFieldOf("forging", 0).forGetter(Arrancar::forging),
                Codec.LONG.lenientOptionalFieldOf("gran_rey_cero_ready_at", NEVER).forGetter(Arrancar::granReyCeroReadyAt),
                ArrancarRank.CODEC.lenientOptionalFieldOf("rank", ArrancarRank.NONE).forGetter(Arrancar::rank),
                EspadaRecord.CODEC.lenientOptionalFieldOf("espada", EspadaRecord.NONE).forGetter(Arrancar::espada)
        ).apply(instance, Arrancar::new));

        /** Keeps the counts from going below zero; a missing rank or Espada's record is none. */
        public Arrancar {
            failures = Math.max(0, failures);
            forging = Math.max(0, forging);
            rank = rank == null ? ArrancarRank.NONE : rank;
            espada = espada == null ? EspadaRecord.NONE : espada;
        }

        /** The seven-part record of 5g, with nothing on the Espada's road. */
        public Arrancar(boolean perfected, int failures, long lastTearAt, long releaseReadyAt, int forging,
                        long granReyCeroReadyAt, ArrancarRank rank) {
            this(perfected, failures, lastTearAt, releaseReadyAt, forging, granReyCeroReadyAt, rank, EspadaRecord.NONE);
        }

        /** The six-part record of 5f, with no rank. */
        public Arrancar(boolean perfected, int failures, long lastTearAt, long releaseReadyAt, int forging,
                        long granReyCeroReadyAt) {
            this(perfected, failures, lastTearAt, releaseReadyAt, forging, granReyCeroReadyAt, ArrancarRank.NONE);
        }

        /** The five-part record of 5e, with no Gran Rey Cero wait. */
        public Arrancar(boolean perfected, int failures, long lastTearAt, long releaseReadyAt, int forging) {
            this(perfected, failures, lastTearAt, releaseReadyAt, forging, NEVER);
        }

        /** Whether its blade was ever forged: false for a save from before the Arrancar, or a state set some other way. */
        public boolean forged() {
            return forging > 0;
        }

        /**
         * The soul has just become an Arrancar: perfected if this road or an earlier one was the Hōgyoku's, a
         * blade forged anew (so any older one crumbles), and no wait before its first release or its first Gran
         * Rey Cero or second release, as a new life starts with none. The failed tries and the last one are kept,
         * and so are the Espada's record and the rank, which the server's roster then puts right (see {@link
         * ArrancarRoster#keep}).
         */
        public Arrancar becoming(boolean perfected) {
            return new Arrancar(this.perfected || perfected, failures, lastTearAt, NEVER, forging + 1, NEVER, rank,
                    espada.withSegundaReadyAt(NEVER));
        }

        public Arrancar withFailures(int value) {
            return new Arrancar(perfected, value, lastTearAt, releaseReadyAt, forging, granReyCeroReadyAt, rank, espada);
        }

        public Arrancar withLastTearAt(long time) {
            return new Arrancar(perfected, failures, time, releaseReadyAt, forging, granReyCeroReadyAt, rank, espada);
        }

        public Arrancar withReleaseReadyAt(long time) {
            return new Arrancar(perfected, failures, lastTearAt, time, forging, granReyCeroReadyAt, rank, espada);
        }

        public Arrancar withForging(int value) {
            return new Arrancar(perfected, failures, lastTearAt, releaseReadyAt, value, granReyCeroReadyAt, rank, espada);
        }

        public Arrancar withGranReyCeroReadyAt(long time) {
            return new Arrancar(perfected, failures, lastTearAt, releaseReadyAt, forging, time, rank, espada);
        }

        public Arrancar withRank(ArrancarRank value) {
            return new Arrancar(perfected, failures, lastTearAt, releaseReadyAt, forging, granReyCeroReadyAt, value, espada);
        }

        public Arrancar withEspada(EspadaRecord value) {
            return new Arrancar(perfected, failures, lastTearAt, releaseReadyAt, forging, granReyCeroReadyAt, rank, value);
        }
    }

    /**
     * The body parts grown from the Hollows devoured (see {@link HollowMutation}). Saved with the rest, read leniently
     * key by key, so a save from before them reads as {@link #before} says. It keeps itself sound: a part is worn only if it
     * was earned, and one at a time on each place of the body.
     *
     * @param fed         Hollows devoured by kind towards the kinds' parts, since the soul became a Hollow
     * @param earned      the parts it has grown
     * @param worn        those it wears
     * @param tailReadyAt when a cast-off tail is grown back, or {@link #NEVER} while it is whole
     */
    public record Mutations(Map<HollowKind, Integer> fed, Set<HollowMutation> earned, Set<HollowMutation> worn,
                            long tailReadyAt) {
        public static final Mutations NONE = new Mutations(Map.of(), Set.of(), Set.of(), NEVER);
        /** The most meals from before the mutations that count towards a part: one more grows it, as the settings come. */
        private static final int BEFORE = 4;

        private static final Codec<Set<HollowMutation>> PARTS = Codec.STRING.listOf().xmap(
                names -> Arrays.stream(HollowMutation.values()).filter(part -> names.contains(part.getSerializedName()))
                        .collect(Collectors.toSet()),
                parts -> parts.stream().sorted().map(HollowMutation::getSerializedName).toList());

        public static final Codec<Mutations> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                // Lazily: this record is first asked for by HollowProgress.NONE, before KIND_MAP is there.
                Codec.lazyInitialized(() -> KIND_MAP).lenientOptionalFieldOf("fed", Map.of()).forGetter(Mutations::fed),
                PARTS.lenientOptionalFieldOf("earned", Set.of()).forGetter(Mutations::earned),
                PARTS.lenientOptionalFieldOf("worn", Set.of()).forGetter(Mutations::worn),
                Codec.LONG.lenientOptionalFieldOf("tail_ready_at", NEVER).forGetter(Mutations::tailReadyAt)
        ).apply(instance, Mutations::new));

        public Mutations {
            fed = cleanKinds(fed);
            earned = Set.copyOf(earned);
            EnumMap<HollowMutation.Place, HollowMutation> places = new EnumMap<>(HollowMutation.Place.class);
            for (HollowMutation part : HollowMutation.values()) {
                if (worn.contains(part) && earned.contains(part)) {
                    places.putIfAbsent(part.place, part);
                }
            }
            worn = Set.copyOf(places.values());
        }

        /** Those of a soul saved before there were any, which had devoured these Hollows: they count, but for the last bite. */
        static Mutations before(Map<HollowKind, Integer> hollows) {
            EnumMap<HollowKind, Integer> fed = new EnumMap<>(HollowKind.class);
            hollows.forEach((kind, count) -> {
                if (HollowMutation.from(kind) != null) {
                    fed.put(kind, Math.min(count, BEFORE));
                }
            });
            return new Mutations(fed, Set.of(), Set.of(), NEVER);
        }

        /** Hollows of this kind devoured towards its part. */
        public int fed(HollowKind kind) {
            return fed.getOrDefault(kind, 0);
        }

        public boolean has(HollowMutation part) {
            return earned.contains(part);
        }

        /** Whether it wears this part, awake or not (see {@link HollowMutations#out}). */
        public boolean wears(HollowMutation part) {
            return worn.contains(part);
        }

        /** The part worn on this place, or null. */
        @Nullable
        public HollowMutation worn(HollowMutation.Place place) {
            return worn.stream().filter(part -> part.place == place).findAny().orElse(null);
        }

        public Mutations withFed(HollowKind kind, int count) {
            EnumMap<HollowKind, Integer> next = new EnumMap<>(HollowKind.class);
            next.putAll(fed);
            next.put(kind, count);
            return new Mutations(next, earned, worn, tailReadyAt);
        }

        /** With this part grown, or lost, and then not worn either. */
        public Mutations withEarned(HollowMutation part, boolean has) {
            return new Mutations(fed, changed(earned, part, has), worn, tailReadyAt);
        }

        /** With this part worn in place of any other there, or put away. */
        public Mutations withWorn(HollowMutation part, boolean on) {
            Set<HollowMutation> next = new HashSet<>(worn);
            next.removeIf(other -> other.place == part.place && (on || other == part));
            return new Mutations(fed, earned, changed(next, part, on), tailReadyAt);
        }

        public Mutations withTailReadyAt(long time) {
            return new Mutations(fed, earned, worn, time);
        }

        private static Set<HollowMutation> changed(Set<HollowMutation> parts, HollowMutation part, boolean in) {
            Set<HollowMutation> next = new HashSet<>(parts);
            if (in) {
                next.add(part);
            } else {
                next.remove(part);
            }
            return next;
        }
    }
}
