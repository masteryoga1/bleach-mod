package io.github.masteryoga1.bleach.pet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;

/**
 * A little spirit that is somebody's friend. Times are game times. Every field is lenient, so one from another version is
 * never lost.
 *
 * @param bond   how fond it is of its friend; {@link #hearts} says what that makes
 * @param fedAt  when it was last fed
 * @param giftAt when it last brought something
 * @param ribbon the colour of its ribbon, or {@link #NO_RIBBON}
 * @param merryUntil until when it does as much for its friend as a best friend does, for a cookie it had
 */
public record Pet(String name, int bond, long fedAt, long strokedAt, long giftAt, int ribbon, long merryUntil) {
    public static final int NO_RIBBON = -1;
    /** As long as a name may be, as on an anvil. */
    public static final int NAME_LENGTH = 24;
    /** How long a cookie makes it merry, and an extra yummy one. */
    private static final long MERRY = 12_000L, MERRIER = 18_000L;
    /** The ticks a meal lasts, a Minecraft day, and how long after one there is no room for the next. */
    public static final long FULL = 24_000L, ROOM = 6_000L;
    /** What each heart but the first asks for. */
    private static final int[] HEARTS = {40, 100, 200, 350};
    public static final int MOST_HEARTS = HEARTS.length + 1;

    public static final Codec<Pet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", "").forGetter(Pet::name),
            Codec.INT.lenientOptionalFieldOf("bond", 0).forGetter(Pet::bond),
            Codec.LONG.lenientOptionalFieldOf("fed_at", ShinigamiProgress.NEVER).forGetter(Pet::fedAt),
            Codec.LONG.lenientOptionalFieldOf("stroked_at", ShinigamiProgress.NEVER).forGetter(Pet::strokedAt),
            Codec.LONG.lenientOptionalFieldOf("gift_at", ShinigamiProgress.NEVER).forGetter(Pet::giftAt),
            Codec.INT.lenientOptionalFieldOf("ribbon", NO_RIBBON).forGetter(Pet::ribbon),
            Codec.LONG.lenientOptionalFieldOf("merry_until", ShinigamiProgress.NEVER).forGetter(Pet::merryUntil)).apply(instance, Pet::new));

    public Pet {
        name = name.length() > NAME_LENGTH ? name.substring(0, NAME_LENGTH) : name;
        bond = Math.max(0, bond);
        ribbon = ribbon < 0 ? NO_RIBBON : ribbon & 0xFFFFFF;
    }

    /** One that has just made a friend, and eaten. */
    static Pet fresh(String name, long now) {
        return new Pet(name, 0, now, ShinigamiProgress.NEVER, now, NO_RIBBON, ShinigamiProgress.NEVER);
    }

    /** One to {@link #MOST_HEARTS}. */
    public int hearts() {
        int hearts = 1;
        for (int need : HEARTS) {
            hearts += bond >= need ? 1 : 0;
        }
        return hearts;
    }

    /** What its last heart began at and what the next asks for; the same twice once it has them all. */
    public int[] between() {
        int hearts = hearts();
        int from = hearts == 1 ? 0 : HEARTS[hearts - 2];
        return new int[] {from, hearts == MOST_HEARTS ? from : HEARTS[hearts - 1]};
    }

    /** What makes this many hearts. */
    public static int bondOf(int hearts) {
        return hearts <= 1 ? 0 : HEARTS[Math.min(hearts, MOST_HEARTS) - 2];
    }

    /** The share of its last meal that is left. A time yet to come is another world's, and counts for nothing. */
    public float fullness(long now) {
        long since = now - fedAt;
        return since < 0 || since >= FULL ? 0.0F : 1.0F - since / (float) FULL;
    }

    public boolean isHungry(long now) {
        return fullness(now) <= 0.0F;
    }

    public boolean hasRoom(long now) {
        return now - fedAt < 0 || now - fedAt >= ROOM;
    }

    public static long merry(boolean yummy) {
        return yummy ? MERRIER : MERRY;
    }

    /** Whether a cookie still does its good. A time too far off is another world's. */
    public boolean isMerry(long now) {
        return now < merryUntil && merryUntil - now <= MERRIER;
    }

    /** The hearts its help goes by: all of them while it is merry. */
    public int helpHearts(long now) {
        return isMerry(now) ? MOST_HEARTS : hearts();
    }

    Pet withMerry(long until) {
        return new Pet(name, bond, fedAt, strokedAt, giftAt, ribbon, until);
    }

    Pet withName(String called) {
        return new Pet(called, bond, fedAt, strokedAt, giftAt, ribbon, merryUntil);
    }

    Pet withBond(int fondness) {
        return new Pet(name, fondness, fedAt, strokedAt, giftAt, ribbon, merryUntil);
    }

    Pet withFed(long now) {
        return new Pet(name, bond, now, strokedAt, giftAt, ribbon, merryUntil);
    }

    Pet withStroked(long now) {
        return new Pet(name, bond, fedAt, now, giftAt, ribbon, merryUntil);
    }

    Pet withGift(long now) {
        return new Pet(name, bond, fedAt, strokedAt, now, ribbon, merryUntil);
    }

    Pet withRibbon(int colour) {
        return new Pet(name, bond, fedAt, strokedAt, giftAt, colour, merryUntil);
    }
}
