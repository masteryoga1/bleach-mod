package io.github.masteryoga1.bleach.zanpakuto;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What a soul's way of fighting stirs in its nameless Asauchi. The leaning ({@link ZanpakutoType}) says what kind of
 * spirit it meets; these say which one of that kind, by the natures the spirit's file names. Never shown but as a feeling
 * in Jinzen. Saved by name beside the leaning, so none may take the name of a kind.
 */
public enum Nature implements StringRepresentable {
    /** It goes in with its teeth: for the mask, and with its bare fists. */
    FANG("fang", ZanpakutoType.POWER),
    /** It comes away untouched. */
    POISE("poise", ZanpakutoType.POWER),
    /** It gets round its foe, and strikes from behind. */
    HORNET("hornet", ZanpakutoType.POWER),
    /** It takes the blows and stands: with half its health gone, or more, it purifies. */
    BURDEN("burden", ZanpakutoType.POWER),
    /** It keeps its foe at the very end of its reach. */
    SPEAR("spear", ZanpakutoType.POWER),
    /** It does not stop at one: it purifies a second foe within ten seconds of the first. */
    REAP("reap", ZanpakutoType.POWER),
    /** It strikes down at its foe, from where it stands higher. */
    HEIGHT("height", ZanpakutoType.POWER),
    /** It gives blow for blow: struck, it strikes back at once. */
    BRAWL("brawl", ZanpakutoType.POWER),
    /** It strikes a Hollow that is after somebody else. */
    GUARD("guard", ZanpakutoType.POWER),
    /** It hunts, and sits in Jinzen, in the cold. */
    FROST("frost", ZanpakutoType.KIDO),
    /** It sits in Jinzen by night, where the sky's light falls unbroken. */
    STILL("still", ZanpakutoType.KIDO),
    /** It hunts, and sits in Jinzen, in rain or water. */
    TIDE("tide", ZanpakutoType.KIDO),
    /** It hunts, and sits in Jinzen, in dry heat. */
    ASH("ash", ZanpakutoType.KIDO),
    /** It burns its foe with Kidō. */
    SPARK("spark", ZanpakutoType.KIDO),
    /** It purifies a foe that something ails already: a potion, an arrow's tip, or a bind. */
    VENOM("venom", ZanpakutoType.KIDO),
    /** It purifies while it is itself on fire. */
    PYRE("pyre", ZanpakutoType.KIDO),
    /** It takes its foe's blow on a shield, and stands. */
    MIRROR("mirror", ZanpakutoType.KIDO),
    /** It purifies where it can hardly see its foe. */
    GLOOM("gloom", ZanpakutoType.KIDO),
    /** It goes back from its foe, and purifies it all the same. */
    RETREAT("retreat", ZanpakutoType.KIDO),
    /** It purifies while there is music in the air. */
    MELODY("melody", ZanpakutoType.KIDO),
    /** It purifies its foe so near that they touch. */
    CLINCH("clinch", ZanpakutoType.POWER);

    public static final Codec<Nature> CODEC = StringRepresentable.fromEnum(Nature::values);

    private final String name;
    private final ZanpakutoType kind;

    Nature(String name, ZanpakutoType kind) {
        this.name = name;
        this.kind = kind;
    }

    /** The kind whose spirits answer to it when their file names no nature of its own. */
    public ZanpakutoType kind() {
        return kind;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
