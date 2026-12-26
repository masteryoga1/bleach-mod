package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.BloodlineChoice;
import net.minecraft.util.RandomSource;

/**
 * The rules of Fullbring: who is born with it. A Fullbringer is a living Human whose mother survived
 * a Hollow before they were born, so they carry traces of Hollow power; the trait is settled once, by
 * the same question as Quincy blood. Its progress is kept in {@link FullbringProgress}.
 */
public final class FullbringLogic {
    private FullbringLogic() {
    }

    /** Whether this soul was born with the Fullbring trait. A soul given Fullbring power by command counts too. */
    public static boolean isBorn(SoulData data) {
        return data.fullbring().born() || data.tier(PowerPath.FULLBRING) > 0;
    }

    /**
     * Whether an answer to the bloodline question brings the Fullbring trait: always for a survivor's child,
     * never for one who answered Human or Quincy, and now and then when fate decides, whatever blood it gave, as
     * Ichigo's mother was a Quincy who survived a Hollow.
     */
    public static boolean rollBorn(BloodlineChoice choice, RandomSource random) {
        return switch (choice) {
            case SURVIVOR -> true;
            case FATE -> random.nextDouble() < BleachConfig.get(BleachConfig.FULLBRING_BIRTH_CHANCE);
            case HUMAN, QUINCY -> false;
        };
    }

    /**
     * Settles a soul given a Fullbring tier by command before it was asked: it was born a Fullbringer, and
     * nobody asks it about its birth.
     *
     * @return true if it changed anything
     */
    public static boolean settleOldSave(SoulData data) {
        if (data.quincy().decided() || data.tier(PowerPath.FULLBRING) <= 0) {
            return false;
        }
        data.setFullbring(data.fullbring().withBorn(true));
        data.setQuincy(data.quincy().withDecided(true));
        return true;
    }
}
