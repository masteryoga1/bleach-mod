package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of the two who hang about the foot of Orihime's tower and let nobody up, Loly and Menoly: they serve no Espada, and
 * are kept at their posts as those who lost their seats are, each with a wait of her own once beaten.
 */
public abstract class Warden extends Fraccion {
    protected Warden(EntityType<? extends Warden> type, Level level) {
        super(type, level);
    }

    /** Beside nobody. */
    @Override
    protected Vec3 place() {
        return Vec3.ZERO;
    }

    @Override
    protected String milestone() {
        return Milestones.CELL_WARDENS;
    }
}
