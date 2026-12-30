package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.Schrift;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;

/**
 * The rules of a Quincy's own letter: who may drink of the emperor's cup, what the letter costs and how long it rests, and
 * how strong it is as it is mastered. Like {@link QuincyArtsLogic}, these only read; {@link SchriftEvents} acts on them.
 */
public final class SchriftLogic {
    /** What full mastery adds to a letter's strength, and the share of its rest that it takes away. */
    private static final float MASTERY_ADDS = 0.5F, MASTERY_SPARES = 0.25F;

    private SchriftLogic() {
    }

    public static SchriftRecord record(SoulData data) {
        return data.quincy().schrift();
    }

    /** Every change goes through here, so the soul is marked for syncing. */
    public static void set(SoulData data, SchriftRecord record) {
        data.setQuincy(data.quincy().withSchrift(record));
    }

    /** The letter this soul bears, if its Quincy power has awakened. */
    public static Optional<Schrift> letter(SoulData data) {
        return QuincyLogic.isAwakened(data) ? record(data).letter() : Optional.empty();
    }

    public static boolean bears(SoulData data, Schrift letter) {
        return letter(data).filter(borne -> borne == letter).isPresent();
    }

    /** Whether its letter answers only with the Quincy Cross in hand, as one trained in the Shinigami arts has the key for those too. */
    public static boolean needsCross(SoulData data) {
        return ShinigamiLogic.spirituallyTrained(data);
    }

    /** How far its letter is mastered, from 0 to 1. */
    private static float mastered(SoulData data) {
        return record(data).mastered() / (float) SchriftRecord.FULL;
    }

    /** How many times as strong mastery makes its letter: from 1, new to it, to one and a half. */
    public static float strength(SoulData data) {
        return 1.0F + MASTERY_ADDS * mastered(data);
    }

    /** What a blow of its letter does: so many times its full-draw Heilig Pfeil, and more as the letter is mastered. */
    public static float harm(SoulData data, double share) {
        return (float) (QuincyArtsLogic.boostedFullDamage(data) * share * strength(data));
    }

    /** The reishi that calling on this letter takes. */
    public static float cost(SoulData data, Schrift letter) {
        return (float) (QuincyLogic.maxReishi(data) * letter.cost());
    }

    /** How long this letter rests after a call, in ticks, for this soul. */
    public static int rest(SoulData data, Schrift letter) {
        return Math.round(letter.rest() * (1.0F - MASTERY_SPARES * mastered(data)));
    }

    // ---- The cup ----

    /** The letters the cup offers, in the order its blood shows them. */
    public static List<Schrift> offered() {
        return List.of(Schrift.values());
    }

    /** The letter it shows after this one, or the first. */
    public static Schrift after(@Nullable Schrift shown) {
        List<Schrift> all = offered();
        return shown == null ? all.getFirst() : all.get((all.indexOf(shown) + 1) % all.size());
    }

    /**
     * Why the emperor's blood does not answer this soul, as a {@code message.bleach.emperors_cup.*} key, or null if it does:
     * no Quincy, one whose full form is still to come, or one that cannot use its power now.
     */
    @Nullable
    public static String cupRefusal(SoulData data) {
        if (!QuincyLogic.isAwakened(data)) {
            return "message.bleach.emperors_cup.no_quincy";
        }
        if (!QuincyArtsLogic.vollUnlocked(data)) {
            return "message.bleach.emperors_cup.not_yet";
        }
        return QuincyLogic.canUsePowers(data) ? null : "message.bleach.emperors_cup.powerless";
    }

    /** Ticks until a soul with a letter may drink another: none for one without. */
    public static long settles(SoulData data, long now) {
        SchriftRecord record = record(data);
        long wait = (long) BleachConfig.get(BleachConfig.SCHRIFT_CHANGE_DAYS) * Level.TICKS_PER_DAY;
        return record.letter().isEmpty() ? 0L : Math.clamp(record.drankAt() + wait - now, 0L, wait);
    }

    // ---- Loading ----

    /** Puts saved times back in reach of the world's: no rest is longer than its letter's, and no drink is still to come. */
    static SchriftRecord normalise(SchriftRecord record, long now) {
        long latest = now + record.letter().map(Schrift::rest).orElse(0);
        SchriftRecord out = record.readyAt() > latest ? record.withReadyAt(latest) : record;
        return out.drankAt() > now ? out.withDrankAt(now) : out;
    }
}
