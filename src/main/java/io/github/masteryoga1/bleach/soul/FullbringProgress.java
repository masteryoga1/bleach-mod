package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The Fullbring's progress. A Fullbringer is a Human whose mother survived a Hollow's attack before
 * they were born, so they carry traces of Hollow power and can draw out the soul of an object they
 * cherish. Part of {@link SoulData}, saved with it and sent to the owner's client; the rules are in
 * {@code FullbringLogic}.
 *
 * @param born whether the soul was born with the Fullbring trait, settled once by the same question
 *             that settles Quincy blood
 */
public record FullbringProgress(boolean born) {
    public static final FullbringProgress NONE = new FullbringProgress(false);

    // Read leniently, so a bad or missing value falls back to its default on its own.
    public static final Codec<FullbringProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.lenientOptionalFieldOf("born", false).forGetter(FullbringProgress::born)
    ).apply(instance, FullbringProgress::new));

    /** The same progress with the birth trait given or taken. */
    public FullbringProgress withBorn(boolean value) {
        return new FullbringProgress(value);
    }
}
