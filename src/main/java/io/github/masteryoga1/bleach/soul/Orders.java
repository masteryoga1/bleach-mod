package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.HollowKind;
import io.github.masteryoga1.bleach.entity.Menos;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.friends.TookPart;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import io.github.masteryoga1.bleach.squad.SquadStars;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A division's orders: what a member is told to do, the count of it, and the seats that orders raise it to. A member asks
 * its Denreishinki for one, up to {@code [gotei] orders_a_day} times a day ({@link #ask}). The one out is in the member's
 * record ({@link Order}), so it outlives death and log-out. It has no time to run out in, and nothing fails it. It ends
 * undone with the place it was given to: when its member leaves, moves, turns Hollow or has its seat or post set anew. While
 * a member may not serve ({@link Gotei#mayServe}), or with {@code [gotei] enabled} off, it waits and nothing counts towards
 * it.
 *
 * <p>In the Human World an order brings what it asks for near the member, Hollows or Pluses ({@link #call}), so none waits
 * on the chance that brings the natural ones. One that sends its member to Hueco Mundo, or asks for neither, brings nothing.
 */
public final class Orders {
    /** The seat that asks for the sword's name as well, and the highest that orders alone lead to. */
    static final int NAMED_SEAT = 10, HIGHEST_SEAT = 4;
    /** The orders a member finishes in that highest seat, and then as Third Seat, before its officer gives it a bout. */
    private static final int BOUT_ORDERS = 2, BADGE_ORDERS = 5;
    /** The seat from which an order for a Menos may bring an Adjuchas. */
    private static final int ADJUCHAS_SEAT = 5;
    /** How many names there are for a marked Hollow ({@code order.bleach.marked.0} and on). */
    private static final int MARKED_NAMES = 8;
    /**
     * How soon and how late after hearing how its order stands a soul gives it up by asking again. Sooner is a key held down,
     * which asks about every 12 ticks, and each answer starts the wait anew. Nor does a key still held then take another.
     */
    private static final int HELD_TICKS = 20, GIVE_UP_TICKS = 60;

    /** How far about a member what its order asks for already stands near enough: no more is called while that will do. */
    static final double CALL_RANGE = 32.0;
    /** Ticks between two looks at what an order calls, and between two times its member hears what the place still lacks. */
    private static final int LOOK_TICKS = 200, LACK_TICKS = 1_200;
    /**
     * Where in that cycle each soul is looked at: after a natural tear at its start has dropped its Hollows ({@link
     * GargantaRift#DROP_AGE}), and long enough before the next could open that this one's have dropped. So each counts the
     * other's.
     */
    private static final int LOOK_OFFSET = 50;
    /** Ticks between two looks at whether a member on its rounds has come to a gate, and how near it must come, in blocks. */
    private static final int ROUND_TICKS = 20;
    private static final double NEAR_GATE = 24.0;

    private Orders() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Orders::onPlayerTickPre);
    }

    /** Before the player moves, as {@link GargantaEvents} does, but not on the game-test server: a test calls for itself. */
    private static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.server instanceof GameTestServer
                || !SoulLogic.hasSoul(player)) {
            return;
        }
        int tick = player.tickCount + player.getId();
        if (tick % LOOK_TICKS == LOOK_OFFSET) {
            call(player, SoulLogic.get(player), player.level().getGameTime());
        }
        if (tick % ROUND_TICKS == 0) {
            rounds(player);
        }
    }

    /** What an order can count. */
    public enum Deed {
        /** A Hollow brought down ({@link #felled}). */
        FELLED,
        /** A soul sent on by Konsō, a Plus or a player. */
        SENT_ON,
        /** The very Hollow this order marked brought down ({@link Hollow#isMarkedFor}). */
        MARKED,
        /** A Gillian or an Adjuchas brought down, in any world. */
        MENOS,
        /** An Arrancar or an Adjuchas brought down in Hueco Mundo ({@link #felledThere}). */
        HUECO_MUNDO,
        /** Another division's officer spoken with ({@link #spoken}). */
        SPOKEN,
        /** One health given back by Kaidō ({@link #mended}). */
        MENDED,
        /** One long sitting in Jinzen under the open sky ({@link JinzenLogic}). */
        RESTED,
        /** One of Seireitei's four great gates come to ({@link #rounds}). */
        GATE,
        /** A Hollow's mask cracked for the first time, by this soul ({@link MaskFragments}). */
        CRACKED
    }

    /** What an order asks: a common {@link Kind}, or a division's own {@link Duty}. It is saved by its name. */
    public interface Task extends StringRepresentable {
        /** The deed it counts. */
        Deed deed();

        /** How many of them. */
        int need();

        /** The art a finished one trains in this soul. */
        Stat art(SoulData data);

        /** The one of this name, or null for none, as for no order and for one from a later version. */
        @Nullable
        static Task named(String name) {
            return Stream.<Task>concat(Stream.of(Kind.values()), Stream.of(Duty.values()))
                    .filter(task -> task.getSerializedName().equals(name)).findFirst().orElse(null);
        }
    }

    /**
     * A kind of order that any division gives: its name in saves and commands, the deed it counts, how many, the art a
     * finished one trains, and the lowest seat that is given one, 0 for a member without a seat.
     */
    public enum Kind implements Task {
        /** Trains what purifying a Hollow does. */
        HUNT("hunt", Deed.FELLED, 4, Stat.ZANJUTSU, 0),
        /** Trains the step: the stamp takes a moment, and the way from soul to soul is the work. */
        KONSO("konso", Deed.SENT_ON, 3, Stat.HOHO, 0),
        /** One Hollow of double health with a name of its own, both picked by the order's number ({@link Order#state}). */
        MARKED("marked", Deed.MARKED, 1, Stat.ZANJUTSU, 15),
        /** Whichever of the two comes, or is met anywhere else. */
        MENOS("menos", Deed.MENOS, 1, Stat.ZANJUTSU, 10),
        /** Done where the Arrancar live, so nothing is brought for it. */
        HUECO_MUNDO("hueco_mundo", Deed.HUECO_MUNDO, 3, Stat.ZANJUTSU, 5);

        private final String id;
        private final Deed deed;
        private final int need;
        private final Stat art;
        private final int from;

        Kind(String id, Deed deed, int need, Stat art, int from) {
            this.id = id;
            this.deed = deed;
            this.need = need;
            this.art = art;
            this.from = from;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        @Override
        public Deed deed() {
            return deed;
        }

        @Override
        public int need() {
            return need;
        }

        @Override
        public Stat art(SoulData data) {
            return art;
        }
    }

    /**
     * This soul asks its Denreishinki for an order, on this day (the lesson's, {@link KidoLogic#lessonDay}). A member with
     * none out gets one while the day has any left: its division's duty first and every second time, if that can be done, and
     * in between one that any division gives, never of the kind it had last. One with an order out hears what that is, and
     * gives it up by asking again. Anyone else hears why there is none.
     */
    public static void ask(Player player, long day, long now) {
        SoulData data = SoulLogic.get(player);
        ShinigamiProgress.Gotei record = Gotei.record(data);
        String refusal = !Gotei.enabled() ? "off" : Gotei.division(data) == null ? "no_division"
                : Gotei.mayServe(data, now) ? null : "asleep";
        if (refusal == null && Task.named(record.order().kind()) != null) {
            askAgain(player, data, record.order(), now);
            return;
        }
        int daily = BleachConfig.get(BleachConfig.ORDERS_A_DAY);
        if (refusal == null && record.takenOn(day) >= daily) {
            refusal = daily == 0 ? "off" : "day_spent";
        }
        if (refusal != null) {
            tell(player, true, ChatFormatting.GRAY, refusal);
            return;
        }
        if (now - data.orderGivenUpAt < HELD_TICKS) {
            // The key that gave the last one up is still held down.
            data.orderGivenUpAt = now;
            return;
        }
        Duty duty = record.dutyNext() ? Duty.of(Gotei.division(data)) : null;
        if (duty != null && canBeDone(duty, player, data)) {
            Gotei.setRecord(data, record.withDuty(day));
            give(player, data, duty);
        } else {
            List<Kind> kinds = open(player, data);
            Kind kind = kinds.get(player.getRandom().nextInt(kinds.size()));
            Gotei.setRecord(data, record.withTaken(day, kind.id));
            give(player, data, kind);
        }
        player.playNotifySound(ModSounds.DENREISHINKI_PING.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /**
     * The kinds of order this member may be given here and now, its division's duty aside, always one at least: those its
     * seat is given, but for the last kind it had, and for any that could not be done.
     */
    public static List<Kind> open(Player player, SoulData data) {
        ShinigamiProgress.Gotei record = Gotei.record(data);
        return Stream.of(Kind.values()).filter(kind -> reaches(record.seat(), kind.from)
                && !kind.id.equals(record.lastCommon()) && canBeDone(kind, player, data)).toList();
    }

    /** Whether this seat is this one or a higher one. A higher seat has a lower number, but for 0, no seat, the lowest. */
    private static boolean reaches(int seat, int from) {
        return from == 0 || seat != 0 && seat <= from;
    }

    /**
     * Whether the server, and for a Menos this soul's reiryoku and the Menos about, let an order of this kind be done. A
     * hunt and Konsō are always given, as a member must have something to do and either can wait for what comes by itself.
     */
    private static boolean canBeDone(Kind kind, Player player, SoulData data) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        boolean spawning = level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        boolean tears = BleachConfig.get(BleachConfig.ORDER_TEAR_SECONDS) > 0
                && HollowLogic.worldAllowsArrivals(level.getDifficulty(), spawning, true);
        return switch (kind) {
            case HUNT, KONSO -> true;
            case MARKED -> tears;
            case MENOS -> tears && menosFor(data, 1.0) != null && Menos.mayArrive(level, player.position());
            // Las Noches' Números, or the Adjuchas of the Forest of Menos.
            case HUECO_MUNDO -> spawning && level.getDifficulty() != Difficulty.PEACEFUL
                    && BleachWorlds.level(level.getServer(), BleachWorlds.HUECO_MUNDO) != null
                    && (BleachConfig.get(BleachConfig.HUECO_MUNDO_RESIDENTS) > 0
                            || BleachConfig.get(BleachConfig.HUECO_MUNDO_NATURAL_SPAWNS)
                                    && BleachConfig.get(BleachConfig.MENOS_MAX_ALIVE) > 0);
        };
    }

    /**
     * The same of a duty, whose members are given other orders until it can be done. No hall and no gate need stand for one:
     * an officer keeps his post on the lawn too, or on what is built there, and the rounds ask only for the places.
     */
    private static boolean canBeDone(Duty duty, Player player, SoulData data) {
        return player.level() instanceof ServerLevel level && switch (duty) {
            case FIRST, NINTH -> BleachWorlds.level(level.getServer(), BleachWorlds.SOUL_SOCIETY) != null;
            // Only one who knows Kaidō can give anything back.
            case FOURTH -> KidoSpell.registry(level).flatMap(spells -> KidoLogic.knownSpell(data, spells,
                    Optional.of(KidoSpell.KAIDO.location()))).isPresent();
            // No night comes where the clock is stopped by day.
            case TENTH -> level.getServer().overworld().isNight()
                    || level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
            default -> true;
        };
    }

    /**
     * The Menos an order brings this soul on this roll, as a natural one comes ({@link Menos#arrivalKind}) but not by
     * chance, and an Adjuchas only from the Fifth Seat up. Null for a soul too weak, or where none come.
     */
    @Nullable
    private static HollowKind menosFor(SoulData data, double adjuchasRoll) {
        return Menos.arrivalKind(data.maxReiryoku(), 0.0,
                reaches(Gotei.record(data).seat(), ADJUCHAS_SEAT) ? adjuchasRoll : 1.0);
    }

    /** Says how the order out stands, or gives it up if that was said just before. It still counts for the day. */
    private static void askAgain(Player player, SoulData data, Order order, long now) {
        long since = now - data.orderAskedAt;
        if (since >= HELD_TICKS && since <= GIVE_UP_TICKS) {
            drop(data);
            data.orderGivenUpAt = now;
            tell(player, false, ChatFormatting.GRAY, "given_up", what(order));
        } else {
            data.orderAskedAt = now;
            tell(player, true, ChatFormatting.GOLD, "running", what(order), order.need() - order.done());
        }
    }

    /**
     * Gives a member this order, in place of any it had, and tells it so, with the whole rule of a duty. False for a soul in
     * no division: it gets none.
     */
    public static boolean give(Player player, SoulData data, Task task) {
        Division division = Gotei.division(data);
        if (division == null) {
            return false;
        }
        // The number that a marked Hollow bears, so that no other order's is taken for it.
        Order order = new Order(task.getSerializedName(), task.need(), 0,
                task == Kind.MARKED ? player.getRandom().nextInt() : 0);
        Gotei.setRecord(data, Gotei.record(data).withOrder(order));
        data.orderAskedAt = SoulData.NEVER;
        MutableComponent taken = Component.translatable("message.bleach.order.taken", what(order));
        if (task instanceof Duty duty) {
            taken.append(CommonComponents.SPACE).append(
                    Component.translatable("message.bleach.order.duty", division.displayName(), duty.rule()));
        }
        player.displayClientMessage(taken.withStyle(ChatFormatting.GOLD), false);
        return true;
    }

    /** Gives a member its division's duty in the same way. False for a soul in no division. */
    public static boolean giveDuty(Player player, SoulData data) {
        Duty duty = Duty.of(Gotei.division(data));
        return duty != null && give(player, data, duty);
    }

    /** Takes back the order this soul has out, undone. Whether there was one. */
    public static boolean drop(SoulData data) {
        boolean out = !Gotei.record(data).order().kind().isEmpty();
        Gotei.setRecord(data, Gotei.record(data).withOrder(Order.NONE));
        return out;
    }

    /**
     * The order this soul has out brings it more of what it asks for, if that is due: a tear with Hollows, or a Plus. Each
     * comes by the natural ones' own door and under their rules of world and place, their chance and cooldown aside. One
     * comes at the first look that may bring it, but not within {@code [gotei] order_tear_seconds} of the last, whatever
     * became of that one or of its order, and none while as many stand within {@link #CALL_RANGE} as the order has left.
     * The tear starts the natural ones' cooldown over as any does, so for a hunt's few minutes its Hollows come in their
     * stead. A soul outside the Human World, or with no open ground near, is told which it lacks.
     *
     * <p>The marked Hollow comes alone, and again only once the last is gone from the loaded world, whoever slew it, or
     * lost with its chunk. A Menos comes alone too, where and while a natural one might, and otherwise the order waits. An
     * order in Hueco Mundo brings nothing, and nothing is said, nor for a duty that asks for no Hollow and no Plus. The
     * Tenth's duty brings nothing by day, as no Hollow of that hour would count, and says so.
     *
     * @return whether one came
     */
    public static boolean call(ServerPlayer player, SoulData data, long now) {
        return call(player, data, now, player.level().isNight());
    }

    /** The same, at night or by day, as this says: a test never sets the hour. */
    public static boolean call(ServerPlayer player, SoulData data, long now, boolean night) {
        Order order = Gotei.record(data).order();
        Task task = Task.named(order.kind());
        long wait = BleachConfig.get(BleachConfig.ORDER_TEAR_SECONDS) * 20L;
        if (task == null || wait == 0L || now - data.orderCalledAt < wait || !Gotei.enabled() || !Gotei.mayServe(data, now)
                || !player.isAlive() || !player.gameMode.isSurvival()) {
            return false;
        }
        boolean brings = switch (task.deed()) {
            case FELLED, SENT_ON, MARKED, MENOS, CRACKED -> true;
            case HUECO_MUNDO, SPOKEN, MENDED, RESTED, GATE -> false;
        };
        if (!brings) {
            return false;
        }
        boolean abroad = player.level().dimension() != Level.OVERWORLD;
        if (abroad || task == Duty.TENTH && !night) {
            tellLack(player, data, abroad ? "human_world" : "night", now);
            return false;
        }
        int left = order.need() - order.done();
        boolean may = switch (task.deed()) {
            case FELLED, CRACKED -> GargantaEvents.mayOpenForOrder(player, data, left, now);
            case SENT_ON -> PlusEvents.mayWander(player, data) && PlusEvents.plusesNear(player, CALL_RANGE) < left;
            // However many others stand close by: none of them is what these ask for.
            case MARKED -> GargantaEvents.mayOpenForOrder(player, data, Integer.MAX_VALUE, now)
                    && !markedStands(player, order);
            case MENOS -> GargantaEvents.mayOpenForOrder(player, data, Integer.MAX_VALUE, now)
                    && menosFor(data, 1.0) != null && Menos.mayArrive(player.serverLevel(), player.position());
            default -> false;
        };
        if (!may) {
            return false;
        }
        boolean came = switch (task.deed()) {
            case FELLED, CRACKED -> GargantaEvents.openArrival(player, data, null, now, false);
            case SENT_ON -> bringPlus(player);
            case MARKED -> bringMarked(player, data, order, now);
            case MENOS -> GargantaEvents.openMenosArrival(player, data, menosFor(data, player.getRandom().nextDouble()), 1,
                    now, false);
            default -> false;
        };
        if (came) {
            data.orderCalledAt = now;
        } else {
            tellLack(player, data, "open_ground", now);
        }
        return came;
    }

    /** Tells this member what the place lacks for its order to bring anything: at once, and each minute it goes on. */
    private static void tellLack(ServerPlayer player, SoulData data, String lack, long now) {
        if (!lack.equals(data.orderLack) || now - data.orderLackAt >= LACK_TICKS) {
            data.orderLack = lack;
            data.orderLackAt = now;
            tell(player, true, ChatFormatting.GRAY, lack);
        }
    }

    /** A Plus wanders in for this member, whose Denreishinki says where: no tear announces it. Whether one came. */
    static boolean bringPlus(ServerPlayer player) {
        PlusSpirit plus = PlusEvents.wanderIn(player);
        if (plus != null) {
            GargantaEvents.pingPager(player, plus.position(), "message.bleach.denreishinki.plus");
        }
        return plus != null;
    }

    /** The Hollow marked for this order comes through a tear, of a kind that comes for so strong a soul. Whether it came. */
    private static boolean bringMarked(ServerPlayer player, SoulData data, Order order, long now) {
        List<HollowKind> pool = HollowLogic.arrivalPool(data.maxReiryoku());
        HollowKind kind = pool.get(Math.floorMod(order.state(), pool.size()));
        Hollow hollow = ModEntities.hollowType(kind).create(player.serverLevel());
        if (hollow == null) {
            return false;
        }
        hollow.markFor(player.getUUID(), order.state(), markedName(order).withStyle(ChatFormatting.GOLD));
        return GargantaEvents.openFor(player, data, hollow, now);
    }

    /** Whether the Hollow marked for this order stands anywhere in what is loaded of this member's world. */
    private static boolean markedStands(ServerPlayer player, Order order) {
        return !player.serverLevel().getEntities(EntityTypeTest.forClass(Hollow.class),
                hollow -> hollow.isAlive() && hollow.isMarkedFor(player.getUUID(), order.state())).isEmpty();
    }

    /** The name of the Hollow marked for this order, one of a few, by the order's number. */
    private static MutableComponent markedName(Order order) {
        return Component.translatable("order.bleach.marked." + Math.floorMod(order.state(), MARKED_NAMES));
    }

    /**
     * This soul brought down a Hollow: it dealt the last blow, by the blade, an art or a Kidō. Every Hollow that lives as one
     * counts, a boss too, whether it was purified, slain or dragged to Hell. A devoured one does not, nor a practice Hollow,
     * which dies for its trial alone. Nor do a player's Hollow, who comes back and could be a friend, an inner Hollow and a
     * zanpakutō's spirit, which are part of a soul, or an Arrancar, who is no Hollow any more: none of those comes here.
     *
     * @param source the last blow, for a duty that asks how the Hollow fell
     */
    static void felled(Player player, Hollow hollow, DamageSource source) {
        if (hollow.kind().isMorsel()) {
            return;
        }
        Order order = Gotei.record(SoulLogic.get(player)).order();
        if (Task.named(order.kind()) instanceof Duty duty && duty.deed() == Deed.FELLED && !duty.judge(new Duty.Fall(
                player, hollow, source, hollow.level().isNight(), hollow.level().getGameTime()))) {
            tellWhyNot(player, order, duty);
            return;
        }
        counts(player, hollow);
    }

    /**
     * This soul had a part in bringing down a Hollow, but another struck last ({@link TookPart}). It counts as if it had, but for a
     * duty that asks how the Hollow fell.
     */
    static void helpedFell(Player player, Hollow hollow) {
        if (!hollow.kind().isMorsel() && !(Task.named(Gotei.record(SoulLogic.get(player)).order().kind()) instanceof Duty duty && duty.deed() == Deed.FELLED)) {
            counts(player, hollow);
        }
    }

    private static void counts(Player player, Hollow hollow) {
        // One Hollow may be several deeds, but an order counts one kind alone, and the next is not given in between.
        deed(player, Deed.FELLED, 1);
        if (hollow.isMarkedFor(player.getUUID(), Gotei.record(SoulLogic.get(player)).order().state())) {
            deed(player, Deed.MARKED, 1);
        }
        if (hollow.kind().isMenos()) {
            deed(player, Deed.MENOS, 1);
        }
        if (hollow.kind() == HollowKind.ADJUCHAS) {
            felledThere(player, hollow);
        }
    }

    /**
     * Tells a member why a Hollow it brought down does not count towards its duty: the first time in each order, whose number
     * remembers it, and not again. While the order waits, nothing would have counted and nothing is said.
     */
    private static void tellWhyNot(Player player, Order order, Duty duty) {
        SoulData data = SoulLogic.get(player);
        if (order.state() == 0 && wants(data, duty.deed(), player.level().getGameTime())) {
            remember(data, order, 1);
            tell(player, false, ChatFormatting.GRAY, "not_so", duty.rule());
        }
    }

    /** Has the order this soul has out remember this number. */
    private static void remember(SoulData data, Order order, int state) {
        Gotei.setRecord(data, Gotei.record(data).withOrder(new Order(order.kind(), order.need(), order.done(), state)));
    }

    /** This soul brought down an Adjuchas or an Arrancar NPC: a deed for an order if in Hueco Mundo. */
    static void felledThere(Player player, Entity fallen) {
        if (fallen.level().dimension() == BleachWorlds.HUECO_MUNDO) {
            deed(player, Deed.HUECO_MUNDO, 1);
        }
    }

    /** This member spoke with this division's officer: a deed for the First's duty, but not of its own officer. */
    public static void spoken(Player player, Division with) {
        if (with != Gotei.division(SoulLogic.get(player))) {
            cameTo(player, Deed.SPOKEN, with.ordinal());
        }
    }

    /**
     * A look at where this player stands, for the Ninth's duty: by a great gate, inside Seireitei's wall or out, and at any
     * height. It goes by the plan alone and reads no block, so a gate that is built over, or was never built, still counts.
     * Public for game tests.
     */
    public static void rounds(Player player) {
        if (player.level().dimension() != BleachWorlds.SOUL_SOCIETY) {
            return;
        }
        List<SeireiteiPlan.Site> gates = SeireiteiPlan.sites("gate");
        for (int gate = 0; gate < gates.size(); gate++) {
            Vec3 middle = Vec3.atCenterOf(gates.get(gate).footprint().getCenter());
            if (player.position().subtract(middle).horizontalDistanceSqr() < NEAR_GATE * NEAR_GATE) {
                cameTo(player, Deed.GATE, gate);
            }
        }
    }

    /** A deed for each hall or gate that an order sends its member to, but once: its number has a bit for each it came to. */
    private static void cameTo(Player player, Deed deed, int place) {
        SoulData data = SoulLogic.get(player);
        Order order = Gotei.record(data).order();
        int been = order.state() | 1 << place;
        if (been != order.state() && wants(data, deed, player.level().getGameTime())) {
            remember(data, order, been);
            deed(player, deed, 1);
        }
    }

    /**
     * Kaidō gave this patient this much health back: a deed for the Fourth's duty by the whole point, what is over kept in
     * the order's number by the hundredth. Its own wounds count by half, and those of the body it struck last not at all, so
     * that nobody is wounded to be healed.
     */
    static void mended(Player healer, LivingEntity patient, float health) {
        SoulData data = SoulLogic.get(healer);
        if (health <= 0.0F || patient == healer.getLastHurtMob()
                || !wants(data, Deed.MENDED, healer.level().getGameTime())) {
            return;
        }
        Order order = Gotei.record(data).order();
        int hundredths = order.state() + Math.round(health * (patient == healer ? 50.0F : 100.0F));
        remember(data, order, hundredths % 100);
        if (hundredths >= 100) {
            deed(healer, Deed.MENDED, hundredths / 100);
        }
    }

    /** Tells a member that settles into Jinzen for the Eighth's duty, but not under the open sky, that this will not do. */
    static void shutIn(Player player) {
        tell(player, false, ChatFormatting.GRAY, "open_sky");
    }

    /** Whether this soul has an order out that counts this deed, and may serve. */
    static boolean wants(SoulData data, Deed deed, long now) {
        Task task = Task.named(Gotei.record(data).order().kind());
        return task != null && task.deed() == deed && Gotei.enabled() && Gotei.mayServe(data, now);
    }

    /** Counts this many deeds of a soul towards the order it has out, if that asks for them. The last one ends the order. */
    public static void deed(Player player, Deed deed, int amount) {
        SoulData data = SoulLogic.get(player);
        if (!wants(data, deed, player.level().getGameTime())) {
            return;
        }
        Order order = Gotei.record(data).order();
        Order counted = new Order(order.kind(), order.need(), order.done() + amount, order.state());
        if (counted.done() >= counted.need()) {
            finish(player, data);
            return;
        }
        Gotei.setRecord(data, Gotei.record(data).withOrder(counted));
        tell(player, true, ChatFormatting.GOLD, "counted", what(counted), counted.need() - counted.done());
    }

    /**
     * Ends the order this member has out as done, whatever was left of it: it pays the member, trains its art, keeps the
     * member's post served and counts towards the next seat. Whether there was one.
     */
    public static boolean finish(Player player, SoulData data) {
        Order order = Gotei.record(data).order();
        Task task = Task.named(order.kind());
        if (task == null) {
            return false;
        }
        int xp = BleachConfig.get(BleachConfig.ORDER_XP);
        Stat art = task.art(data);
        Gotei.setRecord(data, Gotei.record(data).withServed());
        Gotei.served(player);
        tell(player, false, ChatFormatting.GOLD, "finished", what(order), xp, art.displayName());
        if (BleachConfig.get(BleachConfig.ORDER_PAY)) {
            pay(player, Gotei.record(data).seat());
        }
        SoulLogic.addStatXp(player, data, art, xp);
        if (player instanceof ServerPlayer member) {
            SquadStars.earn(member, 1);
        }
        climb(player, data);
        return true;
    }

    /**
     * Hands a member in this seat its emeralds for an order: into its pack, and what does not fit at its feet. All of it
     * goes there for one that is dead or gone, whose pack is lost.
     */
    private static void pay(Player player, int seat) {
        int emeralds = switch (seat) {
            case ShinigamiProgress.Gotei.CAPTAIN -> 5;
            case ShinigamiProgress.Gotei.LIEUTENANT -> 4;
            case ShinigamiProgress.Gotei.THIRD_SEAT -> 3;
            default -> reaches(seat, NAMED_SEAT) ? 2 : 1;
        };
        tell(player, false, ChatFormatting.GOLD, "paid", emeralds);
        ItemStack pay = new ItemStack(Items.EMERALD, emeralds);
        if (!player.isAlive() || !player.getInventory().add(pay)) {
            player.spawnAtLocation(pay);
        }
    }

    /** The orders a member in this seat finishes for the next one up, or 0 where orders alone raise nobody. */
    private static int asks(int seat) {
        return seat == 0 ? 2 : seat > NAMED_SEAT ? 1 : seat > HIGHEST_SEAT ? 2 : 0;
    }

    /**
     * Raises a member that has just finished an order to the next seat, if that is due, and tells it where it stands. One
     * short of nothing but its sword's name stays where it is, and the next order after it learns that raises it.
     */
    private static void climb(Player player, SoulData data) {
        ShinigamiProgress.Gotei record = Gotei.record(data);
        int seat = record.seat(), next = seat == 0 ? ShinigamiProgress.Gotei.LOWEST_SEAT : seat - 1;
        if (asks(seat) == 0) {
            int left = leftForBout(data);
            String prize = Gotei.bladesFor(data);
            if (prize != null) {
                tell(player, false, ChatFormatting.GRAY, prize + (left > 0 ? ".more" : ""), left);
            }
        } else if (record.served() < asks(seat)) {
            tell(player, false, ChatFormatting.GRAY, "more", Gotei.seatName(next));
        } else if (next == NAMED_SEAT && !data.zanpakuto().named()) {
            tell(player, false, ChatFormatting.GRAY, "nameless");
        } else {
            raise(player, data, next);
        }
    }

    /** Raises a member to this seat in its division, with nothing served there yet, and tells it so. An order out stays. */
    static void raise(Player player, SoulData data, int seat) {
        ShinigamiProgress.Gotei record = Gotei.record(data);
        Division division = Gotei.division(data);
        Gotei.setRecord(data, record.at(division, seat).withOrder(record.order()));
        tell(player, false, ChatFormatting.GOLD, "risen", Gotei.label(division, seat));
    }

    /** How many orders a Fourth Seat, or a member above it, still has to finish there for a bout or the captain's test. */
    public static int leftForBout(SoulData data) {
        ShinigamiProgress.Gotei record = Gotei.record(data);
        return Math.max(0, (record.seat() <= ShinigamiProgress.Gotei.THIRD_SEAT ? BADGE_ORDERS : BOUT_ORDERS)
                - record.served());
    }

    /** The soul screen's row for the order this soul has out, or null for none. */
    @Nullable
    public static Component screenLine(SoulData data) {
        Order order = Gotei.record(data).order();
        return Gotei.enabled() && Task.named(order.kind()) != null ? Component.translatable("message.bleach.order.counted",
                what(order), order.need() - order.done()) : null;
    }

    /** What this order asks, as it is said in a line about it. */
    private static Component what(Order order) {
        return Component.translatable("order.bleach." + order.kind(),
                order.kind().equals(Kind.MARKED.id) ? markedName(order) : order.need());
    }

    private static void tell(Player player, boolean actionBar, ChatFormatting colour, String key, Object... about) {
        player.displayClientMessage(Component.translatable("message.bleach.order." + key, about).withStyle(colour),
                actionBar);
    }
}
