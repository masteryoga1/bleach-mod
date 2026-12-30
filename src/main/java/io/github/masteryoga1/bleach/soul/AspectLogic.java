package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/** The rules of the aspects of death an Arrancar has won ({@link DeathAspect}), on both sides. */
public final class AspectLogic {
    /** What full mastery adds to an aspect's strength, and the share of its rest that it takes away: a Quincy's letter's. */
    private static final float MASTERY_ADDS = 0.5F, MASTERY_SPARES = 0.25F;

    private AspectLogic() {
    }

    public static AspectRecord record(SoulData data) {
        return SegundaEtapa.record(data).aspects();
    }

    /** Every change goes through here, so the soul is marked for syncing. */
    public static void set(SoulData data, AspectRecord record) {
        HollowProgress.Arrancar arrancar = data.hollow().arrancar();
        data.setHollow(data.hollow().withArrancar(arrancar.withEspada(arrancar.espada().withAspects(record))));
    }

    /** The aspects of the seats this Arrancar has won, the first seat's first; none for another soul. */
    public static List<DeathAspect> won(SoulData data) {
        return !ArrancarLogic.isArrancar(data) ? List.of()
                : SegundaEtapa.record(data).seats().stream().flatMap(seat -> DeathAspect.of(seat).stream()).toList();
    }

    /** The one it has taken up, or the first it has. */
    public static Optional<DeathAspect> borne(SoulData data) {
        List<DeathAspect> won = won(data);
        Optional<DeathAspect> taken = DeathAspect.of(record(data).seat()).filter(won::contains);
        return taken.isPresent() ? taken : won.stream().findFirst();
    }

    /** How far this aspect is mastered, from 0 to 1. */
    private static float mastered(SoulData data, DeathAspect aspect) {
        return record(data).mastered(aspect.seat()) / (float) AspectRecord.FULL;
    }

    /** How many times as strong mastery makes it: from 1, new to it, to one and a half. */
    public static float strength(SoulData data, DeathAspect aspect) {
        return 1.0F + MASTERY_ADDS * mastered(data, aspect);
    }

    /** What its art does: so many times its bearer's full Cero as it is now released, and more as it is mastered. */
    public static float harm(SoulData data, DeathAspect aspect, boolean full) {
        return harm(data, aspect, aspect.share(full));
    }

    /** The same for so many full Ceros. */
    static float harm(SoulData data, DeathAspect aspect, double share) {
        return (float) (HollowCero.damage(data, ArrancarLogic.ceroForm(data)) * share * strength(data, aspect));
    }

    /** The reiryoku that calling on it takes. */
    public static float cost(SoulData data, DeathAspect aspect) {
        return (float) (data.maxReiryoku() * aspect.cost());
    }

    /** Whether its bearer has that much, and enough beside it for the Resurrección to go on. */
    public static boolean affords(SoulData data, DeathAspect aspect) {
        return data.reiryoku() - cost(data, aspect)
                >= BleachConfig.get(BleachConfig.RESURRECCION_END_FRACTION) * data.maxReiryoku();
    }

    /** How long it rests after a call, in ticks, for this soul. */
    public static int rest(SoulData data, DeathAspect aspect) {
        return Math.round(aspect.rest() * (1.0F - MASTERY_SPARES * mastered(data, aspect)));
    }

    /** The soul screen's row, with the name of the key: the seat, its aspect and how far it is mastered. Null for none. */
    @Nullable
    public static Component screenLine(SoulData data, Component key) {
        return borne(data).<Component>map(aspect -> Component.translatable("screen.bleach.soul.aspect", aspect.seat(),
                aspect.displayName(), record(data).mastered(aspect.seat()), key)).orElse(null);
    }
}
