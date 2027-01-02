package io.github.masteryoga1.bleach.story;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** One thing to do in a {@link Chapter}. It holds nothing of those who play it: how far they are stands in their {@link StoryRun}. */
public abstract class Scene {
    /** From how near by what is there can be seen, and from how far off it is gone again. */
    static final double NEAR = 48.0, GONE = 72.0;

    Chapter chapter;
    private final String key;
    /** Where it is played, if not where its chapter is. */
    @Nullable
    private ResourceKey<Level> world;

    Scene(String key) {
        this.key = key;
    }

    public final String key() {
        return key;
    }

    /** What is to be done, in words; or with more behind its name, something that is said there. */
    MutableComponent words(String more, Object... about) {
        return Component.translatable("story.bleach." + chapter.key() + "." + key + more, about);
    }

    /** What is to be done right now. */
    public MutableComponent tells(StoryRun run) {
        return words("");
    }

    /** It is played in this world, and not in that of its chapter. */
    Scene in(ResourceKey<Level> world) {
        this.world = world;
        return this;
    }

    public final ResourceKey<Level> world() {
        return world == null ? chapter.world() : world;
    }

    /** Whether this one is there in it for as long as it lasts. */
    boolean needs(StoryFace who) {
        return false;
    }

    /** Whether they fight in it, and Mugi keeps out of the way. */
    boolean fights() {
        return false;
    }

    /** Where it is now, or null where that is nowhere. */
    @Nullable
    abstract BlockPos where(StoryRun run, ServerLevel level);

    /** Where this one of them is led to, in its world. */
    @Nullable
    BlockPos where(StoryRun run, ServerPlayer player) {
        return where(run, player.serverLevel());
    }

    /** Whether little Mugi walks beside them in it. */
    boolean along(StoryRun run) {
        return run.met(StoryFace.MUGI);
    }

    /** Goes on with it, four times a second, with those of the run who are in its world and have their hands free; there is at least one. */
    abstract void tick(StoryRun run, ServerLevel level, List<ServerPlayer> here);

    /** One of them has put a hand on something or somebody of it. */
    void touched(StoryRun run, ServerPlayer by, Entity what) {
    }

    /** One of its foes is beaten. */
    void beaten(StoryRun run, LivingEntity foe) {
    }

    /** What was said in it has been read. */
    void said(StoryRun run, ServerLevel level) {
    }

    /** How much of it is done, and of how many; 0 where nothing is to be counted. */
    public int done(StoryRun run) {
        return 0;
    }

    public int of(StoryRun run) {
        return 0;
    }

    /** Whether those who play it are let be about its place. Not where that place goes along with them: they would be let be everywhere. */
    boolean calm() {
        return true;
    }

    /** Who speaks in it. */
    List<StoryFace> faces() {
        return List.of();
    }

    /** All that may be said in it, for whoever looks whether there are words for it. */
    public List<Component> allWords() {
        return List.of(words(""));
    }

    /** What the arrow points at, or null for where it is ({@link #where}). */
    @Nullable
    Entity aim(StoryRun run, ServerPlayer player) {
        return null;
    }
}
