package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a soul stands on the road to becoming a Shinigami: Academy enrolment, the Asauchi it was
 * issued, power lent to or taken from a Shinigami, Konsō performed, the Hollow a Visored carries
 * inside, its Kidō, the passes it won from the gates' keepers, and its place in the Gotei 13. Saved with the soul and
 * sent to its owner's client.
 * Times are game times in ticks; {@link #NEVER} means it never happened.
 *
 * @param enrolled        whether a Rukongai soul is studying at the Academy
 * @param asauchiIssuedAt when the Academy last handed this soul an Asauchi
 * @param powerLentUntil  when a Shinigami who gave their power away gets it back (0 if they never did)
 * @param lentReiryoku    the maximum reiryoku that comes back then
 * @param gavePowerAt     when this soul last gave its power to a Human, a crime that is never forgotten
 * @param woundedMetAt    when this soul last met a wounded Shinigami
 * @param konsoDay        the game day the Konsō rewards below were counted on
 * @param konsoRewards    how many Konsō grew this soul's reiryoku on that day
 * @param visored         the Hollow that took root in this soul's wounds, the fights with it and its mask (see
 *                        {@link VisoredLogic}); it belongs to the soul's Shinigami power, so it is kept here
 * @param kido            the Kidō spell this soul chose, the day of its last lesson and what Tessai taught it (see
 *                        {@link KidoLogic} and {@link KidoLessons})
 * @param gates           the game time each gate's pass won from its keeper lapses (see {@link GateLogic#holdsPass})
 * @param gotei           its division, its seat and its service there (see {@link Gotei})
 * @param captains        whom of those who lead the divisions it has beaten, a bit for each ({@link CaptainGame})
 */
public record ShinigamiProgress(boolean enrolled, long asauchiIssuedAt, long powerLentUntil, float lentReiryoku,
                                long gavePowerAt, long woundedMetAt, long konsoDay, int konsoRewards,
                                Visored visored, Kido kido, Gates gates, Gotei gotei, int captains) {
    /** Far enough in the past that {@code now - NEVER} cannot overflow. */
    public static final long NEVER = Long.MIN_VALUE / 2;

    public static final ShinigamiProgress NONE =
            new ShinigamiProgress(false, NEVER, 0L, 0.0F, NEVER, NEVER, -1L, 0, Visored.NONE, Kido.NONE, Gates.NONE,
                    Gotei.NONE, 0);

    // Every field is read leniently, so one bad value falls back to its default on its own, a save from before
    // the Visored has no "visored" at all and reads as having no Hollow inside, and a save from before Kidō has no
    // "kido" and reads as no spell chosen and no lesson given. A save from before 7d3 holds an "academy_pos", which is
    // read past, a save from before the gates' passes has no "gates" and holds none, and one from before the divisions
    // has no "gotei" and belongs to none, nor "captains_beaten".
    public static final Codec<ShinigamiProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.lenientOptionalFieldOf("enrolled", false).forGetter(ShinigamiProgress::enrolled),
            Codec.LONG.lenientOptionalFieldOf("asauchi_issued_at", NEVER).forGetter(ShinigamiProgress::asauchiIssuedAt),
            Codec.LONG.lenientOptionalFieldOf("power_lent_until", 0L).forGetter(ShinigamiProgress::powerLentUntil),
            Codec.FLOAT.lenientOptionalFieldOf("lent_reiryoku", 0.0F).forGetter(ShinigamiProgress::lentReiryoku),
            Codec.LONG.lenientOptionalFieldOf("gave_power_at", NEVER).forGetter(ShinigamiProgress::gavePowerAt),
            Codec.LONG.lenientOptionalFieldOf("wounded_met_at", NEVER).forGetter(ShinigamiProgress::woundedMetAt),
            Codec.LONG.lenientOptionalFieldOf("konso_day", -1L).forGetter(ShinigamiProgress::konsoDay),
            Codec.INT.lenientOptionalFieldOf("konso_rewards", 0).forGetter(ShinigamiProgress::konsoRewards),
            Visored.CODEC.lenientOptionalFieldOf("visored", Visored.NONE).forGetter(ShinigamiProgress::visored),
            Kido.CODEC.lenientOptionalFieldOf("kido", Kido.NONE).forGetter(ShinigamiProgress::kido),
            Gates.CODEC.lenientOptionalFieldOf("gates", Gates.NONE).forGetter(ShinigamiProgress::gates),
            Gotei.CODEC.lenientOptionalFieldOf("gotei", Gotei.NONE).forGetter(ShinigamiProgress::gotei),
            Codec.INT.lenientOptionalFieldOf("captains_beaten", 0).forGetter(ShinigamiProgress::captains)
    ).apply(instance, ShinigamiProgress::new));

    /** A missing record is an empty one: no Hollow inside, no spell chosen, no pass, no division. */
    public ShinigamiProgress {
        visored = visored == null ? Visored.NONE : visored;
        kido = kido == null ? Kido.NONE : kido;
        gates = gates == null ? Gates.NONE : gates;
        gotei = gotei == null ? Gotei.NONE : gotei;
    }

    /** The record of 5i, less the Academy it once remembered, with each record added since empty. */
    public ShinigamiProgress(boolean enrolled, long asauchiIssuedAt, long powerLentUntil, float lentReiryoku,
                             long gavePowerAt, long woundedMetAt, long konsoDay, int konsoRewards) {
        this(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt, woundedMetAt, konsoDay,
                konsoRewards, Visored.NONE, Kido.NONE, Gates.NONE, Gotei.NONE, 0);
    }

    public ShinigamiProgress withEnrolled(boolean value) {
        return new ShinigamiProgress(value, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withAsauchiIssuedAt(long value) {
        return new ShinigamiProgress(enrolled, value, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withPowerLentUntil(long value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, value, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withLentReiryoku(float value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, value, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withGavePowerAt(long value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, value,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withWoundedMetAt(long value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                value, konsoDay, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withKonsoDay(long value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, value, konsoRewards, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withKonsoRewards(int value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, value, visored, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withVisored(Visored value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, value, kido, gates, gotei, captains);
    }

    public ShinigamiProgress withKido(Kido value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, value, gates, gotei, captains);
    }

    public ShinigamiProgress withGates(Gates value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, value, gotei, captains);
    }

    public ShinigamiProgress withGotei(Gotei value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, value, captains);
    }

    public ShinigamiProgress withCaptains(int value) {
        return new ShinigamiProgress(enrolled, asauchiIssuedAt, powerLentUntil, lentReiryoku, gavePowerAt,
                woundedMetAt, konsoDay, konsoRewards, visored, kido, gates, gotei, value);
    }

    /**
     * The Hollow inside a Shinigami: how it took root, the fights with it and, once it is beaten, its mask. Saved
     * with the rest and read leniently key by key, so a save from before the Visored (or the mask) reads as
     * {@link #NONE} (or with no mask yet) and one bad value falls back to its own default. The rules are in
     * {@link VisoredLogic}, and the fight and the mask in {@link VisoredEvents}. The mask is on while
     * {@code maskEndsAt} is set ({@link #masked}), so the owner's client knows it from this record alone.
     *
     * @param wounds           wounds from Hollows counted towards rooting it, at most one per spacing
     * @param lastWoundAt      when the last of those wounds was counted
     * @param rootedAt         when the Hollow took root in the soul ({@link ShinigamiProgress#NEVER} while it has not)
     * @param losses           fights the Hollow has won against its host
     * @param duelReadyAt      no fight with the Hollow before this game time: the stirring after rooting, the rest
     *                         after a loss or a broken-off fight, or the end of a fight under way
     * @param subduedAt        when its host beat it and became a Visored ({@link ShinigamiProgress#NEVER} while it has
     *                         not)
     * @param maskChangedAt    when the mask last went on or came off ({@link ShinigamiProgress#NEVER} before the
     *                         first): the start of a wearing, or of the wait after it
     * @param maskEndsAt       when the mask on crumbles, or {@link ShinigamiProgress#NEVER} while it is off
     * @param maskReadyAt      no mask before this game time: the wait after the last one
     * @param maskTrainedTicks ticks masks have been worn in all, outside creative, which lengthens the next; at most
     *                         {@link #MAX_TRAINED_TICKS}
     * @param maskShape        the shape its mask took the first time it formed, or empty before then (see
     *                         {@link VisoredMask})
     * @param full             how far it is with its whole Hollow
     * @param beaten           whom of the eight Visored it has beaten under their warehouse, a bit for each by its place
     *                         ({@link VisoredGame})
     */
    public record Visored(int wounds, long lastWoundAt, long rootedAt, int losses, long duelReadyAt,
                          long subduedAt, long maskChangedAt, long maskEndsAt, long maskReadyAt,
                          long maskTrainedTicks, Optional<VisoredMask> maskShape, FullHollowRecord full, int beaten) {
        /** The most mask time that counts toward growth: 24 hours. */
        public static final long MAX_TRAINED_TICKS = 1_728_000L;

        public static final Visored NONE = new Visored(0, NEVER, NEVER, 0, NEVER, NEVER, NEVER, NEVER, NEVER, 0L);

        public static final Codec<Visored> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("wounds", 0).forGetter(Visored::wounds),
                Codec.LONG.lenientOptionalFieldOf("last_wound_at", NEVER).forGetter(Visored::lastWoundAt),
                Codec.LONG.lenientOptionalFieldOf("rooted_at", NEVER).forGetter(Visored::rootedAt),
                Codec.INT.lenientOptionalFieldOf("losses", 0).forGetter(Visored::losses),
                Codec.LONG.lenientOptionalFieldOf("duel_ready_at", NEVER).forGetter(Visored::duelReadyAt),
                Codec.LONG.lenientOptionalFieldOf("subdued_at", NEVER).forGetter(Visored::subduedAt),
                Codec.LONG.lenientOptionalFieldOf("mask_changed_at", NEVER).forGetter(Visored::maskChangedAt),
                Codec.LONG.lenientOptionalFieldOf("mask_ends_at", NEVER).forGetter(Visored::maskEndsAt),
                Codec.LONG.lenientOptionalFieldOf("mask_ready_at", NEVER).forGetter(Visored::maskReadyAt),
                Codec.LONG.lenientOptionalFieldOf("mask_trained_ticks", 0L).forGetter(Visored::maskTrainedTicks),
                VisoredMask.CODEC.lenientOptionalFieldOf("mask_shape").forGetter(Visored::maskShape),
                FullHollowRecord.CODEC.lenientOptionalFieldOf("full", FullHollowRecord.NONE).forGetter(Visored::full),
                Codec.INT.lenientOptionalFieldOf("beaten", 0).forGetter(Visored::beaten)
        ).apply(instance, Visored::new));

        /** Keeps the counts from going below zero, and the mask's training within 0 and its cap; a missing shape is none. */
        public Visored {
            wounds = Math.max(0, wounds);
            losses = Math.max(0, losses);
            maskTrainedTicks = Math.max(0L, Math.min(MAX_TRAINED_TICKS, maskTrainedTicks));
            maskShape = maskShape == null ? Optional.empty() : maskShape;
            full = full == null ? FullHollowRecord.NONE : full;
        }

        /** The 5k shape: a mask with no shape of its own yet. */
        public Visored(int wounds, long lastWoundAt, long rootedAt, int losses, long duelReadyAt, long subduedAt,
                       long maskChangedAt, long maskEndsAt, long maskReadyAt, long maskTrainedTicks) {
            this(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt, maskReadyAt,
                    maskTrainedTicks, Optional.empty(), FullHollowRecord.NONE, 0);
        }

        /** The 5j shape: no mask yet. */
        public Visored(int wounds, long lastWoundAt, long rootedAt, int losses, long duelReadyAt, long subduedAt) {
            this(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, NEVER, NEVER, NEVER, 0L);
        }

        /** Whether a Hollow has taken root in the soul. */
        public boolean rooted() {
            return rootedAt != NEVER;
        }

        /** Whether its host has beaten it, which makes a soul with Shinigami power a Visored. */
        public boolean subdued() {
            return subduedAt != NEVER;
        }

        /** Whether the Hollow's mask is on. */
        public boolean masked() {
            return maskEndsAt != NEVER;
        }

        public Visored withWounds(int value) {
            return new Visored(value, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withLastWoundAt(long value) {
            return new Visored(wounds, value, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withRootedAt(long value) {
            return new Visored(wounds, lastWoundAt, value, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withLosses(int value) {
            return new Visored(wounds, lastWoundAt, rootedAt, value, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withDuelReadyAt(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, value, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withSubduedAt(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, value, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withMaskChangedAt(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, value, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withMaskEndsAt(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, value,
                    maskReadyAt, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withMaskReadyAt(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    value, maskTrainedTicks, maskShape, full, beaten);
        }

        public Visored withMaskTrainedTicks(long value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, value, maskShape, full, beaten);
        }

        public Visored withMaskShape(Optional<VisoredMask> value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, value, full, beaten);
        }

        public Visored withFull(FullHollowRecord value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, value, beaten);
        }

        public Visored withBeaten(int value) {
            return new Visored(wounds, lastWoundAt, rootedAt, losses, duelReadyAt, subduedAt, maskChangedAt, maskEndsAt,
                    maskReadyAt, maskTrainedTicks, maskShape, full, value);
        }
    }

    /**
     * The soul's Kidō: the spell it chose to cast with the Kidō key, if any (see {@link KidoLogic}), the day of
     * its last lesson from the Academy instructor, and what Tessai has taught it. Saved with the rest and read leniently, so a
     * save from before Kidō, or an unreadable field, reads as that field's default. A choice of a spell the world no longer
     * has, or the soul cannot yet cast, is kept, and the first spell it knows is cast in its place.
     *
     * @param chosen    the id of the chosen spell, or empty before the first choice
     * @param lessonDay the day ({@link KidoLogic#lessonDay}) of the last lesson, or -1 before the first
     * @param great     what Tessai has taught it
     */
    public record Kido(Optional<ResourceLocation> chosen, long lessonDay, GreatLessons great) {
        public static final Kido NONE = new Kido(Optional.empty(), -1L);

        public static final Codec<Kido> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.lenientOptionalFieldOf("chosen").forGetter(Kido::chosen),
                Codec.LONG.lenientOptionalFieldOf("lesson_day", -1L).forGetter(Kido::lessonDay),
                GreatLessons.CODEC.lenientOptionalFieldOf("great", GreatLessons.NONE).forGetter(Kido::great)
        ).apply(instance, Kido::new));

        /** A missing choice is none. */
        public Kido {
            chosen = chosen == null ? Optional.empty() : chosen;
            great = great == null ? GreatLessons.NONE : great;
        }

        /** One Tessai has taught nothing. */
        public Kido(Optional<ResourceLocation> chosen, long lessonDay) {
            this(chosen, lessonDay, GreatLessons.NONE);
        }

        public Kido withChosen(Optional<ResourceLocation> value) {
            return new Kido(value, lessonDay, great);
        }

        public Kido withLessonDay(long value) {
            return new Kido(chosen, value, great);
        }

        public Kido withGreat(GreatLessons value) {
            return new Kido(chosen, lessonDay, value);
        }
    }

    /**
     * What Tessai has taught this soul of the great Kidō ({@link KidoLessons}).
     *
     * @param taught   the spells he has taught it
     * @param task     the spell whose task it is on, or empty for none
     * @param done     how many of that task's deeds it has done
     * @param drillDay the day ({@link KidoLogic#lessonDay}) of his last drill, or -1 before the first
     */
    public record GreatLessons(Set<ResourceLocation> taught, Optional<ResourceLocation> task, int done, long drillDay) {
        public static final GreatLessons NONE = new GreatLessons(Set.of(), Optional.empty(), 0, -1L);

        public static final Codec<GreatLessons> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.listOf().<Set<ResourceLocation>>xmap(LinkedHashSet::new, List::copyOf)
                        .lenientOptionalFieldOf("taught", Set.of()).forGetter(GreatLessons::taught),
                ResourceLocation.CODEC.lenientOptionalFieldOf("task").forGetter(GreatLessons::task),
                Codec.INT.lenientOptionalFieldOf("done", 0).forGetter(GreatLessons::done),
                Codec.LONG.lenientOptionalFieldOf("drill_day", -1L).forGetter(GreatLessons::drillDay)
        ).apply(instance, GreatLessons::new));

        public GreatLessons {
            taught = taught == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(taught));
            task = task == null ? Optional.empty() : task;
            done = task.isEmpty() ? 0 : Math.max(0, done);
        }

        /** This spell taught, and its task over if it was on it. */
        public GreatLessons learn(ResourceLocation spell) {
            Set<ResourceLocation> more = new LinkedHashSet<>(taught);
            more.add(spell);
            return task.filter(spell::equals).isPresent() ? new GreatLessons(more, Optional.empty(), 0, drillDay)
                    : new GreatLessons(more, task, done, drillDay);
        }

        /** This spell's task begun, none of it done. */
        public GreatLessons begin(ResourceLocation spell) {
            return new GreatLessons(taught, Optional.of(spell), 0, drillDay);
        }

        public GreatLessons withDone(int value) {
            return new GreatLessons(taught, task, value, drillDay);
        }

        public GreatLessons withDrillDay(long value) {
            return new GreatLessons(taught, task, done, value);
        }
    }

    /**
     * The passes this soul won from the gates' keepers: for each gate, in the plan's order, the game time its pass lapses,
     * or {@link ShinigamiProgress#NEVER} for none. Read leniently gate by gate, so a missing or damaged entry is no pass.
     */
    public record Gates(long shoryumon, long shuwaimon, long hakutomon, long kokuryomon) {
        public static final Gates NONE = new Gates(NEVER, NEVER, NEVER, NEVER);

        public static final Codec<Gates> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.lenientOptionalFieldOf("shoryumon", NEVER).forGetter(Gates::shoryumon),
                Codec.LONG.lenientOptionalFieldOf("shuwaimon", NEVER).forGetter(Gates::shuwaimon),
                Codec.LONG.lenientOptionalFieldOf("hakutomon", NEVER).forGetter(Gates::hakutomon),
                Codec.LONG.lenientOptionalFieldOf("kokuryomon", NEVER).forGetter(Gates::kokuryomon)
        ).apply(instance, Gates::new));

        /** When this gate's pass lapses (0 to 3, in the plan's order), or {@code NEVER}, for any other number too. */
        public long until(int gate) {
            return switch (gate) {
                case 0 -> shoryumon;
                case 1 -> shuwaimon;
                case 2 -> hakutomon;
                case 3 -> kokuryomon;
                default -> NEVER;
            };
        }

        /** These passes with this gate's lapsing then: one entry a gate, so a second win there renews the first. */
        public Gates withUntil(int gate, long value) {
            return new Gates(gate == 0 ? value : shoryumon, gate == 1 ? value : shuwaimon,
                    gate == 2 ? value : hakutomon, gate == 3 ? value : kokuryomon);
        }
    }

    /**
     * A soul's place in the Gotei 13: its division, its seat, the order it has out and what a day still allows it. Saved
     * with the rest and read leniently key by key, so a save from before the divisions reads as {@link #NONE}. The rules
     * are in the class of the same name.
     *
     * @param division   the number of its {@link Division}, 1 to 13, or 0 for none
     * @param seat       its seat, 20 up to 3, or 2 for its lieutenant and 1 for its captain, or 0 for a member without one
     * @param served     orders finished since its last step up
     * @param order      the order it has out, if any
     * @param day        the day its orders were counted on
     * @param taken      how many orders it took on that day
     * @param movedDay   the day it last changed division
     * @param boutDay    the day of its last bout for a seat
     * @param lastCommon the kind of the last order that any division might have given it, or empty before the first
     * @param dutyNext   whether its next order is its own division's duty, as the first is
     */
    public record Gotei(int division, int seat, int served, Order order, long day, int taken, long movedDay, long boutDay,
                        String lastCommon, boolean dutyNext) {
        /**
         * A lower number is the higher seat. The two posts have numbers in saves and in the operator's command alone:
         * nobody is called First or Second Seat, but captain or lieutenant.
         */
        public static final int CAPTAIN = 1, LIEUTENANT = 2, THIRD_SEAT = 3, LOWEST_SEAT = 20;

        public static final Gotei NONE = new Gotei(0, 0, 0, Order.NONE, NEVER, 0, NEVER, NEVER, "", true);

        public static final Codec<Gotei> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.lenientOptionalFieldOf("division", 0).forGetter(Gotei::division),
                Codec.INT.lenientOptionalFieldOf("seat", 0).forGetter(Gotei::seat),
                Codec.INT.lenientOptionalFieldOf("served", 0).forGetter(Gotei::served),
                Order.CODEC.lenientOptionalFieldOf("order", Order.NONE).forGetter(Gotei::order),
                Codec.LONG.lenientOptionalFieldOf("day", NEVER).forGetter(Gotei::day),
                Codec.INT.lenientOptionalFieldOf("taken", 0).forGetter(Gotei::taken),
                Codec.LONG.lenientOptionalFieldOf("moved_day", NEVER).forGetter(Gotei::movedDay),
                Codec.LONG.lenientOptionalFieldOf("bout_day", NEVER).forGetter(Gotei::boutDay),
                Codec.STRING.lenientOptionalFieldOf("last_common", "").forGetter(Gotei::lastCommon),
                Codec.BOOL.lenientOptionalFieldOf("duty_next", true).forGetter(Gotei::dutyNext)
        ).apply(instance, Gotei::new));

        /** A division or a seat that is none reads as none, and outside a division there is no seat, service or order. */
        public Gotei {
            boolean member = Division.of(division) != null;
            division = member ? division : 0;
            seat = member && seat >= CAPTAIN && seat <= LOWEST_SEAT ? seat : 0;
            served = member ? Math.max(0, served) : 0;
            order = member && order != null ? order : Order.NONE;
            taken = Math.max(0, taken);
            lastCommon = lastCommon == null ? "" : lastCommon;
        }

        /** This record in that division and seat, with nothing served there yet and no order out. */
        public Gotei at(Division division, int seat) {
            return new Gotei(division.number(), seat, 0, Order.NONE, day, taken, movedDay, boutDay, lastCommon, dutyNext);
        }

        /** This record moved to another division on this day, which its next move is counted from. */
        public Gotei movedOn(long day) {
            return new Gotei(division, seat, served, order, this.day, taken, day, boutDay, lastCommon, dutyNext);
        }

        /** This record out of its division, with nothing kept but the days it counts by and what was taken on one. */
        public Gotei resigned() {
            return new Gotei(0, 0, 0, Order.NONE, day, taken, movedDay, boutDay, "", true);
        }

        /** This record with this order out, in place of any it had. */
        public Gotei withOrder(Order order) {
            return new Gotei(division, seat, served, order, day, taken, movedDay, boutDay, lastCommon, dutyNext);
        }

        /** This record with this day's try for a seat used up. */
        public Gotei boutOn(long day) {
            return new Gotei(division, seat, served, order, this.day, taken, movedDay, day, lastCommon, dutyNext);
        }

        /** How many orders were taken on this day. */
        public int takenOn(long day) {
            return day == this.day ? taken : 0;
        }

        /** This record with one more order taken on this day, of this kind that any division gives. A duty is next. */
        public Gotei withTaken(long day, String kind) {
            return new Gotei(division, seat, served, order, day, takenOn(day) + 1, movedDay, boutDay, kind, true);
        }

        /** This record with one more order taken on this day, its division's duty. One that any division gives is next. */
        public Gotei withDuty(long day) {
            return new Gotei(division, seat, served, order, day, takenOn(day) + 1, movedDay, boutDay, lastCommon, false);
        }

        /** This record with its order done: none out, and one more towards the next seat. */
        public Gotei withServed() {
            return new Gotei(division, seat, served + 1, Order.NONE, day, taken, movedDay, boutDay, lastCommon, dutyNext);
        }

        /**
         * An order out. Its kind is saved by name, so kinds may come and go without one being read as another.
         *
         * @param kind  the kind's name, or empty for no order
         * @param need  how many it asks for
         * @param done  how many of them are done
         * @param state what more its kind has to remember, one number of its own
         */
        public record Order(String kind, int need, int done, int state) {
            public static final Order NONE = new Order("", 0, 0, 0);

            public static final Codec<Order> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.lenientOptionalFieldOf("kind", "").forGetter(Order::kind),
                    Codec.INT.lenientOptionalFieldOf("need", 0).forGetter(Order::need),
                    Codec.INT.lenientOptionalFieldOf("done", 0).forGetter(Order::done),
                    Codec.INT.lenientOptionalFieldOf("state", 0).forGetter(Order::state)
            ).apply(instance, Order::new));

            /** One of no kind, or that asks for nothing, is none, and no more is done than it asks. */
            public Order {
                boolean out = kind != null && !kind.isBlank() && need > 0;
                kind = out ? kind : "";
                need = out ? need : 0;
                done = out ? Math.max(0, Math.min(need, done)) : 0;
                state = out ? state : 0;
            }
        }
    }
}
