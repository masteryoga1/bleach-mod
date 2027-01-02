package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/** Where something of a scene is meant to be. Where that is built over, it is as near by as there is room ({@link StoryRun#spot}). */
@FunctionalInterface
public interface Spot {
    /** That block in this world, or null where there is no such place. */
    @Nullable
    BlockPos at(StoryRun run, ServerLevel level);

    /** The ground there, wherever it lies; where the land is not made yet, about as high as Seireitei. */
    static Spot on(int x, int z) {
        return (run, level) -> new BlockPos(x, level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? SeireiteiPlan.PLATEAU_Y : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** In the streets of Seireitei, which are all of one height. */
    static Spot street(int x, int z) {
        return (run, level) -> new BlockPos(x, SeireiteiPlan.PLATEAU_Y, z);
    }

    /** A place that the treasure hunts know too. */
    static Spot of(HuntPlace place) {
        return (run, level) -> place.at(level);
    }
}
