package io.github.masteryoga1.bleach.soul;

import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/**
 * Service in the Gotei 13: who is kept out of it, and what a place in it is called. A member's record
 * ({@link ShinigamiProgress.Gotei}) travels with the soul, so whatever only reads it answers on its owner's client too.
 */
public final class Gotei {
    private Gotei() {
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

    /** The words for a seat: 20 to 3, or 0 for a member without one. */
    public static Component seatName(int seat) {
        return Component.translatable("rank.bleach.gotei.seat." + seat);
    }

    /** A place in the Gotei 13 as it is said, "Sixth Division, Ninth Seat". */
    public static Component label(Division division, int seat) {
        return Component.translatable("rank.bleach.gotei", division.displayName(), seatName(seat));
    }
}
