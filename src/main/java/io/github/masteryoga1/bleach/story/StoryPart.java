package io.github.masteryoga1.bleach.story;

import javax.annotation.Nullable;

/** Whoever or whatever is there for a {@link StoryRun} alone: those who are in it see it, and nobody else. */
public interface StoryPart {
    /** The adventure it belongs to; null on a client. */
    @Nullable
    StoryRun run();
}
