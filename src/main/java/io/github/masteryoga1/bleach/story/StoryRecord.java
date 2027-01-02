package io.github.masteryoga1.bleach.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.GlobalPos;

/**
 * How far a player is in the story adventure.
 *
 * @param done the names of the chapters it has been through to the end ({@link Chapter}), in whatever order
 * @param home where it stood as the first dream door took it into another world, until it is back there
 */
public record StoryRecord(List<String> done, Optional<GlobalPos> home) {
    /** How many chapters there are, and the one that ends the story. */
    public static final int ALL = Chapter.values().length;
    public static final Chapter LAST = Chapter.values()[ALL - 1];
    public static final StoryRecord NONE = new StoryRecord(List.of(), Optional.empty());
    public static final Codec<StoryRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().lenientOptionalFieldOf("done", List.of()).forGetter(StoryRecord::done),
            GlobalPos.CODEC.lenientOptionalFieldOf("home").forGetter(StoryRecord::home)).apply(instance, StoryRecord::new));

    public StoryRecord {
        done = List.copyOf(done);
    }

    public boolean has(Chapter chapter) {
        return done.contains(chapter.key());
    }

    /** How many of all there are it has been through. */
    public int count() {
        return (int) Arrays.stream(Chapter.values()).filter(this::has).count();
    }

    public boolean all() {
        return count() == ALL;
    }

    /** The first it has not been through, or null when it knows them all. */
    @Nullable
    public Chapter next() {
        return Arrays.stream(Chapter.values()).filter(chapter -> !has(chapter)).findFirst().orElse(null);
    }

    /** Whether this one is open to it: it knows it already, or all before it. */
    public boolean opens(Chapter chapter) {
        return has(chapter) || next() == chapter;
    }

    public StoryRecord with(Chapter chapter) {
        if (has(chapter)) {
            return this;
        }
        List<String> now = new ArrayList<>(done);
        now.add(chapter.key());
        return new StoryRecord(now, home);
    }

    public StoryRecord withHome(Optional<GlobalPos> at) {
        return new StoryRecord(done, at);
    }
}
