package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;

/**
 * What little Nel thinks of a soul: whether it has won her Endless Tag, which makes it her friend, whether she is out
 * with it now ({@link io.github.masteryoga1.bleach.world.NelCompany}), and from which game time on she may grow up for it. Kept with the soul through death, and never sent.
 */
public record NelBond(boolean friend, boolean along, long rested) {
    public static final NelBond NONE = new NelBond(false, false);
    public static final Codec<NelBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("friend", false).forGetter(NelBond::friend),
            Codec.BOOL.optionalFieldOf("along", false).forGetter(NelBond::along),
            Codec.LONG.optionalFieldOf("rested", 0L).forGetter(NelBond::rested)).apply(instance, NelBond::new));

    /** One in which she has not grown up of late. */
    public NelBond(boolean friend, boolean along) {
        this(friend, along, 0L);
    }

    /** The same, but for whether she is out with the soul. */
    public NelBond along(boolean out) {
        return new NelBond(friend || out, out, rested);
    }

    /** The same, but that she may grow up again only from this game time on. */
    public NelBond resting(long until) {
        return new NelBond(friend, along, until);
    }

    public static NelBond of(ServerPlayer player) {
        return player.getData(SoulAttachments.NEL);
    }

    public static void set(ServerPlayer player, NelBond bond) {
        player.setData(SoulAttachments.NEL, bond);
    }
}
