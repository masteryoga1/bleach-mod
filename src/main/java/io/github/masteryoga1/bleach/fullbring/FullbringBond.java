package io.github.masteryoga1.bleach.fullbring;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A Fullbringer's bond with one object it cherishes, kept on the item stack. It grows a minute at a
 * time while the object is held or worn, and is whole after the configured minutes.
 *
 * @param owner   the Fullbringer whose bond it is
 * @param id      names this one object, so the soul can tell it from a copy of another
 * @param minutes how many minutes it has been held or worn so far
 */
public record FullbringBond(UUID owner, UUID id, int minutes) {
    // The minutes are read leniently, so a stack saved without them starts the bond again at no minutes.
    public static final Codec<FullbringBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(FullbringBond::owner),
            UUIDUtil.CODEC.fieldOf("id").forGetter(FullbringBond::id),
            Codec.INT.lenientOptionalFieldOf("minutes", 0).forGetter(FullbringBond::minutes)
    ).apply(instance, FullbringBond::new));

    public static final StreamCodec<ByteBuf, FullbringBond> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, FullbringBond::owner,
            UUIDUtil.STREAM_CODEC, FullbringBond::id,
            ByteBufCodecs.VAR_INT, FullbringBond::minutes,
            FullbringBond::new);

    /** Never a bond of fewer than no minutes. */
    public FullbringBond {
        minutes = Math.max(0, minutes);
    }

    /** A new bond between this Fullbringer and this object, held for no minutes yet. */
    public static FullbringBond start(UUID owner, UUID id) {
        return new FullbringBond(owner, id, 0);
    }

    /** The same bond with this many minutes held or worn. */
    public FullbringBond withMinutes(int value) {
        return new FullbringBond(owner, id, value);
    }

    /** Whether this bond is the one of this Fullbringer. */
    public boolean ownedBy(UUID player) {
        return owner.equals(player);
    }
}
