package io.github.masteryoga1.bleach.entity;

import java.util.List;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.world.EspadaGround;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** One of Harribel's Tres Bestias, three who quarrel all day and fight as one: once one of them releases, all do. */
public abstract class Bestia extends Fraccion {
    /** How long after the one before her the next of them releases, in ticks. */
    public static final int IN_TURN = 12;

    protected Bestia(EntityType<? extends Bestia> type, Level level) {
        super(type, level);
    }

    /** The row of one of them, beside Harribel. */
    protected static Row row(String id, int number, float maxReiryoku, BossEvent.BossBarColor colour, String blade, int bladeColour) {
        return row(id, number, maxReiryoku, BleachConfig.HARRIBEL_BESTIAS_HEALTH, colour, BossEvent.BossBarColor.RED,
                EspadaGround.HARRIBEL, blade, bladeColour);
    }

    @Override
    protected String milestone() {
        return Milestones.TRES_BESTIAS;
    }

    /** The others who stand by their master still sealed release too, one after another. */
    @Override
    public void release(int untouchableTicks) {
        boolean first = !isReleased();
        super.release(untouchableTicks);
        NamedEspada hers = first && isReleased() ? master() : null;
        int turn = 0;
        for (Fraccion sister : hers == null ? List.<Fraccion>of() : hers.retinue.standing()) {
            if (sister != this && sister instanceof Bestia && !sister.isReleased()) {
                sister.releaseIn(IN_TURN * ++turn);
            }
        }
    }
}
