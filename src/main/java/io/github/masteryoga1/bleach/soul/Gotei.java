package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Service in the Gotei 13: who may serve, when a service ends, and what a seat is called. A member's record
 * ({@link ShinigamiProgress.Gotei}) travels with the soul, so whatever only reads it answers on its owner's client too.
 *
 * <p>With {@code [gotei] enabled} off every record rests as it is: no service ends, and the soul screen says nothing of it.
 */
public final class Gotei {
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
     * Ends the service of a member who is no Shinigami any more, and tells it so, once: the record goes with it. Asked once a
     * second. Dying ends nothing for a soul that comes back a Shinigami; one torn apart comes back Human, and is out.
     */
    public static void keep(Player player, SoulData data) {
        Division division = division(data);
        if (division == null || outsider(data) == null || !enabled()) {
            return;
        }
        setRecord(data, ShinigamiProgress.Gotei.NONE);
        player.displayClientMessage(Component.translatable("message.bleach.gotei.ended", division.displayName())
                .withStyle(ChatFormatting.GRAY), false);
    }

    /** The words for a seat: 20 to 3, or 0 for a member without one. */
    public static Component seatName(int seat) {
        return Component.translatable("rank.bleach.gotei.seat." + seat);
    }

    /** A place in the Gotei 13 as it is said, "Sixth Division, Ninth Seat". */
    public static Component label(Division division, int seat) {
        return Component.translatable("rank.bleach.gotei", division.displayName(), seatName(seat));
    }

    /** The soul screen's row for this soul, or null for none. */
    @Nullable
    public static Component screenLine(SoulData data) {
        Division division = division(data);
        return division != null && enabled() ? label(division, record(data).seat()) : null;
    }
}
