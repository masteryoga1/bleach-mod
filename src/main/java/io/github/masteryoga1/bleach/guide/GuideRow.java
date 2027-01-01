package io.github.masteryoga1.bleach.guide;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One row of the guide's page as the server sends it, its words worked out: a chapter's heading, or a step.
 *
 * @param how   how to do the step; empty for a heading
 * @param notes where to go for it, and whether the soul is strong enough
 * @param have  how far the step is of {@code need}, or 0 of 0 for a step done all at once
 */
public record GuideRow(Mark mark, Component title, Component how, List<Component> notes, int have, int need) {
    /** The most notes a step may have. */
    public static final int MAX_NOTES = 4;
    /** The note of a step that needs more strength than the soul has. */
    static final String WEAK = "guide.bleach.strength.weak";
    public static final StreamCodec<RegistryFriendlyByteBuf, GuideRow> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(index -> Mark.values()[Math.floorMod(index, Mark.values().length)], Mark::ordinal),
            GuideRow::mark,
            ComponentSerialization.STREAM_CODEC, GuideRow::title,
            ComponentSerialization.STREAM_CODEC, GuideRow::how,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_NOTES)), GuideRow::notes,
            ByteBufCodecs.VAR_INT, GuideRow::have,
            ByteBufCodecs.VAR_INT, GuideRow::need,
            GuideRow::new);

    /** What a row is; a step is done, the next to do in its chapter, for later, or one that may be left out. */
    public enum Mark { HEADING, DONE, NOW, LATER, EXTRA }

    public GuideRow {
        notes = List.copyOf(notes);
    }

    /** Whether the step is one this soul is still too weak for. */
    public boolean tooHard() {
        return notes.stream().anyMatch(note -> note.getContents() instanceof TranslatableContents words && words.getKey().equals(WEAK));
    }
}
