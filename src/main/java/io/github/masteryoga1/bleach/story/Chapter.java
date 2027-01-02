package io.github.masteryoga1.bleach.story;

import static io.github.masteryoga1.bleach.story.StoryFace.MUGI;
import static io.github.masteryoga1.bleach.story.StoryFace.NAO;

import io.github.masteryoga1.bleach.hunt.HuntPlace;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The chapters of the story adventure "Who Stole the Dreams?", in their order. It is a tale of our own with people of our own, told in
 * the places the mod already has: nothing is built for it. Each chapter is a row of {@link Scene}s, and each scene is one thing to do.
 *
 * <p>Its name is {@code story.bleach.<chapter>}, what is to be done in a scene {@code story.bleach.<chapter>.<scene>}, and what is said
 * there the same with a number behind it. Kept by its name.
 */
public enum Chapter {
    /** The children of Karakura Town can't dream any more, and somebody small and grey was at the window. */
    TOWN(Level.OVERWORLD,
            new TalkScene("nao", NAO, Spot.of(HuntPlace.SWINGS), NAO, NAO, NAO, NAO, NAO).greets(2),
            new FindScene("dreams", StoryThing.Kind.DREAM, Spot.of(HuntPlace.SLIDE), Spot.of(HuntPlace.SCHOOL), Spot.of(HuntPlace.BAKERY)),
            new TalkScene("mugi", MUGI, Spot.of(HuntPlace.SHRINE), MUGI, MUGI, MUGI),
            new FightScene("fight", Spot.of(HuntPlace.SHRINE), 5),
            new TalkScene("thread", MUGI, null, MUGI, MUGI, MUGI),
            new TalkScene("back", NAO, Spot.of(HuntPlace.SWINGS), NAO, MUGI, NAO, MUGI));

    private final ResourceKey<Level> world;
    private final List<Scene> scenes;

    Chapter(ResourceKey<Level> world, Scene... scenes) {
        this.world = world;
        this.scenes = List.of(scenes);
        this.scenes.forEach(scene -> scene.chapter = this);
    }

    /** The world it is played in. */
    public ResourceKey<Level> world() {
        return world;
    }

    public List<Scene> scenes() {
        return scenes;
    }

    /** Which one it is, from 1. */
    public int number() {
        return ordinal() + 1;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("story.bleach." + key());
    }

    /** The one after it, or null. */
    @Nullable
    public Chapter after() {
        return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
    }

    /** The one of this name, or null. */
    @Nullable
    public static Chapter of(String key) {
        return Arrays.stream(values()).filter(chapter -> chapter.key().equals(key)).findFirst().orElse(null);
    }
}
