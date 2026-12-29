package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;

/**
 * What little Nel thinks of a soul: whether it has won her Endless Tag, which makes it her friend, and whether she is out
 * with it now ({@link io.github.masteryoga1.bleach.world.NelCompany}). Kept with the soul through death, and never sent.
 */
public record NelBond(boolean friend, boolean along) {
    public static final NelBond NONE = new NelBond(false, false);
    public static final Codec<NelBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("friend", false).forGetter(NelBond::friend),
            Codec.BOOL.optionalFieldOf("along", false).forGetter(NelBond::along)).apply(instance, NelBond::new));

    public static NelBond of(ServerPlayer player) {
        return player.getData(SoulAttachments.NEL);
    }

    public static void set(ServerPlayer player, NelBond bond) {
        player.setData(SoulAttachments.NEL, bond);
    }
}
