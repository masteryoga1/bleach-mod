package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.hunt.HuntPlace;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Where something of a scene is meant to be. Where that is built over, it is as near by as there is room ({@link StoryRun#spot}). */
@FunctionalInterface
public interface Spot {
    /** That block in this world, or null where there is no such place. */
    @Nullable
    BlockPos at(StoryRun run, ServerLevel level);

    /** A place that the treasure hunts know too. */
    static Spot of(HuntPlace place) {
        return (run, level) -> place.at(level);
    }
}
