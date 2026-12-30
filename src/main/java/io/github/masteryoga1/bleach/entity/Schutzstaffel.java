package io.github.masteryoga1.bleach.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * One of the Schutzstaffel, the emperor's own guard, stronger than the others of the Sternritter and like them in all but
 * this: it robs nobody of a Bankai, having no need of one; it comes with no invasion; and at home in the keep of Silbern it
 * never leaves its room.
 */
public abstract class Schutzstaffel extends Sternritter {
    private static final int EXPERIENCE = 250;

    protected Schutzstaffel(EntityType<? extends Schutzstaffel> type, Level level) {
        super(type, level);
        xpReward = EXPERIENCE;
    }

    @Override
    protected boolean robs() {
        return false;
    }

    @Override
    protected boolean staysIn() {
        return true;
    }
}
