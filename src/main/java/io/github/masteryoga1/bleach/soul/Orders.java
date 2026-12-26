package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress.Gotei.Order;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

/**
 * A division's orders: what a member is told to do, the count of it, and the seats that orders raise it to. The one out is in
 * the member's record ({@link Order}), so it outlives death and log-out. It has no time to run out in, and nothing fails it.
 * It ends undone with the place it was given to: when its member leaves, moves, turns Hollow or has its seat or post set
 * anew. While a member may not serve ({@link Gotei#mayServe}), or with {@code [gotei] enabled} off, it waits and nothing
 * counts towards it.
 */
public final class Orders {
    /** The seat that asks for the sword's name as well, and the highest that orders alone lead to. */
    private static final int NAMED_SEAT = 10, HIGHEST_SEAT = 4;

    private Orders() {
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

    /** Gives a member this order, in place of any it had, and tells it so. False for a soul in no division: it gets none. */
    public static boolean give(Player player, SoulData data, Kind kind) {
        if (Gotei.division(data) == null) {
            return false;
        }
        Order order = new Order(kind.id, kind.need, 0, 0);
        Gotei.setRecord(data, Gotei.record(data).withOrder(order));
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

    /** What this order asks, as it is said in a line about it. */
    private static Component what(Order order) {
        return Component.translatable("order.bleach." + order.kind(), order.need());
    }

    private static void tell(Player player, boolean actionBar, ChatFormatting colour, String key, Object... about) {
        player.displayClientMessage(Component.translatable("message.bleach.order." + key, about).withStyle(colour),
                actionBar);
    }
}
