package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.DivisionOfficer;
import io.github.masteryoga1.bleach.world.OfficerKeeper;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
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
 * Fourth Seat's for the Third, and a Third's for the lieutenant's post, against a stronger officer. One that an operator
 * begins ({@link #begin}) wins nothing, and takes no day's try.
 */
public final class Bout {
    private static final String WORDS = "message.bleach.gotei.bout.", REFUSED = "commands.bleach.gotei.bout.";
    private static final int SECOND_TICKS = 20, COUNT_TICKS = 5 * SECOND_TICKS;
    /** How near an officer must be to be chosen, and how far from the middle of the bout the asker may go, in blocks. */
    private static final double NEAR = 16.0, FAR = 20.0;
    /** How long the asker may be farther off than that before it has forfeited. */
    private static final int STRAY_TICKS = 3 * SECOND_TICKS;
    /** The asker's health at which a blow of his would lose it the bout. */
    private static final float LOSS_HEALTH = 2.0F;
    /** How much stronger he is in a bout for the lieutenant's post, in health and in blow. */
    private static final double LIEUTENANT_STRENGTH = 1.2;

    /** Every bout under way, by its asker's UUID. Server thread only. */
    private static final Map<UUID, Bout> BOUTS = new HashMap<>();

    /**
     * What came of asking for a bout: it began, or why it did not. From STRANGER on, the reasons are those against one that
     * wins a seat, a lack of the member's or a post that is not to be had, and no command is ever answered with them.
     */
    public enum Start {
        STARTED, OFF, PEACEFUL, WATCHING, ALREADY, BANKAI_TRIAL, FIELD_TRIAL, INNER_HOLLOW, JINZEN, UNFIT, NO_OFFICER,
        TAKEN, STRANGER, LOW_SEAT, HIGH_SEAT, ORDERS, DAY_SPENT, NO_BLADE, HELD, CANON;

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

    /** The player object that asked: a respawn or a way out of the End makes another, which breaks the bout off. */
    private final Player asker;
    private final DivisionOfficer officer;
    private final Vec3 middle;
    private final long startsAt, endsAt;
    /** The seat it is for, or 0 for none, and the day it was asked for on. */
    private final int seat;
    private final long day;
    /** What the asker still owes besides beating him down: nothing, in a bout such as this one. */
    private final Set<String> owed = new HashSet<>();
    private boolean running;
    /** When the asker was last near enough. */
    private long nearAt;
    @Nullable
    private End end;

    private Bout(Player asker, DivisionOfficer officer, Vec3 middle, int seat, long day, long now) {
        this.asker = asker;
        this.officer = officer;
        this.middle = middle;
        this.seat = seat;
        this.day = day;
        this.startsAt = now + COUNT_TICKS;
        this.endsAt = startsAt + BleachConfig.get(BleachConfig.BOUT_SECONDS) * (long) SECOND_TICKS;
        this.nearAt = now;
    }

    /** The guard first of all, as nothing a stranger does may count, and the loss last, as in a {@link BankaiTrial}. */
    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGHEST, Bout::onIncomingDamage);
        bus.addListener(EventPriority.LOWEST, Bout::onDamagePre);
        bus.addListener(Bout::onEffect);
        bus.addListener(Bout::onDeath);
        bus.addListener(Bout::onLoggedOut);
        bus.addListener(Bout::onServerStopping);
    }

    /** The bout this body is in, as its asker or its officer, or null. Server side. */
    @Nullable
    public static Bout of(@Nullable Entity body) {
        Entity asker = body instanceof DivisionOfficer officer ? officer.foe() : body;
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
    public static Start refusal(Player asker, @Nullable DivisionOfficer officer, long now) {
        SoulData data = SoulLogic.get(asker);
        return !Gotei.enabled() ? Start.OFF
                : asker.level().getDifficulty() == Difficulty.PEACEFUL ? Start.PEACEFUL
                : !asker.isAlive() || asker.isSpectator() || asker.isCreative() ? Start.WATCHING
                : BOUTS.containsKey(asker.getUUID()) ? Start.ALREADY
                : busy(asker, data) != null ? busy(asker, data)
                : !Gotei.mayServe(data, now) ? Start.UNFIT
                : officer == null || !officer.isAlive() || officer.level() != asker.level() ? Start.NO_OFFICER
                : officer.foe() != null ? Start.TAKEN : null;
    }

    /** What else has this soul, which leaves it no bout, or null. */
    @Nullable
    private static Start busy(Player asker, SoulData data) {
        return BankaiTrial.trial(asker.getUUID()) != null ? Start.BANKAI_TRIAL
                : FieldTrialEvents.running(asker) ? Start.FIELD_TRIAL
                : VisoredEvents.isDuelling(asker) ? Start.INNER_HOLLOW
                : JinzenLogic.isSitting(asker, data) ? Start.JINZEN : null;
    }

    /**
     * Why this soul may have no bout with this officer for the seat above its own on this day (the lesson's, {@link
     * KidoLogic#lessonDay}), or null when it may: first whether he has that seat to give, then what it lacks itself, then the
     * same as for any bout. Changes nothing.
     */
    @Nullable
    public static Start seatRefusal(Player asker, DivisionOfficer officer, long day, long now) {
        SoulData data = SoulLogic.get(asker);
        int seat = Gotei.record(data).seat();
        Start post = seat == ShinigamiProgress.Gotei.THIRD_SEAT ? postRefusal(asker, officer.division()) : null;
        return !Gotei.enabled() ? Start.OFF
                : Gotei.division(data) != officer.division() ? Start.STRANGER
                : seat == 0 || seat > Orders.HIGHEST_SEAT ? Start.LOW_SEAT
                : Gotei.isPost(seat) ? Start.HIGH_SEAT
                : post != null ? post
                : Orders.leftForBout(data) > 0 ? Start.ORDERS
                : Gotei.record(data).boutDay() == day ? Start.DAY_SPENT
                : !KidoLogic.bladeAtHand(asker) ? Start.NO_BLADE : refusal(asker, officer, now);
    }

    /** Why nobody may win this division's lieutenancy now: canon's holder keeps it, or a player who serves. Else null. */
    @Nullable
    private static Start postRefusal(Player asker, Division division) {
        DivisionPosts.Post post = new DivisionPosts.Post(division, ShinigamiProgress.Gotei.LIEUTENANT);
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
     * Begins this member's bout for the seat above its own, or says why not ({@link #seatRefusal}). The day's try is taken
     * when it ends, and not before: so one that a stop or a crash of the server cuts short has cost nothing.
     */
    public static Start beginForSeat(Player asker, DivisionOfficer officer, long day, long now) {
        Start refusal = seatRefusal(asker, officer, day, now);
        return refusal != null ? refusal
                : begin(asker, officer, Gotei.record(SoulLogic.get(asker)).seat() - 1, day, now);
    }

    /** Sets each on its mark in his yard, facing the other, or leaves both where they are if there is none for both. */
    private static Start begin(Player asker, DivisionOfficer officer, int seat, long day, long now) {
        List<Vec3> marks = OfficerKeeper.openMarks(officer);
        Vec3 his = marks.isEmpty() ? officer.position() : marks.get(0);
        Vec3 theirs = marks.isEmpty() ? asker.position() : marks.get(1);
        // Before he is moved: he goes back to where he stands now.
        officer.takeUp(asker, seat == ShinigamiProgress.Gotei.LIEUTENANT ? LIEUTENANT_STRENGTH : 1.0);
        if (!marks.isEmpty() && asker.level() instanceof ServerLevel level) {
            officer.moveTo(his.x, his.y, his.z, facing(his, theirs), 0.0F);
            asker.teleportTo(level, theirs.x, theirs.y, theirs.z, Set.of(), facing(theirs, his), 0.0F);
        }
        Bout bout = new Bout(asker, officer, his.lerp(theirs, 0.5), seat, day, now);
        BOUTS.put(asker.getUUID(), bout);
        bout.showTime(bout.startsAt);
        bout.tell("count", bout.startsAt, now);
        asker.sendSystemMessage(Component.translatable(WORDS + "begun", officer.getDisplayName(),
                VisoredLogic.secondsUntil(bout.endsAt, bout.startsAt)).withStyle(ChatFormatting.GRAY));
        if (seat == ShinigamiProgress.Gotei.LIEUTENANT) {
            bout.say("badge");
        } else if (seat != 0 && officer.division() == Division.ELEVENTH) {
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
        boolean away = player.position().distanceToSqr(bout.middle) > FAR * FAR;
        bout.nearAt = away ? bout.nearAt : now;
        End due = bout.due(player, data, away, now);
        if (due != null) {
            bout.end(data, due);
        } else if (now < bout.startsAt) {
            if ((bout.startsAt - now) % SECOND_TICKS == 0) {
                bout.tell("count", bout.startsAt, now);
            }
        } else {
            bout.run(away, now);
        }
    }

    /**
     * The end this tick brings, or null: the asker's own come before the officer's, so that one who goes so far that his
     * chunk is dropped has strayed, and has not lost him. A member that an operator moves from the place it asked in has
     * nothing left to win.
     */
    @Nullable
    private End due(Player player, SoulData data, boolean away, long now) {
        return !Gotei.enabled() || player.level().getDifficulty() == Difficulty.PEACEFUL ? End.CALLED_OFF
                : player != asker || player.level() != officer.level() || player.isSpectator() || player.isCreative()
                ? End.LEFT
                : VisoredLogic.takenOver(data) ? End.TAKEN_OVER
                : !Gotei.mayServe(data, now) ? End.UNFIT
                : seat != 0 && (Gotei.division(data) != officer.division()
                        || Gotei.record(data).seat() != seat + 1) ? End.CALLED_OFF
                : busy(player, data) != null ? End.ELSEWHERE
                : away && (now - nearAt >= STRAY_TICKS || !officer.isAlive()) ? End.STRAYED
                : !officer.isAlive() ? End.GONE
                : officer.beaten() && owed.isEmpty() ? End.WON
                : now >= endsAt ? End.OVER : null;
    }

    private void run(boolean away, long now) {
        if (!running) {
            running = true;
            officer.fight();
            tell("start", now, now);
        }
        if ((endsAt - now) % SECOND_TICKS == 0) {
            showTime(now);
        }
        if (away && (now - nearAt) % SECOND_TICKS == 1) {
            tell("away", nearAt + STRAY_TICKS, now);
        }
    }

    private void showTime(long now) {
        officer.bar().rename(Component.translatable("bossbar.bleach.gotei_bout", officer.getDisplayName(),
                VisoredLogic.secondsUntil(endsAt, now)));
    }

    /** A line on the asker's action bar, with the seconds left until this time. */
    private void tell(String last, long until, long now) {
        asker.displayClientMessage(Component.translatable(WORDS + last, VisoredLogic.secondsUntil(until, now))
                .withStyle(ChatFormatting.YELLOW), true);
    }

    /** A line of the officer's to the asker in chat, under his name, as a player's own words are shown. */
    private void say(String last) {
        asker.sendSystemMessage(Component.translatable("chat.type.text", officer.getDisplayName(),
                Component.translatable(WORDS + "says." + last)));
    }

    // ---- Its ends ----

    /** Ends it, once: off the table first, then the officer as he was, the asker's line, and what a seat's bout brings. */
    private void end(SoulData data, End how) {
        if (BOUTS.remove(asker.getUUID(), this)) {
            end = how;
            officer.standDown();
            asker.sendSystemMessage(Component.translatable(how.key(), officer.getDisplayName())
                    .withStyle(how == End.WON ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            if (seat != 0) {
                settle(data, how);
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
            say(gone ? "gone" : how.name().toLowerCase(Locale.ROOT) + (post ? ".badge" : ""));
        }
        if (how == End.WON && !gone) {
            Orders.raise(asker, data, seat);
        }
    }

    /** Enters the asker for the post it has won if that is still to be had, and says whether it was: in one step. */
    private boolean claim() {
        boolean free = postRefusal(asker, officer.division()) == null;
        if (free) {
            MinecraftServer server = asker.level().getServer();
            DivisionPosts.get(server).take(new DivisionPosts.Post(officer.division(), seat), asker.getUUID(),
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
     * nobody. A fall, the void and the asker's own misfires still hurt it.
     */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity body = event.getEntity();
        Entity from = event.getSource().getEntity();
        if (BOUTS.isEmpty() || body.level().isClientSide() || body == from) {
            return;
        }
        Bout struck = of(body), striking = of(from);
        if (from == null ? struck != null && event.getSource().is(DamageTypeTags.IS_FIRE)
                : struck != striking || struck != null && (!struck.running || struck.officer.beaten())) {
            event.setCanceled(true);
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
