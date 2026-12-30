package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.entity.XcutionMember.Person;
import java.util.Arrays;

/**
 * What this soul has done with Xcution: whom of the seven it has beaten in Yukio's game, a bit for each by its place. Saved
 * and kept through death but never sent, every field lenient, so a save from before reads as {@link #NONE}.
 */
public record XcutionRecord(int beaten) {
    public static final XcutionRecord NONE = new XcutionRecord(0);
    public static final Codec<XcutionRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.lenientOptionalFieldOf("beaten", 0).forGetter(XcutionRecord::beaten)).apply(instance, XcutionRecord::new));

    public boolean hasBeaten(Person person) {
        return (beaten & 1 << person.ordinal()) != 0;
    }

    public XcutionRecord withBeaten(Person person, boolean now) {
        return new XcutionRecord(now ? beaten | 1 << person.ordinal() : beaten & ~(1 << person.ordinal()));
    }

    /** Whether it has beaten all but the two who lead them. */
    public boolean hasBeatenTheFive() {
        return ofTheFive() == Person.values().length - 2;
    }

    /** How many of those five it has beaten. */
    public int ofTheFive() {
        return (int) Arrays.stream(Person.values()).filter(person -> !person.leads() && hasBeaten(person)).count();
    }

    /** How many of the seven it has beaten. */
    public int victories() {
        return (int) Arrays.stream(Person.values()).filter(this::hasBeaten).count();
    }
}
