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
        return (run, level) -> ground(level, x, z, SeireiteiPlan.PLATEAU_Y);
    }

    /** The ground in this column, or so high where the land is not made yet. */
    static BlockPos ground(ServerLevel level, int x, int z, int orElse) {
        return new BlockPos(x, level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? orElse : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** In the streets of Seireitei, which are all of one height. */
    static Spot street(int x, int z) {
        return (run, level) -> new BlockPos(x, SeireiteiPlan.PLATEAU_Y, z);
    }

    /** Out on the sand of Hueco Mundo, so far on from where the chapter begins there and so far to the left of that way ({@link StoryRun#sand}). */
    static Spot sand(int on, int left) {
        return (run, level) -> run.sand(level, on, left);
    }

    /** A place that the treasure hunts know too. */
    static Spot of(HuntPlace place) {
        return (run, level) -> place.at(level);
    }
}
