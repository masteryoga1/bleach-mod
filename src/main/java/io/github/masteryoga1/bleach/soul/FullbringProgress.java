package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/**
 * The Fullbring's progress. A Fullbringer is a Human whose mother survived a Hollow's attack before
 * they were born, so they carry traces of Hollow power and can draw out the soul of an object they
 * cherish. Part of {@link SoulData}, saved with it and sent to the owner's client; the rules are in
 * {@code FullbringLogic}.
 *
 * @param born whether the soul was born with the Fullbring trait, settled once by the same question
 *             that settles Quincy blood
 * @param cherished the id of the object whose bond is whole, the one the soul cherishes now; empty
 *             before any
 */
public record FullbringProgress(boolean born, Optional<UUID> cherished) {
    public static final FullbringProgress NONE = new FullbringProgress(false, Optional.empty());

    /** A soul's Fullbring with the birth trait given or not, and no cherished object yet. */
    public FullbringProgress(boolean born) {
        this(born, Optional.empty());
    }

    // Read leniently, so a bad or missing value falls back to its default on its own.
    public static final Codec<FullbringProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.lenientOptionalFieldOf("born", false).forGetter(FullbringProgress::born),
            UUIDUtil.CODEC.lenientOptionalFieldOf("cherished").forGetter(FullbringProgress::cherished)
    ).apply(instance, FullbringProgress::new));

    /** The same progress with the birth trait given or taken. */
    public FullbringProgress withBorn(boolean value) {
        return new FullbringProgress(value, cherished);
    }

    /** The same progress cherishing the object with this id. */
    public FullbringProgress withCherished(UUID id) {
        return new FullbringProgress(born, Optional.of(id));
    }
}
