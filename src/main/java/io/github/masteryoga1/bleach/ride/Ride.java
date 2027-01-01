package io.github.masteryoga1.bleach.ride;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;

/**
 * A beast that is somebody's friend. Every field is lenient, so one from another version is never lost.
 *
 * @param bond      how many blocks its friend has ridden it; {@link #hearts} says what that makes
 * @param restUntil the game time until which it rests at home, as it was hurt too much
 * @param wellAt    the game time at which it is as well as can be again, at a point of health a second
 * @param cloth     the colour of its cloth, or {@link #AS_IT_COMES}
 */
public record Ride(String name, int bond, long restUntil, long wellAt, int cloth) {
    public static final int AS_IT_COMES = -1;
    /** As long as a name may be, as on an anvil. */
    public static final int NAME_LENGTH = 24;
    /** The blocks each heart but the first asks for. */
    private static final int[] HEARTS = {400, 1_500, 4_000, 8_000};
    public static final int MOST_HEARTS = HEARTS.length + 1;
    /** How long a point of health takes to heal; and more than it ever has. */
    private static final long HEAL_TICKS = 20L, MOST_WOUNDS = 200L;
    /** How much faster it runs with each heart but the first, of its first speed. */
    private static final double QUICKER = 0.05;

    public static final Codec<Ride> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.lenientOptionalFieldOf("name", "").forGetter(Ride::name),
            Codec.INT.lenientOptionalFieldOf("bond", 0).forGetter(Ride::bond),
            Codec.LONG.lenientOptionalFieldOf("rest_until", ShinigamiProgress.NEVER).forGetter(Ride::restUntil),
            Codec.LONG.lenientOptionalFieldOf("well_at", ShinigamiProgress.NEVER).forGetter(Ride::wellAt),
            Codec.INT.lenientOptionalFieldOf("cloth", AS_IT_COMES).forGetter(Ride::cloth)).apply(instance, Ride::new));

    public Ride {
        name = name.length() > NAME_LENGTH ? name.substring(0, NAME_LENGTH) : name;
        bond = Math.max(0, bond);
        cloth = cloth < 0 ? AS_IT_COMES : cloth & 0xFFFFFF;
    }

    static Ride fresh(String name) {
        return new Ride(name, 0, ShinigamiProgress.NEVER, ShinigamiProgress.NEVER, AS_IT_COMES);
    }

    /** One to {@link #MOST_HEARTS}. */
    public int hearts() {
        int hearts = 1;
        for (int need : HEARTS) {
            hearts += bond >= need ? 1 : 0;
        }
        return hearts;
    }

    /** What makes this many hearts. */
    public static int bondOf(int hearts) {
        return hearts <= 1 ? 0 : HEARTS[Math.min(hearts, MOST_HEARTS) - 2];
    }

    /** What its last heart began at and what the next asks for; the same twice once it has them all. */
    public int[] between() {
        int hearts = hearts(), from = bondOf(hearts);
        return new int[] {from, hearts == MOST_HEARTS ? from : HEARTS[hearts - 1]};
    }

    /** How many times as fast as at first it is with this many hearts. */
    public static double quickness(int hearts) {
        return 1.0 + QUICKER * (Math.min(hearts, MOST_HEARTS) - 1);
    }

    /** The ticks it has yet to rest. A time too far off is another world's. */
    public long rests(long now, long most) {
        long left = restUntil - now;
        return restUntil <= now || left > most ? 0L : left;
    }

    /** The health it still lacks. A time too far off is another world's. */
    public int wounds(long now) {
        long left = wellAt - now;
        return wellAt <= now || left > MOST_WOUNDS * HEAL_TICKS ? 0 : (int) ((left + HEAL_TICKS - 1) / HEAL_TICKS);
    }

    Ride withName(String called) {
        return new Ride(called, bond, restUntil, wellAt, cloth);
    }

    Ride withBond(int blocks) {
        return new Ride(name, blocks, restUntil, wellAt, cloth);
    }

    Ride withRest(long until) {
        return new Ride(name, bond, until, wellAt, cloth);
    }

    Ride withCloth(int colour) {
        return new Ride(name, bond, restUntil, wellAt, colour);
    }

    Ride withWounds(long now, int wounds) {
        return new Ride(name, bond, restUntil, wounds <= 0 ? ShinigamiProgress.NEVER : now + wounds * HEAL_TICKS, cloth);
    }
}
