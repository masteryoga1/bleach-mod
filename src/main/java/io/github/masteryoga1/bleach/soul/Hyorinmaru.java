package io.github.masteryoga1.bleach.soul;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Hyōrinmaru's cold: the blows of his released blade lay {@link RimeEffect coats of rime}. */
final class Hyorinmaru {
    /** The share of a swing past which vanilla has it sweep: hurried blows, which land more often, lay nothing. */
    private static final float FULL_SWING = 0.9F;

    private Hyorinmaru() {
    }

    /** A blow of his that did harm lays a coat, if swung in full, and so on each body that its sweep takes along. */
    static void struck(Player wielder, LivingEntity target) {
        if (target.isAlive() && wielder.getAttackStrengthScale(0.5F) > FULL_SWING) {
            RimeEffect.lay(target, 1, wielder);
        }
    }
}
