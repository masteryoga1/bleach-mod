package io.github.masteryoga1.bleach.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringUtil;

/**
 * On a flag that was put up once: whose squad's it is, by who made the squad, and by what name that player was last known. How it looks is asked of the squad each
 * time, so a flag put up long ago shows what was painted today.
 */
public record SquadMark(UUID owner, String by) {
    private static final int LONGEST = 32;
    public static final Codec<SquadMark> CODEC = RecordCodecBuilder.create(instance -> instance.group(UUIDUtil.CODEC.fieldOf("owner").forGetter(SquadMark::owner),
            Codec.STRING.optionalFieldOf("by", "").forGetter(SquadMark::by)).apply(instance, SquadMark::new));
    public static final StreamCodec<ByteBuf, SquadMark> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, SquadMark::owner, ByteBufCodecs.STRING_UTF8, SquadMark::by, SquadMark::new);

    public SquadMark {
        by = StringUtil.truncateStringIfNecessary(by, LONGEST, false);
    }
}
