package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;

/**
 * What little Nel thinks of a soul: whether it has won her Endless Tag, which makes it her friend. Kept with the soul
 * through death, and never sent.
 */
public record NelBond(boolean friend) {
    public static final NelBond NONE = new NelBond(false);
    public static final Codec<NelBond> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("friend", false).forGetter(NelBond::friend)).apply(instance, NelBond::new));

    public static NelBond of(ServerPlayer player) {
        return player.getData(SoulAttachments.NEL);
    }

    public static void set(ServerPlayer player, NelBond bond) {
        player.setData(SoulAttachments.NEL, bond);
    }
}
