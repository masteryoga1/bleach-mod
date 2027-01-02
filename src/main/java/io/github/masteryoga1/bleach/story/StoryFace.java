package io.github.masteryoga1.bleach.story;

import io.github.masteryoga1.bleach.entity.TownLook;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Who speaks in the story adventure ({@link Chapter}). All of them are our own. A name is {@code story.bleach.face.<name>}. Sent by its
 * place, so append only.
 */
public enum StoryFace {
    /** A little girl of the town, who can't dream any more. */
    NAO(TownLook.NAO, 1.7F),
    /** The baku: a little beast of old tales that eats bad dreams. It has a model of its own. */
    MUGI(null, 1.95F),
    /** An old soul of the Rukongai, who spins thread out of spirits. */
    ITO(TownLook.ITO, 0.95F),
    /** A Shinigami of the night watch, who is very tired. */
    TOMA(TownLook.TOMA, 0.7F),
    /** Somebody small in a grey scarf, half his face behind a mask. */
    BOY(TownLook.GREY_BOY, 1.45F),
    /** The same, once he knows his name again. */
    ASAHI(TownLook.GREY_BOY, 1.5F),
    /** Nemurazu, who has not slept for a hundred years. He has a model of his own. */
    NEMURAZU(null, 0.45F);

    public static final StreamCodec<ByteBuf, StoryFace> STREAM_CODEC = ByteBufCodecs.idMapper(StoryFace::of, StoryFace::ordinal);

    @Nullable
    private final TownLook look;
    private final float voice;

    StoryFace(@Nullable TownLook look, float voice) {
        this.look = look;
        this.voice = voice;
    }

    public static StoryFace of(int index) {
        return values()[Mth.clamp(index, 0, values().length - 1)];
    }

    /** How it looks as one of the town's people, or null for what is none. */
    @Nullable
    public TownLook look() {
        return look;
    }

    /** How high it speaks. */
    public float voice() {
        return voice;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("story.bleach.face." + key());
    }
}
