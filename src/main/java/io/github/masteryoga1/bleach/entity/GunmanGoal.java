package io.github.masteryoga1.bleach.entity;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Starrk released, on his feet, in place of the kind's blade, which would walk him to 2.5 blocks of his foe: he stands and
 * faces it, walks only to have it in sight again, and steps off from who is near; and as he draws, his foe there or gone, he
 * neither walks nor steps. Ticked every other tick, as goals are.
 */
final class GunmanGoal extends Goal {
    /** For how many of its ticks his foe is out of his sight before he walks after it: 3 seconds. */
    private static final int LOST = 30;
    private final Starrk his;
    private int lost;

    GunmanGoal(Starrk his) {
        this.his = his;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity foe = his.getTarget();
        return his.isReleased() && (his.handsEmpty() || foe != null && foe.isAlive() && his.mayFight());
    }

    @Override
    public void tick() {
        LivingEntity foe = his.getTarget();
        if (foe != null) {
            his.getLookControl().setLookAt(foe, 30.0F, 30.0F);
            lost = his.getSensing().hasLineOfSight(foe) ? 0 : lost + 1;
            if (lost == 0) {
                his.getNavigation().stop();
            } else if (lost > LOST && lost % 5 == 1 && !his.handsEmpty()) {
                his.getNavigation().moveTo(foe, 0.8);
            }
        }
        his.stepsAway();
    }
}
