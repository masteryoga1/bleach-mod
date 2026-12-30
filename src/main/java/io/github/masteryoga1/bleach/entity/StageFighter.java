package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.SoulData;
import net.minecraft.world.entity.player.Player;

/**
 * One who fights a soul on a stage of its own ({@link io.github.masteryoga1.bleach.world.GameStage}) in a {@link Bout}, one of
 * Xcution or of the Visored: a {@link SparringShinigami}.
 */
public interface StageFighter {
    /** How many times an officer's health in a bout it has there. */
    double stageHealth();

    /** How many times an officer's blow in a bout its own is there. */
    double stageBlow();

    /** What the keys of the lines on its foe's action bar begin with. */
    String stageWords();

    /** The fight has ended so, and it has stood down. */
    void stageOver(Player soul, SoulData data, Bout.End how);
}
