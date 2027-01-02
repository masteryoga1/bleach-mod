package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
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
 * @param mastery how far the soul has mastered its Fullbring by using it, never below 0
 * @param shares the shares of others' Fullbrings it has been given
 * @param regained whether its Complete Fullbring was taken by Ginjō and won back
 * @param design what the soul made its Fullbring up as itself, if it did ({@link OwnFullbrings})
 * @param craft how it stands with what that does
 */
public record FullbringProgress(boolean born, Optional<UUID> cherished, int mastery, ShareRecord shares, boolean regained, Optional<FullbringDesign> design,
                                Craft<FullbringDesign.Arts> craft) {
    public static final FullbringProgress NONE = new FullbringProgress(false, Optional.empty(), 0);

    public FullbringProgress {
        mastery = Math.max(0, mastery);
    }

    /** A soul's Fullbring with no share of anyone else's. */
    public FullbringProgress(boolean born, Optional<UUID> cherished, int mastery) {
        this(born, cherished, mastery, ShareRecord.NONE, false, Optional.empty(), Craft.none());
    }

    /** A soul's Fullbring with the birth trait given or not, and no cherished object yet. */
    public FullbringProgress(boolean born) {
        this(born, Optional.empty(), 0);
    }

    /** A soul's Fullbring with this trait and this cherished object, and no mastery yet. */
    public FullbringProgress(boolean born, Optional<UUID> cherished) {
        this(born, cherished, 0);
    }

    // Read leniently, so a bad or missing value falls back to its default on its own.
    public static final Codec<FullbringProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.lenientOptionalFieldOf("born", false).forGetter(FullbringProgress::born),
            UUIDUtil.CODEC.lenientOptionalFieldOf("cherished").forGetter(FullbringProgress::cherished),
            Codec.INT.lenientOptionalFieldOf("mastery", 0).forGetter(FullbringProgress::mastery),
            ShareRecord.CODEC.lenientOptionalFieldOf("shares", ShareRecord.NONE).forGetter(FullbringProgress::shares),
            Codec.BOOL.lenientOptionalFieldOf("regained", false).forGetter(FullbringProgress::regained),
            FullbringDesign.CODEC.lenientOptionalFieldOf("design").forGetter(FullbringProgress::design),
            Craft.codec(FullbringDesign.Arts.CODEC).lenientOptionalFieldOf("design_craft", Craft.none()).forGetter(FullbringProgress::craft)
    ).apply(instance, FullbringProgress::new));

    /** The same progress with the birth trait given or taken. */
    public FullbringProgress withBorn(boolean value) {
        return new FullbringProgress(value, cherished, mastery, shares, regained, design, craft);
    }

    /** The same progress cherishing the object with this id. */
    public FullbringProgress withCherished(UUID id) {
        return new FullbringProgress(born, Optional.of(id), mastery, shares, regained, design, craft);
    }

    /** The same progress with this much mastery. */
    public FullbringProgress withMastery(int value) {
        return new FullbringProgress(born, cherished, value, shares, regained, design, craft);
    }

    /** The same progress with these shares. */
    public FullbringProgress withShares(ShareRecord value) {
        return new FullbringProgress(born, cherished, mastery, value, regained, design, craft);
    }

    /** The same progress, its Complete Fullbring won back from Ginjō or not. */
    public FullbringProgress withRegained(boolean value) {
        return new FullbringProgress(born, cherished, mastery, shares, value, design, craft);
    }

    /** The same progress with this Fullbring of its own making, or none. */
    public FullbringProgress withDesign(Optional<FullbringDesign> value) {
        return new FullbringProgress(born, cherished, mastery, shares, regained, value, craft);
    }

    /** The same progress, and so it stands with what its own Fullbring does. */
    public FullbringProgress withCraft(Craft<FullbringDesign.Arts> value) {
        return new FullbringProgress(born, cherished, mastery, shares, regained, design, value);
    }
}
