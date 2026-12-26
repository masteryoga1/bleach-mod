package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.GargantaRift;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
 * on the chance that brings the natural ones.
 */
public final class Orders {
    /** The seat that asks for the sword's name as well, and the highest that orders alone lead to. */
    private static final int NAMED_SEAT = 10, HIGHEST_SEAT = 4;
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

    private Orders() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Orders::onPlayerTickPre);
    }

    /** Before the player moves, as {@link GargantaEvents} does, but not on the game-test server: a test calls for itself. */
    private static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player.server instanceof GameTestServer)
                && (player.tickCount + player.getId()) % LOOK_TICKS == LOOK_OFFSET && SoulLogic.hasSoul(player)) {
            call(player, SoulLogic.get(player), player.level().getGameTime());
        }
    }

    /** What an order can count. */
    public enum Deed {
        /** A Hollow brought down ({@link #felled}). */
        FELLED,
        /** A soul sent on by Konsō, a Plus or a player. */
        SENT_ON
    }

    /** A kind of order: its name in saves and commands, the deed it counts, how many, and the art a finished one trains. */
    public enum Kind implements StringRepresentable {
        /** Trains what purifying a Hollow does. */
        HUNT("hunt", Deed.FELLED, 4, Stat.ZANJUTSU),
        /** Trains the step: the stamp takes a moment, and the way from soul to soul is the work. */
        KONSO("konso", Deed.SENT_ON, 3, Stat.HOHO);

        private final String id;
        private final Deed deed;
        private final int need;
        private final Stat art;

        Kind(String id, Deed deed, int need, Stat art) {
            this.id = id;
            this.deed = deed;
            this.need = need;
            this.art = art;
        }

        /** The kind of this name, or null for none, as for no order and for one from a later version. */
        @Nullable
        public static Kind named(String id) {
            for (Kind kind : values()) {
                if (kind.id.equals(id)) {
                    return kind;
                }
            }
            return null;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /**
     * This soul asks its Denreishinki for an order, on this day (the lesson's, {@link KidoLogic#lessonDay}). A member with
     * none out gets one, never of the kind it took last, while the day has any left. One with an order out hears what that
     * is, and gives it up by asking again. Anyone else hears why there is none.
     */
    public static void ask(Player player, long day, long now) {
        SoulData data = SoulLogic.get(player);
        ShinigamiProgress.Gotei record = Gotei.record(data);
        String refusal = !Gotei.enabled() ? "off" : Gotei.division(data) == null ? "no_division"
                : Gotei.mayServe(data, now) ? null : "asleep";
        if (refusal == null && Kind.named(record.order().kind()) != null) {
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
        List<Kind> kinds = Stream.of(Kind.values()).filter(kind -> !kind.id.equals(record.lastCommon())).toList();
        Kind kind = kinds.get(player.getRandom().nextInt(kinds.size()));
        Gotei.setRecord(data, record.withTaken(day, kind.id));
        give(player, data, kind);
        player.playNotifySound(ModSounds.DENREISHINKI_PING.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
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

    /** Gives a member this order, in place of any it had, and tells it so. False for a soul in no division: it gets none. */
    public static boolean give(Player player, SoulData data, Kind kind) {
        if (Gotei.division(data) == null) {
            return false;
        }
        Order order = new Order(kind.id, kind.need, 0, 0);
        Gotei.setRecord(data, Gotei.record(data).withOrder(order));
        data.orderAskedAt = SoulData.NEVER;
        tell(player, false, ChatFormatting.GOLD, "taken", what(order));
        return true;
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
     * @return whether one came
     */
    public static boolean call(ServerPlayer player, SoulData data, long now) {
        Order order = Gotei.record(data).order();
        Kind kind = Kind.named(order.kind());
        long wait = BleachConfig.get(BleachConfig.ORDER_TEAR_SECONDS) * 20L;
        if (kind == null || wait == 0L || now - data.orderCalledAt < wait || !Gotei.enabled() || !Gotei.mayServe(data, now)
                || !player.isAlive() || !player.gameMode.isSurvival()) {
            return false;
        }
        if (player.level().dimension() != Level.OVERWORLD) {
            tellLack(player, data, "human_world", now);
            return false;
        }
        int left = order.need() - order.done();
        boolean may = switch (kind.deed) {
            case FELLED -> GargantaEvents.mayOpenForOrder(player, data, left, now);
            case SENT_ON -> PlusEvents.mayWander(player, data) && PlusEvents.plusesNear(player, CALL_RANGE) < left;
        };
        if (!may) {
            return false;
        }
        boolean came = switch (kind.deed) {
            case FELLED -> GargantaEvents.openArrival(player, data, null, now, false);
            case SENT_ON -> bringPlus(player);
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
    private static boolean bringPlus(ServerPlayer player) {
        PlusSpirit plus = PlusEvents.wanderIn(player);
        if (plus != null) {
            GargantaEvents.pingPager(player, plus.position(), "message.bleach.denreishinki.plus");
        }
        return plus != null;
    }

    /**
     * This soul brought down a Hollow: it dealt the last blow, by the blade, an art or a Kidō. Every Hollow that lives as one
     * counts, a boss too, whether it was purified, slain or dragged to Hell. A devoured one does not, nor a practice Hollow,
     * which dies for its trial alone. Nor do a player's Hollow, who comes back and could be a friend, an inner Hollow and a
     * zanpakutō's spirit, which are part of a soul, or an Arrancar, who is no Hollow any more: none of those comes here.
     *
     * @param source the last blow, for an order that asks how the Hollow fell. None does yet
     */
    static void felled(Player player, Hollow hollow, DamageSource source) {
        deed(player, Deed.FELLED, 1);
    }

    /** Counts this many deeds of a soul towards the order it has out, if that asks for them. The last one ends the order. */
    public static void deed(Player player, Deed deed, int amount) {
        SoulData data = SoulLogic.get(player);
        Order order = Gotei.record(data).order();
        Kind kind = Kind.named(order.kind());
        if (kind == null || kind.deed != deed || !Gotei.enabled()
                || !Gotei.mayServe(data, player.level().getGameTime())) {
            return;
        }
        Order counted = new Order(order.kind(), order.need(), order.done() + amount, order.state());
        if (counted.done() >= counted.need()) {
            finish(player, data);
            return;
        }
        Gotei.setRecord(data, Gotei.record(data).withOrder(counted));
        tell(player, true, ChatFormatting.GOLD, "counted", what(counted), counted.need() - counted.done());
    }

    /**
     * Ends the order this member has out as done, whatever was left of it: it trains its art, keeps the member's post served
     * and counts towards the next seat. Whether there was one.
     */
    public static boolean finish(Player player, SoulData data) {
        Order order = Gotei.record(data).order();
        Kind kind = Kind.named(order.kind());
        if (kind == null) {
            return false;
        }
        int xp = BleachConfig.get(BleachConfig.ORDER_XP);
        Gotei.setRecord(data, Gotei.record(data).withServed());
        Gotei.served(player);
        tell(player, false, ChatFormatting.GOLD, "finished", what(order), xp, kind.art.displayName());
        SoulLogic.addStatXp(player, data, kind.art, xp);
        climb(player, data);
        return true;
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
            if (seat == HIGHEST_SEAT) {
                tell(player, false, ChatFormatting.GRAY, "top");
            }
        } else if (record.served() < asks(seat)) {
            tell(player, false, ChatFormatting.GRAY, "more", Gotei.seatName(next));
        } else if (next == NAMED_SEAT && !data.zanpakuto().named()) {
            tell(player, false, ChatFormatting.GRAY, "nameless");
        } else {
            Division division = Gotei.division(data);
            Gotei.setRecord(data, record.at(division, next));
            tell(player, false, ChatFormatting.GOLD, "risen", Gotei.label(division, next));
        }
    }

    /** The soul screen's row for the order this soul has out, or null for none. */
    @Nullable
    public static Component screenLine(SoulData data) {
        Order order = Gotei.record(data).order();
        return Gotei.enabled() && Kind.named(order.kind()) != null ? Component.translatable("message.bleach.order.counted",
                what(order), order.need() - order.done()) : null;
    }

    /** What this order asks, as it is said in a line about it. */
    private static Component what(Order order) {
        return Component.translatable("order.bleach." + order.kind(), order.need());
    }

    private static void tell(Player player, boolean actionBar, ChatFormatting colour, String key, Object... about) {
        player.displayClientMessage(Component.translatable("message.bleach.order." + key, about).withStyle(colour),
                actionBar);
    }
}
