package io.github.masteryoga1.bleach.entity;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** One dazed, or gone into hiding, does nothing else meanwhile. */
final class StandsStill extends Goal {
    private final Mob fighter;
    private final BooleanSupplier still;

    StandsStill(Mob fighter, BooleanSupplier still) {
        this.fighter = fighter;
        this.still = still;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return still.getAsBoolean();
    }

    @Override
    public void start() {
        fighter.getNavigation().stop();
    }
}
