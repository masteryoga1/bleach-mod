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
 * @param by the name its maker was last seen by
 */
public record Squad(UUID owner, String by, SquadLook look) {
    private static final int LONGEST_NAME = 64;

    public static final Codec<Squad> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Squad::owner),
            Codec.STRING.lenientOptionalFieldOf("by", "?").forGetter(Squad::by),
            SquadLook.CODEC.fieldOf("look").forGetter(Squad::look)).apply(instance, Squad::new));
    public static final StreamCodec<ByteBuf, Squad> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Squad::owner, ByteBufCodecs.stringUtf8(LONGEST_NAME), Squad::by,
            SquadLook.STREAM_CODEC, Squad::look, Squad::new);

    public Squad {
        by = by.substring(0, Math.min(by.length(), LONGEST_NAME));
    }
}
