package io.github.masteryoga1.bleach.story;

import static io.github.masteryoga1.bleach.story.StoryFace.ASAHI;
import static io.github.masteryoga1.bleach.story.StoryFace.BOY;
import static io.github.masteryoga1.bleach.story.StoryFace.ITO;
import static io.github.masteryoga1.bleach.story.StoryFace.MUGI;
import static io.github.masteryoga1.bleach.story.StoryFace.NAO;
import static io.github.masteryoga1.bleach.story.StoryFace.NEMURAZU;
import static io.github.masteryoga1.bleach.story.StoryFace.TOMA;

import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.world.BleachWorlds;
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
            new TalkScene("back", NAO, Spot.of(HuntPlace.SWINGS), NAO, MUGI, NAO, MUGI)),
    /** Granny Ito, who lives before the walls of Seireitei, knows the grey thread: she made it for her lost grandson. */
    THREAD(BleachWorlds.SOUL_SOCIETY,
            new TalkScene("ito", ITO, Places.ITO, ITO, MUGI, ITO, ITO, ITO).with(StoryThing.Kind.WHEEL),
            new FindScene("yarn", StoryThing.Kind.YARN, Spot.on(-566, -12), Spot.on(-584, 14), Spot.on(-570, 44)),
            new FightScene("fight", Places.ITO, 5),
            new TalkScene("spin", ITO, Places.ITO, ITO, ITO, MUGI, ITO).with(StoryThing.Kind.WHEEL)),
    /** In the streets behind the West Gate, a guard who can't sleep any more, and the grey boy himself. */
    WATCH(BleachWorlds.SOUL_SOCIETY,
            new TalkScene("toma", TOMA, Spot.of(HuntPlace.WEST_GATE), TOMA, MUGI, TOMA, TOMA, TOMA).greets(4),
            new FindScene("lamps", StoryThing.Kind.LAMP, Spot.street(-472, 12), Spot.street(-449, -16), Spot.street(-449, 16)),
            new ChaseScene("chase", BOY, Spot.street(-436, 0), Spot.street(-422, -26), Places.CAUGHT),
            new TalkScene("boy", BOY, Places.CAUGHT, BOY, MUGI, BOY, BOY),
            new FightScene("fight", Places.CAUGHT, 6),
            new TalkScene("gone", MUGI, null, MUGI, MUGI, MUGI).leaves(BOY)),
    /** Out on the sand of Hueco Mundo, along the dreams that fell out of his sack, to a boy who has forgotten his name. */
    SAND(BleachWorlds.HUECO_MUNDO,
            new TalkScene("land", MUGI, Spot.sand(0, 0), MUGI, MUGI, MUGI),
            new FindScene("trail", StoryThing.Kind.DREAM, Spot.sand(26, 0), Spot.sand(52, 10), Spot.sand(78, -4), Spot.sand(102, 8)).trail(),
            new TalkScene("boy", BOY, Places.DUNE, BOY, MUGI, BOY, MUGI, BOY),
            new FightScene("fight", Places.DUNE, 8),
            new TalkScene("name", ASAHI, Places.DUNE, ASAHI, MUGI, ASAHI, ASAHI)),
    /** The owl who can't sleep; and then home, to a soup that is still warm and a town that dreams again. */
    OWL(BleachWorlds.HUECO_MUNDO,
            new TalkScene("plan", MUGI, Spot.sand(0, 0), MUGI, ASAHI, ASAHI, ASAHI, MUGI).and(ASAHI).nest(Places.NEST),
            new OwlScene("owl", Places.NEST),
            new TalkScene("asleep", ASAHI, Spot.sand(20, 3), NEMURAZU, ASAHI, MUGI, ASAHI).nest(Places.NEST),
            new TalkScene("soup", ITO, Places.ITO, ASAHI, ITO, ASAHI, ITO, MUGI).and(ASAHI).in(BleachWorlds.SOUL_SOCIETY),
            new TalkScene("party", NAO, Spot.of(HuntPlace.SWINGS), NAO, ASAHI, NAO, MUGI, NAO, MUGI).and(ASAHI, ITO).in(Level.OVERWORLD));

    /** Places more than one scene is played at. */
    private static final class Places {
        private static final Spot ITO = Spot.on(-552, 20), CAUGHT = Spot.street(-422, 28), DUNE = Spot.sand(114, 6), NEST = Spot.sand(30, 0);
    }

    /** About how far off a scene in the town nothing comes at those who play, and how far in the other worlds, where more lives that would. */
    private static final double CALM = 56.0, FAR_CALM = 130.0;

    private final ResourceKey<Level> world;
    private final List<Scene> scenes;

    Chapter(ResourceKey<Level> world, Scene... scenes) {
        this.world = world;
        this.scenes = List.of(scenes);
        this.scenes.forEach(scene -> scene.chapter = this);
    }

    /** About how far off its scenes nothing comes at those who play it. */
    double calm() {
        return this == TOWN ? CALM : FAR_CALM;
    }

    /** The world it is played in. */
    public ResourceKey<Level> world() {
        return world;
    }

    public List<Scene> scenes() {
        return scenes;
    }

    /** Who speaks in it, in the order they come. Who gets his name back in it is there but once. */
    public List<StoryFace> faces() {
        List<StoryFace> all = scenes.stream().flatMap(scene -> scene.faces().stream()).distinct().toList();
        return all.contains(ASAHI) ? all.stream().filter(who -> who != BOY).toList() : all;
    }

    /** Which one it is, from 1. */
    public int number() {
        return ordinal() + 1;
    }

    /** What Mugi gives to whoever has been through it. */
    public DreamJar jar() {
        return DreamJar.values()[ordinal()];
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("story.bleach." + key());
    }

    /** Where it is played, in words. */
    public Component place() {
        return Component.translatable("story.bleach.place." + world.location().getPath());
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
