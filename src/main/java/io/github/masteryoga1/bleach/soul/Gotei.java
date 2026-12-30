package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Service in the Gotei 13: who may serve, how a soul joins a division, moves to another and leaves, who holds a post, when
 * a service ends, and what a seat is called. A member's record ({@link ShinigamiProgress.Gotei}) travels with the soul, so
 * whatever only reads it answers on its owner's client too. A post is the server's as well, one soul's alone
 * ({@link DivisionPosts}).
 *
 * <p>With {@code [gotei] enabled} off every record and post rests as it is: no service ends, and the soul screen says
 * nothing of it.
 */
public final class Gotei {
    /** The seat from which a member's own Senkaimon comes out in its division's yard. */
    private static final int YARD_SEAT = 10;

    private Gotei() {
    }

    public static boolean enabled() {
        return BleachConfig.get(BleachConfig.GOTEI_ENABLED);
    }

    public static ShinigamiProgress.Gotei record(SoulData data) {
        return data.shinigami().gotei();
    }

    public static void setRecord(SoulData data, ShinigamiProgress.Gotei record) {
        data.setShinigami(data.shinigami().withGotei(record));
    }

    /** The division this soul belongs to, or null for none. */
    @Nullable
    public static Division division(SoulData data) {
        return Division.of(record(data).division());
    }

    /**
     * What keeps this soul out of the Gotei 13, as the last word of the lang key that says so, or null for a Shinigami. A
     * living Substitute stays out until that life ends, and a Visored is a Shinigami here as anywhere.
     */
    @Nullable
    public static String outsider(SoulData data) {
        return switch (data.state()) {
            case SHINIGAMI -> null;
            case HOLLOW, ARRANCAR -> "hollow";
            default -> ShinigamiLogic.isSubstitute(data) ? "substitute"
                    : ShinigamiLogic.isStudent(data) ? "student" : "not_shinigami";
        };
    }

    /**
     * Whether this soul may serve now: a Shinigami whose power is its own, neither lent away nor in the hands of the Hollow
     * inside. A member who may not only waits. The Hollow's hold is known on the server alone.
     */
    public static boolean mayServe(SoulData data, long now) {
        return outsider(data) == null && !ShinigamiLogic.isPowerLent(data, now) && !VisoredLogic.takenOver(data);
    }

    /**
     * Where in Soul Society this member's own Senkaimon brings it: its division's yard ({@link Division#yard}) from the Tenth
     * Seat up, posts too. Null for anyone else, and for a member that may not serve.
     */
    @Nullable
    public static Vec3 home(SoulData data, long now) {
        int seat = record(data).seat();
        Division division = division(data);
        return division != null && seat != 0 && seat <= YARD_SEAT && enabled() && mayServe(data, now)
                ? division.yard() : null;
    }

    /** Whether this soul is a Shinigami in no division yet, while the server keeps ranks: one to be told where to join. */
    public static boolean unplaced(SoulData data) {
        return enabled() && outsider(data) == null && division(data) == null;
    }

    /** Whether this seat is a post, a captain's or a lieutenant's, which one soul a division holds. */
    public static boolean isPost(int seat) {
        return seat == ShinigamiProgress.Gotei.CAPTAIN || seat == ShinigamiProgress.Gotei.LIEUTENANT;
    }

    /**
     * Whether no player may hold this post: the First's captain, as the Captain-Commander keeps his own, and under
     * {@code [gotei] canon_posts} each post that canon fills ({@link Division#vacant}).
     */
    public static boolean closed(DivisionPosts.Post post) {
        return post.division() == Division.FIRST && post.seat() == ShinigamiProgress.Gotei.CAPTAIN
                || BleachConfig.get(BleachConfig.CANON_POSTS) && !post.division().vacant(post.seat());
    }

    /** Whether this soul, a Third Seat or a lieutenant, has this post above it, and a player may win it ({@link #closed}). */
    public static boolean postAbove(SoulData data, int post) {
        Division division = division(data);
        int seat = record(data).seat();
        return enabled() && division != null && seat > post && seat <= ShinigamiProgress.Gotei.THIRD_SEAT
                && !closed(new DivisionPosts.Post(division, post));
    }

    /** Whether six captains speak for this member, of any seat, and its division's captaincy may be won ({@link CaptainGame#vouchedFor}). */
    public static boolean vouchedFor(SoulData data) {
        Division division = division(data);
        return enabled() && division != null && record(data).seat() > ShinigamiProgress.Gotei.CAPTAIN && CaptainGame.vouchedFor(data)
                && !closed(new DivisionPosts.Post(division, ShinigamiProgress.Gotei.CAPTAIN));
    }

    /**
     * What this member may win next by crossing blades, as the keys of the words that tell it so end, or null for nothing:
     * the Third Seat, at the "top" of what orders alone bring, the lieutenant's "badge", the "haori" of a captain, or, for a
     * Third Seat with both posts above it, the "badge_or_haori".
     */
    @Nullable
    static String bladesFor(SoulData data) {
        boolean badge = postAbove(data, ShinigamiProgress.Gotei.LIEUTENANT);
        boolean haori = postAbove(data, ShinigamiProgress.Gotei.CAPTAIN);
        return enabled() && record(data).seat() == Orders.HIGHEST_SEAT ? "top"
                : badge && haori ? "badge_or_haori" : badge ? "badge" : haori ? "haori" : null;
    }

    /**
     * Gives this soul this place, with nothing served there yet, and enters a post in the register. A post it held before is
     * given up. Whoever held the new one learns of it at the next look at them ({@link #keep}).
     */
    public static void place(Player player, SoulData data, DivisionPosts posts, Division division, int seat, long now) {
        if (isPost(seat)) {
            posts.take(new DivisionPosts.Post(division, seat), player.getUUID(), player.getGameProfile().getName(), now);
        } else {
            posts.release(player.getUUID());
        }
        setRecord(data, record(data).at(division, seat));
    }

    /** Takes this soul out of its division: its record goes, and with it any post it held. */
    public static void leave(Player player, SoulData data, DivisionPosts posts) {
        posts.release(player.getUUID());
        setRecord(data, ShinigamiProgress.Gotei.NONE);
    }

    /** Takes this soul into this division, without a seat, and tells it so. Whether it may serve is asked before. */
    public static void join(Player player, SoulData data, DivisionPosts posts, Division division, long now) {
        place(player, data, posts, division, 0, now);
        tell(player, "message.bleach.gotei.joined", division.displayName(), ChatFormatting.GOLD);
    }

    /**
     * Moves a member to this division on this day (the lesson's, {@link KidoLogic#lessonDay}), with the seat it had, and
     * tells it so. A post stays behind, empty, and its holder comes as a Third Seat. An order still out is the old
     * division's and ends, and so does the count towards the next seat. Whether it may is asked before, by
     * {@link #mayServe} and {@link #moveWait}.
     */
    public static void move(Player player, SoulData data, DivisionPosts posts, Division division, long day, long now) {
        int seat = record(data).seat();
        place(player, data, posts, division, isPost(seat) ? ShinigamiProgress.Gotei.THIRD_SEAT : seat, now);
        setRecord(data, record(data).movedOn(day));
        tell(player, "message.bleach.gotei.moved", label(division, record(data).seat()), ChatFormatting.GOLD);
    }

    /**
     * The days left before this member may move to another division again, 0 if it may now: {@code [gotei] move_days} from
     * the last move. The first division a soul joins is no move. A day ahead of today, as after the clock was set back, is
     * waited out no longer.
     */
    public static long moveWait(SoulData data, long day) {
        long since = day - record(data).movedDay();
        return since < 0L ? 0L : Math.max(0L, BleachConfig.get(BleachConfig.MOVE_DAYS) - since);
    }

    /**
     * Takes a member out of its division as it asked, and tells it so. Unlike {@link #leave} this keeps the days its record
     * counts by, so whoever leaves and joins again has no day's turn twice.
     */
    public static void resign(Player player, SoulData data, DivisionPosts posts) {
        ShinigamiProgress.Gotei record = record(data);
        leave(player, data, posts);
        setRecord(data, record.resigned());
        tell(player, "message.bleach.gotei.left", Division.of(record.division()).displayName(), ChatFormatting.GRAY);
    }

    /**
     * Keeps a real player's place right, once a second. A game test's mock and another mod's fake player never reach the
     * server's register, so neither holds a post there.
     */
    public static void keep(Player player, SoulData data) {
        if (player instanceof ServerPlayer real && !(player instanceof FakePlayer)) {
            keep(player, data, DivisionPosts.get(real.server), BossLedger.now(real.server));
        }
    }

    /** Notes that a real player served its division now, as by an order finished: it keeps the post it holds, if any. */
    public static void served(Player player) {
        if (player instanceof ServerPlayer real && !(player instanceof FakePlayer)) {
            DivisionPosts.get(real.server).served(real.getUUID(), BossLedger.now(real.server));
        }
    }

    /**
     * The same by this register, for any player. Each change is told once, as nothing is left to change at the next look.
     * <ul>
     * <li>A member who is no Shinigami any more loses its record and its post. Dying ends nothing for a soul that comes back
     *     a Shinigami; one torn apart comes back Human, and is out.</li>
     * <li>A post the register has as this soul's is its post, whatever its record says.</li>
     * <li>A post only the record has is entered in the register while nobody holds it there, so a lost file fills again as
     *     its holders come back. Held by another, or closed, or if this soul was struck, it leaves a Third Seat.</li>
     * </ul>
     */
    public static void keep(Player player, SoulData data, DivisionPosts posts, long now) {
        if (!enabled()) {
            return;
        }
        UUID id = player.getUUID();
        Division division = division(data);
        if (outsider(data) != null) {
            leave(player, data, posts);
            if (division != null) {
                tell(player, "message.bleach.gotei.ended", division.displayName(), ChatFormatting.GRAY);
            }
            return;
        }
        ShinigamiProgress.Gotei record = record(data);
        DivisionPosts.Post claimed = isPost(record.seat()) ? new DivisionPosts.Post(division, record.seat()) : null;
        DivisionPosts.Post held = posts.postOf(id);
        if (held != null && !closed(held)) {
            posts.rename(id, player.getGameProfile().getName());
            if (!held.equals(claimed)) {
                setRecord(data, record.at(held.division(), held.seat()));
                tell(player, "message.bleach.gotei.post.restored", label(held.division(), held.seat()), ChatFormatting.GOLD);
            }
            return;
        }
        // A strike has done its work at this look, whatever the record names.
        boolean struck = posts.release(id);
        if (claimed == null) {
            return;
        }
        if (!struck && !closed(claimed) && posts.holder(claimed) == null) {
            posts.take(claimed, id, player.getGameProfile().getName(), now);
            return;
        }
        setRecord(data, record.at(division, ShinigamiProgress.Gotei.THIRD_SEAT));
        tell(player, "message.bleach.gotei.post.lost", label(division, claimed.seat()), ChatFormatting.GRAY);
    }

    /** One line in chat, about this division or this place. */
    private static void tell(Player player, String key, Component what, ChatFormatting colour) {
        player.displayClientMessage(Component.translatable(key, what).withStyle(colour), false);
    }

    /** The words for a seat: 20 to 3, 2 for a lieutenant and 1 for a captain, or 0 for a member without one. */
    public static Component seatName(int seat) {
        return Component.translatable("rank.bleach.gotei.seat." + seat);
    }

    /** A place in the Gotei 13 as it is said: "Sixth Division, Ninth Seat", but "Captain of the Sixth Division". */
    public static Component label(Division division, int seat) {
        return isPost(seat) ? Component.translatable("rank.bleach.gotei.post", seatName(seat), division.displayName())
                : Component.translatable("rank.bleach.gotei", division.displayName(), seatName(seat));
    }

    /** The soul screen's row for this soul: a member's place, where a Shinigami of no division may ask for one, or null. */
    @Nullable
    public static Component screenLine(SoulData data) {
        Division division = division(data);
        return unplaced(data) ? Component.translatable("screen.bleach.soul.gotei.none")
                : division != null && enabled() ? label(division, record(data).seat()) : null;
    }

    /** Its row for a member that has served all its seat asks and may ask for a bout for the next, or null. */
    @Nullable
    public static Component boutLine(SoulData data) {
        String prize = bladesFor(data);
        return prize != null && Orders.leftForBout(data) == 0
                ? Component.translatable("screen.bleach.soul.gotei.bout." + prize) : null;
    }
}
