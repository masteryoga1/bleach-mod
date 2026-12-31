package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.entity.RoyalArt;
import io.github.masteryoga1.bleach.entity.RoyalGuard;
import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.entity.StageFighter;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.OfficerKeeper;
import io.github.masteryoga1.bleach.world.RoyalKeeper;
import io.github.masteryoga1.bleach.zanpakuto.BankaiLook;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/**
 * A sparring bout between a soul that asks for one, the asker, and an officer of the Gotei 13: the mod's own, as canon
 * shows none. The two take their marks, five seconds are counted, and it runs until one of its {@link End}s. Nobody dies of
 * it: he yields at his floor, and the blow that would bring the asker down does nothing. No wall stands about it, but nobody
 * else harms either of the two. It hangs on the asker's own tick, and {@link DivisionOfficer} does the fighting.
 *
 * <p>One that a member asks its own hall's officer for ({@link #beginForSeat}) is for the seat above its own, once a day: a
 * Fourth Seat's for the Third, and a Third's for the lieutenant's post, against a stronger officer, who wants to see four
 * {@link Art}s before he yields. In the Eleventh he wants none, and the sword alone harms him. One that an operator begins
 * ({@link #begin}) wins nothing, and takes no day's try.
 *
 * <p>The captain's test is the same with the Captain-Commander, for a Third Seat or a lieutenant of any division but his. He
 * wants a Bankai, and a blow landed in it: once he has seen that and is down to his floor, he says that it is enough. The
 * one kept in the First's hall takes the soul to the top of Sōkyoku Hill for it, where two captains watch.
 *
 * <p>The five of the Royal Guard cross blades with whoever asks, of any kind ({@link #beginRoyal}), as often as it likes and
 * by arts of their own ({@link RoyalArt}). What a soul has of beating one is {@link RoyalGifts}' to say.
 *
 * <p>A fight on a stage ({@link StageFighter}) is one too, with one of Xcution in a game of Yukio's ({@link XcutionGame}) or with one
 * of the Visored under their warehouse ({@link VisoredGame}): see {@link #beginGame}.
 */
public final class Bout {
    private static final String WORDS = "message.bleach.gotei.bout.", REFUSED = "commands.bleach.gotei.bout.";
    private static final int SECOND_TICKS = 20, COUNT_TICKS = 5 * SECOND_TICKS;
    /** How near an officer must be to be chosen, and how far from the middle of the bout the asker may go, in blocks. */
    private static final double NEAR = 16.0, FAR = 20.0, FAR_ON_THE_HILL = 40.0, FAR_IN_THE_PALACE = 32.0,
            FAR_ON_A_STAGE = 60.0;
    /** How long the asker may be farther off than that before it has forfeited. */
    private static final int STRAY_TICKS = 3 * SECOND_TICKS;
    /** The asker's health at which a blow of his would lose it the bout. */
    private static final float LOSS_HEALTH = 2.0F;
    /** How much stronger he is in a bout for the lieutenant's post, in health and in blow. */
    private static final double LIEUTENANT_STRENGTH = 1.2;
    /** How long after a flash step a blow still comes of it. */
    private static final int STEP_TICKS = SECOND_TICKS;

    /** Every bout under way, by its asker's UUID. Server thread only. */
    private static final Map<UUID, Bout> BOUTS = new HashMap<>();

    /**
     * What came of asking for a bout: it began, or why it did not. From STRANGER on, the reasons are those against one that
     * wins a seat, a lack of the member's or a post that is not to be had, and no command is ever answered with them. The
     * last three are against the captain's test alone.
     */
    public enum Start {
        STARTED, OFF, PEACEFUL, WATCHING, ALREADY, BANKAI_TRIAL, FIELD_TRIAL, INNER_HOLLOW, JINZEN, UNFIT, NO_OFFICER,
        TAKEN, STRANGER, LOW_SEAT, HIGH_SEAT, ORDERS, DAY_SPENT, NO_BLADE, HELD, CANON, FIRST, NO_BANKAI, NO_GROUND;

        /** The reason a command gives. */
        public String key() {
            return REFUSED + name().toLowerCase(Locale.ROOT);
        }

        /** The reason an officer gives, as his words' key ends: whatever else has the asker, he has one line for. */
        public String said() {
            return "bout." + (compareTo(ALREADY) >= 0 && compareTo(JINZEN) <= 0 || this == NO_OFFICER ? "busy"
                    : name().toLowerCase(Locale.ROOT));
        }
    }

    /** How a bout ended, which the asker is told in a line of its own. Any end after OVER broke it off. */
    public enum End {
        WON, LOST, OVER, STRAYED, LEFT, DIED, UNFIT, TAKEN_OVER, ELSEWHERE, GONE, CALLED_OFF;

        public boolean brokenOff() {
            return compareTo(OVER) > 0;
        }

        /** Whether it uses up the day's try: every end does but the two the asker had no hand in. */
        public boolean spent() {
            return this != GONE && this != CALLED_OFF;
        }

        public String key() {
            return WORDS + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What a bout for a post asks to see: the lieutenant's the first four, each once and in any order, and one blow may be
     * two of them; the captain's test a BANKAI, or a SHIKAI of a spirit that gives no Bankai.
     */
    public enum Art {
        BLADE, HAND, KIDO, STEP, BANKAI, SHIKAI
    }

    /** The player object that asked: a respawn or a way out of the End makes another, which breaks the bout off. */
    private final Player asker;
    private final SparringShinigami officer;
    /** Whether he is none of the Gotei 13's, who asks nobody for its leave, and whether it is a fight on a stage. */
    private final boolean free, game;
    private final Vec3 middle;
    private long startsAt, endsAt;
    /** The seat it is for, or 0 for none, and the day it was asked for on. */
    private final int seat;
    private final long day;
    /** Where the asker served as it asked: its division, or null for none, and its seat there. */
    @Nullable
    private final Division division;
    private final int from;
    /** Whether it is on Sōkyoku Hill, and the two captains who watch it there, in the order they speak: none elsewhere. */
    private final boolean hill;
    private final List<DivisionOfficer> witnesses;
    /** What the asker still owes besides beating him down: nothing, but in a bout for a post. */
    private final Set<Art> owed;
    /** Whether the count is over, and whether he has said on his floor what is still owed. */
    private boolean running, held;
    /** When the asker was last near enough. */
    private long nearAt;
    @Nullable
    private End end;

    private Bout(Player asker, SparringShinigami officer, Vec3 middle, List<DivisionOfficer> witnesses, int seat, long day,
                 long now) {
        this.asker = asker;
        this.officer = officer;
        this.free = isFree(officer);
        this.game = officer instanceof StageFighter;
        this.middle = middle;
        this.hill = !witnesses.isEmpty();
        this.witnesses = witnesses;
        this.seat = seat;
        this.day = day;
        SoulData data = SoulLogic.get(asker);
        this.division = Gotei.division(data);
        this.from = Gotei.record(data).seat();
        this.owed = isTest() ? EnumSet.of(givesNoBankai(asker, data) ? Art.SHIKAI : Art.BANKAI)
                : seat == ShinigamiProgress.Gotei.LIEUTENANT && !swordAlone() ? EnumSet.range(Art.BLADE, Art.STEP)
                : EnumSet.noneOf(Art.class);
        this.startsAt = now + COUNT_TICKS;
        this.endsAt = startsAt + BleachConfig.get(BleachConfig.BOUT_SECONDS) * (long) SECOND_TICKS;
        this.nearAt = now;
    }

    /**
     * The guard first of all, as nothing a stranger does may count, and the loss last, as in a {@link BankaiTrial}. What a
     * blow strikes off is known before his floor, lowest of all, asks whether he yields.
     */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGHEST, Bout::onIncomingDamage);
        bus.addListener(EventPriority.LOW, Bout::onHisDamagePre);
        bus.addListener(EventPriority.LOWEST, Bout::onDamagePre);
        bus.addListener(Bout::onEffect);
        bus.addListener(Bout::onDeath);
        bus.addListener(Bout::onLoggedOut);
        bus.addListener(Bout::onServerStopping);
    }

    /** The bout this body is in, as its asker or its officer, or null. Server side. */
    @Nullable
    public static Bout of(@Nullable Entity body) {
        Entity asker = body instanceof SparringShinigami officer ? officer.foe() : body;
        return asker == null ? null : BOUTS.get(asker.getUUID());
    }

    /** Whether the count is over: only then do the two harm each other. */
    public boolean running() {
        return running;
    }

    /** How it ended, or null while it lasts. */
    @Nullable
    public End end() {
        return end;
    }

    /** Whether this soul's arts leave every block alone, for the hill to be left as it was: while it is tested up there. A stage too. */
    public static boolean sparesTheGround(Player soul) {
        Bout bout = BOUTS.get(soul.getUUID());
        return bout != null && (bout.hill || bout.game) || Duel.of(soul) != null;
    }

    /** What the asker has yet to land; for the tests. */
    public Set<Art> owed() {
        return Set.copyOf(owed);
    }

    /** Whether nothing but the sword harms him: in the Eleventh, for the lieutenant's post. */
    private boolean swordAlone() {
        return seat == ShinigamiProgress.Gotei.LIEUTENANT && division == Division.ELEVENTH;
    }

    /** Whether it is the captain's test. */
    private boolean isTest() {
        return seat == ShinigamiProgress.Gotei.CAPTAIN;
    }

    /** Whether this soul knows a spirit that has no Bankai to give, so that its Shikai is asked for: the mod's own rule. */
    private static boolean givesNoBankai(Player asker, SoulData data) {
        return data.zanpakuto().named() && ZanpakutoSpirits.givesNoBankai(asker.level(), data.zanpakuto().spirit());
    }

    // ---- The start ----

    /** The officer nearest this player, near enough to be asked, or null. The Captain-Commander is none, however near. */
    @Nullable
    public static DivisionOfficer officerNear(Player asker) {
        return asker.level().getEntitiesOfClass(DivisionOfficer.class, asker.getBoundingBox().inflate(NEAR),
                        officer -> officer.person() == DivisionOfficer.Person.NOBODY).stream()
                .min(Comparator.comparingDouble(asker::distanceToSqr)).orElse(null);
    }

    /** Why this soul may have no bout with this officer now, or null when it may. Changes nothing. Server side. */
    @Nullable
    public static Start refusal(Player asker, @Nullable SparringShinigami officer, long now) {
        SoulData data = SoulLogic.get(asker);
        boolean free = isFree(officer);
        return !free && !Gotei.enabled() ? Start.OFF
                : asker.level().getDifficulty() == Difficulty.PEACEFUL ? Start.PEACEFUL
                : !asker.isAlive() || asker.isSpectator() || asker.isCreative() ? Start.WATCHING
                : BOUTS.containsKey(asker.getUUID()) ? Start.ALREADY
                : busy(asker, data) != null ? busy(asker, data)
                : free ? !SoulLogic.isAware(data) || VisoredLogic.takenOver(data) ? Start.UNFIT : officer.foe() != null ? Start.TAKEN : null
                : !Gotei.mayServe(data, now) ? Start.UNFIT
                : officer == null || !officer.isAlive() || officer.level() != asker.level() ? Start.NO_OFFICER
                : officer.foe() != null ? Start.TAKEN : null;
    }

    /** Whether this one is none of the Gotei 13's: one of the Royal Guard, of Xcution or of the Visored. */
    private static boolean isFree(@Nullable SparringShinigami body) {
        return body instanceof RoyalGuard || body instanceof StageFighter;
    }

    /** What else has this soul, which leaves it no bout, or null. */
    @Nullable
    static Start busy(Player asker, SoulData data) {
        return BankaiTrial.trial(asker.getUUID()) != null ? Start.BANKAI_TRIAL
                : FieldTrialEvents.running(asker) ? Start.FIELD_TRIAL
                : VisoredEvents.isDuelling(asker) ? Start.INNER_HOLLOW
                : JinzenLogic.isSitting(asker, data) ? Start.JINZEN : null;
    }

    /**
     * Why this soul may have no bout with this officer for the seat above its own, or with the Captain-Commander for its
     * division's captaincy, on this day (the lesson's, {@link KidoLogic#lessonDay}), or null when it may: first whether he
     * has that seat to give, then what it lacks itself, then the same as for any bout. Changes nothing.
     */
    @Nullable
    public static Start seatRefusal(Player asker, DivisionOfficer officer, long day, long now) {
        SoulData data = SoulLogic.get(asker);
        Division division = Gotei.division(data);
        boolean test = officer.person() == DivisionOfficer.Person.YAMAMOTO;
        int seat = Gotei.record(data).seat(), won = wonBy(officer, seat);
        // Six captains' word stands for a high seat and for orders served.
        boolean word = test && CaptainGame.vouchedFor(data);
        Start post = division != null && won < seat && Gotei.isPost(won) ? postRefusal(asker, division, won) : null;
        return !Gotei.enabled() ? Start.OFF
                : division == null || !test && division != officer.division() ? Start.STRANGER
                : test && division == Division.FIRST ? Start.FIRST
                : seat == 0 || !word && seat > (test ? ShinigamiProgress.Gotei.THIRD_SEAT : Orders.HIGHEST_SEAT) ? Start.LOW_SEAT
                : seat == won || !test && Gotei.isPost(seat) ? Start.HIGH_SEAT
                : post != null ? post
                : !word && Orders.leftForBout(data) > 0 ? Start.ORDERS
                : test && !data.zanpakuto().bankai().achieved() && !givesNoBankai(asker, data) ? Start.NO_BANKAI
                : Gotei.record(data).boutDay() == day ? Start.DAY_SPENT
                : !KidoLogic.bladeAtHand(asker) ? Start.NO_BLADE : refusal(asker, officer, now);
    }

    /** The seat a member in this one may win of him: the next above it, but of the Captain-Commander always a captain's. */
    private static int wonBy(DivisionOfficer officer, int seat) {
        return officer.person() == DivisionOfficer.Person.YAMAMOTO ? ShinigamiProgress.Gotei.CAPTAIN : seat - 1;
    }

    /** Why nobody may win this post now: canon's holder keeps it, or a player who serves. Else null. */
    @Nullable
    private static Start postRefusal(Player asker, Division division, int seat) {
        DivisionPosts.Post post = new DivisionPosts.Post(division, seat);
        MinecraftServer server = asker.level().getServer();
        return Gotei.closed(post) ? Start.CANON
                : DivisionPosts.get(server).open(post, BossLedger.now(server)) ? null : Start.HELD;
    }

    /** Begins this soul's bout with this officer, for nothing but itself, or says why not ({@link #refusal}). */
    public static Start begin(Player asker, @Nullable DivisionOfficer officer, long now) {
        Start refusal = refusal(asker, officer, now);
        return refusal != null ? refusal : begin(asker, officer, 0, ShinigamiProgress.NEVER, now);
    }

    /**
     * Begins this member's bout for the seat above its own, or its captain's test, or says why not ({@link #seatRefusal}).
     * The day's try is taken when it ends, and not before: so one that a stop or a crash of the server cuts short has cost
     * nothing.
     */
    public static Start beginForSeat(Player asker, DivisionOfficer officer, long day, long now) {
        Start refusal = seatRefusal(asker, officer, day, now);
        return refusal != null ? refusal
                : begin(asker, officer, wonBy(officer, Gotei.record(SoulLogic.get(asker)).seat()), day, now);
    }

    /** Begins this soul's bout with one of the Royal Guard, or says why not ({@link #refusal}). */
    public static Start beginRoyal(Player asker, RoyalGuard guard, long now) {
        Start refusal = refusal(asker, guard, now);
        return refusal != null ? refusal : begin(asker, guard, 0, ShinigamiProgress.NEVER, now);
    }

    /** Begins this soul's fight with this {@link StageFighter}, both of them on their marks already: {@link XcutionGame} has seen to it. */
    static Start beginGame(Player asker, SparringShinigami foe, long now) {
        return begin(asker, foe, 0, ShinigamiProgress.NEVER, now);
    }

    /**
     * Sets each on its mark, in his yard or, for the test, on the hill, facing the other. With none open in the yard, or with
     * an officer who was summoned, both stay where they are; with none on the hill there is no test.
     */
    private static Start begin(Player asker, SparringShinigami body, int seat, long day, long now) {
        boolean test = seat == ShinigamiProgress.Gotei.CAPTAIN, hill = test && body instanceof DivisionOfficer officer && OfficerKeeper.isCommander(officer);
        List<Vec3> marks = body instanceof RoyalGuard guard ? RoyalKeeper.openMarks(guard)
                : body instanceof DivisionOfficer officer ? hill ? OfficerKeeper.hillMarks(officer) : OfficerKeeper.openMarks(officer) : List.of();
        if (hill && marks.isEmpty()) {
            return Start.NO_GROUND;
        }
        Vec3 his = marks.isEmpty() ? body.position() : marks.get(0);
        Vec3 theirs = marks.isEmpty() ? asker.position() : marks.get(1);
        // Before he is moved: he goes back to where he stands now.
        double strength = seat == ShinigamiProgress.Gotei.LIEUTENANT ? LIEUTENANT_STRENGTH : 1.0;
        boolean royal = body instanceof RoyalGuard;
        StageFighter player = body instanceof StageFighter fighter ? fighter : null;
        body.takeUp(asker, test ? BleachConfig.get(BleachConfig.COMMANDER_HEALTH) : royal ? BleachConfig.get(BleachConfig.ROYAL_HEALTH)
                        : player != null ? player.stageHealth() : strength,
                test ? BleachConfig.get(BleachConfig.COMMANDER_BLOW) : royal ? BleachConfig.get(BleachConfig.ROYAL_BLOW)
                        : player != null ? player.stageBlow() : strength);
        if (!marks.isEmpty() && asker.level() instanceof ServerLevel level) {
            body.moveTo(his.x, his.y, his.z, facing(his, theirs), 0.0F);
            asker.teleportTo(level, theirs.x, theirs.y, theirs.z, Set.of(), facing(theirs, his), 0.0F);
        }
        Vec3 middle = his.lerp(theirs, 0.5);
        List<DivisionOfficer> witnesses = new ArrayList<>();
        if (hill) {
            ServerLevel level = (ServerLevel) body.level();
            // As a portal does: held loaded for fifteen seconds, by when the asker's own coming has taken over.
            BlockPos at = body.blockPosition();
            level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(at), 3, at);
            for (DivisionOfficer.Person person : List.of(DivisionOfficer.Person.KYORAKU, DivisionOfficer.Person.UKITAKE)) {
                DivisionOfficer witness = new DivisionOfficer(ModEntities.DIVISION_OFFICER.get(), level);
                Vec3 mark = marks.get(2 + witnesses.size());
                witness.setPerson(person);
                witness.moveTo(mark.x, mark.y, mark.z, facing(mark, middle), 0.0F);
                level.addFreshEntity(witness);
                witnesses.add(witness);
            }
        }
        Bout bout = new Bout(asker, body, middle, witnesses, seat, day, now);
        BOUTS.put(asker.getUUID(), bout);
        bout.showTime(bout.startsAt);
        bout.tell(bout.waitsForTheGround() ? "coming" : "count", bout.startsAt, now);
        asker.sendSystemMessage(Component.translatable(WORDS + (test ? "begun.test" : "begun"), body.getDisplayName(),
                VisoredLogic.secondsUntil(bout.endsAt, bout.startsAt)).withStyle(ChatFormatting.GRAY));
        if (test) {
            bout.say(bout.owed.contains(Art.SHIKAI) ? "shikai" : "bankai");
        } else if (seat == ShinigamiProgress.Gotei.LIEUTENANT) {
            bout.say(bout.swordAlone() ? "badge.eleventh" : "badge");
        } else if (seat != 0 && bout.division == Division.ELEVENTH) {
            // Where a fight of one against one is loved best.
            bout.say("eleventh");
        }
        return Start.STARTED;
    }

    private static float facing(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    // ---- Its ticks ----

    /** Each server tick of a living player in a bout: an end that is due ends it, else the count or the clock goes on. */
    public static void tick(Player player, SoulData data, long now) {
        Bout bout = BOUTS.get(player.getUUID());
        if (bout == null) {
            return;
        }
        double far = bout.hill ? FAR_ON_THE_HILL : bout.game ? FAR_ON_A_STAGE : bout.free ? FAR_IN_THE_PALACE : FAR;
        boolean away = player.position().distanceToSqr(bout.middle) > far * far;
        bout.nearAt = away ? bout.nearAt : now;
        End due = bout.due(player, data, away, now);
        if (due != null) {
            bout.end(data, due);
        } else if (now < bout.startsAt) {
            if (bout.waitsForTheGround()) {
                long later = now + 1L + COUNT_TICKS - bout.startsAt;
                bout.startsAt += later;
                bout.endsAt += later;
                if (now % SECOND_TICKS == 0) {
                    bout.tell("coming", bout.startsAt, now);
                }
            } else if ((bout.startsAt - now) % SECOND_TICKS == 0) {
                bout.tell("count", bout.startsAt, now);
            }
        } else {
            bout.run(away, now);
        }
    }

    /**
     * Whether the hill, or the stage, does not tick yet about him, as when nobody was near it: until it does nobody there can be seen or
     * move, so the five seconds are counted from then.
     */
    private boolean waitsForTheGround() {
        return (hill || game) && officer.level() instanceof ServerLevel level
                && !level.isPositionEntityTicking(officer.blockPosition());
    }

    /**
     * The end this tick brings, or null: the asker's own come before the officer's, so that one who goes so far that his
     * chunk is dropped has strayed, and has not lost him. A member that an operator moves from the place it asked in has
     * nothing left to win.
     */
    @Nullable
    private End due(Player player, SoulData data, boolean away, long now) {
        return !free && !Gotei.enabled() || player.level().getDifficulty() == Difficulty.PEACEFUL ? End.CALLED_OFF
                : player != asker || player.level() != officer.level() || player.isSpectator() || player.isCreative()
                ? End.LEFT
                : VisoredLogic.takenOver(data) ? End.TAKEN_OVER
                : !free && !Gotei.mayServe(data, now) && !(spent(data, now) && officer.isAlive() && officer.beaten()) ? End.UNFIT
                : seat != 0 && (Gotei.division(data) != division || Gotei.record(data).seat() != from) ? End.CALLED_OFF
                : busy(player, data) != null ? End.ELSEWHERE
                : away && (now - nearAt >= STRAY_TICKS || !officer.isAlive()) ? End.STRAYED
                : !officer.isAlive() ? End.GONE
                : officer.beaten() ? End.WON
                : now >= endsAt ? End.OVER : null;
    }

    /** Whether its power went out with a blow, as with Mugetsu, which may have been the one that won it the bout. */
    private static boolean spent(SoulData data, long now) {
        return ShinigamiLogic.isPowerLent(data, now) && !VisoredLogic.takenOver(data) && Gotei.outsider(data) == null;
    }

    private void run(boolean away, long now) {
        if (!running) {
            running = true;
            officer.fight();
            tell("start", now, now);
            hear(0);
        }
        if ((endsAt - now) % SECOND_TICKS == 0) {
            showTime(now);
        }
        if (away && (now - nearAt) % SECOND_TICKS == 1) {
            tell("away", nearAt + STRAY_TICKS, now);
        }
    }

    /** His bar: his name, or in the test his measure, and the time left, or, while something is owed, what that is. */
    private void showTime(long now) {
        officer.bar().rename(Component.translatable("bossbar.bleach." + (isTest() ? "captains_test" : "gotei_bout")
                        + (owed.isEmpty() ? "" : ".owed"),
                owed.isEmpty() ? officer.barName() : owedNames(), VisoredLogic.secondsUntil(endsAt, now)));
    }

    private Component owedNames() {
        return ComponentUtils.formatList(owed,
                art -> Component.translatable(WORDS + "art." + art.name().toLowerCase(Locale.ROOT)));
    }

    /** A line on the asker's action bar, with the seconds left until this time; a stage has words of its own. */
    private void tell(String last, long until, long now) {
        asker.displayClientMessage(Component.translatable((officer instanceof StageFighter fighter ? fighter.stageWords() : WORDS) + last, VisoredLogic.secondsUntil(until, now))
                .withStyle(ChatFormatting.YELLOW), true);
    }

    /** A line of his to the asker in chat, under his name, as a player's own words are shown; in the test, one of its own. */
    private void say(String last, Object... about) {
        say(officer, last, about);
    }

    private void say(SparringShinigami who, String last, Object... about) {
        asker.sendSystemMessage(Component.translatable("chat.type.text", who.getDisplayName(),
                Component.translatable(WORDS + "says." + (isTest() ? "test." : "") + last, about)));
    }

    /** The one line of the first witness, as it starts, or of the second, once it is fought to its end; if they watch. */
    private void hear(int witness) {
        if (hill) {
            DivisionOfficer who = witnesses.get(witness);
            say(who, who.person().name().toLowerCase(Locale.ROOT));
        }
    }

    // ---- What is owed ----

    /** Whether he yields, now that a blow has him on his floor: not while something is owed, which he says once. */
    public boolean yields() {
        if (!owed.isEmpty() && !held) {
            held = true;
            say("owed", owedNames());
        }
        return owed.isEmpty();
    }

    /**
     * What a blow of this soul's shows of what a lieutenant should have, and a captain. Nothing else that harms him shows
     * any of the first four: another weapon, an arrow, a released sword's art or a Visored's Cero.
     * <ul>
     * <li>BLADE: a swing of a zanpakutō in its main hand, sealed or released, whoever's it is; so also of the hilt that
     *     Senbonzakura and Haineko leave there in Shikai.</li>
     * <li>HAND: a swing with nothing in that hand, or with Senbonzakura Kageyoshi, which nobody sees there and which is no
     *     blade's blow then. Suzumebachi's sting is worn on the hand, so its blow is both.</li>
     * <li>KIDO: a Hadō's harm, however it was cast. No ward and no bind harms, and the fire a Hadō leaves is nobody's.</li>
     * <li>STEP: any of its blows soon after a flash step ({@link #followsStep}), but not what its armour's thorns do.</li>
     * <li>BANKAI, SHIKAI: any harm of its own, a swing's or an art's, while its own sword is released so in its main hand,
     *     but not a Hadō's, nor what its armour's thorns do.</li>
     * </ul>
     */
    private static Set<Art> arts(Player asker, DamageSource source) {
        Set<Art> arts = EnumSet.noneOf(Art.class);
        ItemStack held = asker.getMainHandItem();
        ZanpakutoBlade blade = ZanpakutoItem.blade(held);
        if (blade.released() && ZanpakutoLogic.isOwnBlade(held, asker) && !source.is(DamageTypes.THORNS)
                && !source.is(KidoEvents.HADO)) {
            arts.add(BankaiForms.inBankai(asker, SoulLogic.get(asker)) ? Art.BANKAI : Art.SHIKAI);
        }
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == asker) {
            boolean unseen = BankaiLook.of(held) == BankaiLook.SENBONZAKURA_KAGEYOSHI;
            if (held.is(BleachTags.ZANPAKUTO) && !unseen) {
                arts.add(Art.BLADE);
            }
            if (held.isEmpty() || unseen || blade.released()
                    && blade.spirit().equals(Optional.of(ZanpakutoSpirits.SUZUMEBACHI.location()))) {
                arts.add(Art.HAND);
            }
        }
        if (source.is(KidoEvents.HADO)) {
            arts.add(Art.KIDO);
        }
        if (!source.is(DamageTypes.THORNS)
                && followsStep(SoulLogic.get(asker).lastFlashStepAt, asker.level().getGameTime())) {
            arts.add(Art.STEP);
        }
        return arts;
    }

    /** Whether a blow at this time comes within a second of a flash step taken at that one; public for the tests. */
    public static boolean followsStep(long stepped, long now) {
        return stepped <= now && stepped >= now - STEP_TICKS;
    }

    /** What a blow of the asker's that would harm him strikes off: also one on his floor, where it takes nothing. */
    private static void onHisDamagePre(LivingDamageEvent.Pre event) {
        Bout bout = event.getEntity() instanceof SparringShinigami his ? of(his) : null;
        if (bout != null && event.getSource().getEntity() == bout.asker && event.getNewDamage() > 0.0F
                && bout.owed.removeAll(arts(bout.asker, event.getSource()))) {
            bout.showTime(bout.asker.level().getGameTime());
        }
    }

    // ---- Its ends ----

    /** Ends it, once: off the table first, then the officer as he was, the asker's line, and what a seat's bout brings. */
    private void end(SoulData data, End how) {
        if (BOUTS.remove(asker.getUUID(), this)) {
            end = how;
            officer.standDown();
            if (free && !asker.onGround()) {
                // Thrown up a moment ago, it comes down with nothing to spare it any more.
                asker.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60));
            }
            if (hill) {
                // His hall may not be loaded. He is made anew on his dais at the keeper's next look; the asker stays here, by
                // the hill's own stair, as one that has logged out or died could not be taken back.
                officer.discard();
                witnesses.forEach(Entity::discard);
            }
            asker.sendSystemMessage(Component.translatable(how.key() + (isTest() && how == End.WON ? ".test" : ""),
                    officer.getDisplayName())
                    .withStyle(how == End.WON ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            if (seat != 0) {
                settle(data, how);
            } else if (officer instanceof RoyalGuard guard && !how.brokenOff()) {
                RoyalGifts.fought(guard, asker, data, how);
            } else if (officer instanceof StageFighter foe) {
                foe.stageOver(asker, data, how);
            }
        }
    }

    /**
     * The day's try, if this end uses it up, the officer's word on a bout fought to its end, and the seat of a winner. One
     * who wins a post that has gone to another meanwhile is told so, and keeps the try. The data is the soul's as it is now,
     * which may have another player object since.
     */
    private void settle(SoulData data, End how) {
        boolean post = how == End.WON && Gotei.isPost(seat), gone = post && !claim();
        if (how.spent() && !gone) {
            Gotei.setRecord(data, Gotei.record(data).boutOn(day));
        }
        if (!how.brokenOff()) {
            say(gone ? "gone" : how.name().toLowerCase(Locale.ROOT) + (post && !isTest() ? ".badge" : ""));
            hear(1);
        }
        if (how == End.WON && !gone) {
            Orders.raise(asker, data, seat);
        }
    }

    /** Enters the asker for the post it has won if that is still to be had, and says whether it was: in one step. */
    private boolean claim() {
        boolean free = postRefusal(asker, division, seat) == null;
        if (free) {
            MinecraftServer server = asker.level().getServer();
            DivisionPosts.get(server).take(new DivisionPosts.Post(division, seat), asker.getUUID(),
                    asker.getGameProfile().getName(), BossLedger.now(server));
        }
        return free;
    }

    /** Ends this player's bout, and says whether it had one; public for an operator's word. */
    public static boolean end(Player asker, End how) {
        Bout bout = BOUTS.get(asker.getUUID());
        if (bout != null) {
            bout.end(SoulLogic.get(asker), how);
        }
        return bout != null;
    }

    /**
     * Whose blow counts: the two harm each other while the bout runs and he is not beaten yet, and neither harms or is
     * harmed by anyone else, be it the asker's own pet or spirit. Nor does fire burn either, whoever lit it, as it names
     * nobody. A fall, but in a bout with one of the Royal Guard, whose arts throw, the void and the asker's own misfires
     * still hurt it. Where the sword alone harms him, the asker learns
     * that from the first other blow.
     */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity body = event.getEntity();
        Entity from = event.getSource().getEntity();
        if (BOUTS.isEmpty() || body.level().isClientSide() || body == from) {
            return;
        }
        Bout struck = of(body), striking = of(from);
        if (from == null ? struck != null && (event.getSource().is(DamageTypeTags.IS_FIRE) || struck.free && event.getSource().is(DamageTypeTags.IS_FALL))
                : struck != striking || struck != null && (!struck.running || struck.officer.beaten())) {
            event.setCanceled(true);
        } else if (from != null && struck != null && body == struck.officer && struck.swordAlone()
                && !arts(struck.asker, event.getSource()).contains(Art.BLADE)) {
            event.setCanceled(true);
            struck.tell("sword_alone", 0L, 0L);
        }
    }

    /** No harmful effect of anyone else's, from a hand, a bind or a potion's cloud, takes hold of the asker. */
    private static void onEffect(MobEffectEvent.Applicable event) {
        Entity source = event.getEffectSource();
        Entity from = source instanceof TraceableEntity thrown && thrown.getOwner() != null ? thrown.getOwner() : source;
        if (from != null && from != event.getEntity() && event.getEntity() instanceof Player asker
                && !asker.level().isClientSide() && of(asker) != null && of(from) != of(asker)
                && event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /**
     * The officer's blow that would leave the asker at 2 health or less, once armour and every other listener have had their
     * say and before absorption: it does nothing at all, as one that landed might wake the asker's Hollow, and the bout is
     * lost.
     */
    private static void onDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity body = event.getEntity();
        Bout bout = body instanceof Player && !body.level().isClientSide() ? of(body) : null;
        if (bout != null && event.getSource().getEntity() == bout.officer && event.getNewDamage() > 0.0F && body.getHealth()
                - Math.max(0.0F, event.getNewDamage() - body.getAbsorptionAmount()) <= LOSS_HEALTH) {
            event.setNewDamage(0.0F);
            bout.end(SoulLogic.get(body), End.LOST);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player asker && !asker.level().isClientSide()) {
            end(asker, End.DIED);
        }
    }

    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity(), End.LEFT);
    }

    /** A stop saves every player before any of them logs out, so every bout is called off here first. */
    private static void onServerStopping(ServerStoppingEvent event) {
        callOffAll();
    }

    /** Calls every bout off; public for the tests. */
    public static void callOffAll() {
        List.copyOf(BOUTS.values()).forEach(bout -> bout.end(SoulLogic.get(bout.asker), End.CALLED_OFF));
    }
}
