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
 * @param owner    the Fullbringer whose bond it is
 * @param id       names this one object, so the soul can tell it from a copy of another
 * @param minutes  how many minutes it has been held or worn so far
 * @param released whether its soul is drawn out now, the Fullbring released
 * @param complete whether it is drawn out in Complete Fullbring, so every client that is sent the stack can draw its
 *                 Fullbringer's look (see {@code FullbringLogic.completeLook}); never while sealed
 */
public record FullbringBond(UUID owner, UUID id, int minutes, boolean released, boolean complete) {
    // The minutes are read leniently, so a stack saved without them starts the bond again at no minutes.
    public static final Codec<FullbringBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(FullbringBond::owner),
            UUIDUtil.CODEC.fieldOf("id").forGetter(FullbringBond::id),
            Codec.INT.lenientOptionalFieldOf("minutes", 0).forGetter(FullbringBond::minutes),
            Codec.BOOL.lenientOptionalFieldOf("released", false).forGetter(FullbringBond::released),
            Codec.BOOL.lenientOptionalFieldOf("complete", false).forGetter(FullbringBond::complete)
    ).apply(instance, FullbringBond::new));

    public static final StreamCodec<ByteBuf, FullbringBond> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, FullbringBond::owner,
            UUIDUtil.STREAM_CODEC, FullbringBond::id,
            ByteBufCodecs.VAR_INT, FullbringBond::minutes,
            ByteBufCodecs.BOOL, FullbringBond::released,
            ByteBufCodecs.BOOL, FullbringBond::complete,
            FullbringBond::new);

    /** Never a bond of fewer than no minutes, nor a sealed one in Complete Fullbring. */
    public FullbringBond {
        minutes = Math.max(0, minutes);
        complete = complete && released;
    }

    /** A bond of so many minutes, released or not, and not in Complete Fullbring. */
    public FullbringBond(UUID owner, UUID id, int minutes, boolean released) {
        this(owner, id, minutes, released, false);
    }

    /** A bond of so many minutes, not released. */
    public FullbringBond(UUID owner, UUID id, int minutes) {
        this(owner, id, minutes, false);
    }

    /** A new bond between this Fullbringer and this object, held for no minutes yet. */
    public static FullbringBond start(UUID owner, UUID id) {
        return new FullbringBond(owner, id, 0, false);
    }

    /** The same bond with this many minutes held or worn. */
    public FullbringBond withMinutes(int value) {
        return new FullbringBond(owner, id, value, released, complete);
    }

    /** The same bond with its soul drawn out or sealed. */
    public FullbringBond withReleased(boolean value) {
        return new FullbringBond(owner, id, minutes, value, complete);
    }

    /** The same bond drawn out in Complete Fullbring or not; a sealed one never is. */
    public FullbringBond withComplete(boolean value) {
        return new FullbringBond(owner, id, minutes, released, value);
    }

    /** Whether this bond is the one of this Fullbringer. */
    public boolean ownedBy(UUID player) {
        return owner.equals(player);
    }
}
