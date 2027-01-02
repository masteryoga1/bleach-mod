package io.github.masteryoga1.bleach.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A squad: the one player who made it, whose it stays, and what it is known by. Who is in it is nowhere written down: its maker, and whoever is on a team with it
 * ({@link Squads#flownBy}).
 *
 * @param by    the name its maker was last seen by
 * @param style what it has chosen of the things its stars opened
 * @param stars how many it has won ({@link SquadStars})
 */
public record Squad(UUID owner, String by, SquadLook look, FlagStyle style, int stars) {
    private static final int LONGEST_NAME = 64;

    public static final Codec<Squad> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Squad::owner),
            Codec.STRING.lenientOptionalFieldOf("by", "?").forGetter(Squad::by),
            SquadLook.CODEC.fieldOf("look").forGetter(Squad::look), FlagStyle.CODEC.lenientOptionalFieldOf("style", FlagStyle.PLAIN).forGetter(Squad::style),
            Codec.INT.lenientOptionalFieldOf("stars", 0).forGetter(Squad::stars)).apply(instance, Squad::new));
    public static final StreamCodec<ByteBuf, Squad> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Squad::owner, ByteBufCodecs.stringUtf8(LONGEST_NAME), Squad::by,
            SquadLook.STREAM_CODEC, Squad::look, FlagStyle.STREAM_CODEC, Squad::style, ByteBufCodecs.VAR_INT, Squad::stars, Squad::new);

    /** One that is new: with no stars yet, and a plain flag. */
    public Squad(UUID owner, String by, SquadLook look) {
        this(owner, by, look, FlagStyle.PLAIN, 0);
    }

    public Squad {
        stars = Math.max(0, stars);
        by = by.substring(0, Math.min(by.length(), LONGEST_NAME));
    }

    /** The same with this style. */
    public Squad styled(FlagStyle fresh) {
        return new Squad(owner, by, look, fresh, stars);
    }
}
