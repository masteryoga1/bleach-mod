package io.github.masteryoga1.bleach.emote;

import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;

/** What is played to a dance: a tune of four bars that goes round, each bar a sound of its own ({@code dance.<name><bar>}), made by {@code tools/sound/make_sounds.py}. */
public enum Tune {
    DISCO, BOUNCE, LANTERN, ROCK;

    public static final int BARS = 4;
    /** How long a bar is, in ticks. */
    public static final int BAR = 4 * Emote.BEAT;

    /** The name of a bar's sound, the first being 0. */
    public String key(int bar) {
        return "dance." + name().toLowerCase(Locale.ROOT) + (bar + 1);
    }

    public SoundEvent sound(int bar) {
        return ModSounds.DANCE_MUSIC.get(this).get(bar).get();
    }
}
