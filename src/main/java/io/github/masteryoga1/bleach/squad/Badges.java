package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;

/**
 * The badges of its squad that a player wears: on its chest, round its arm, on its back, and the squad's name over its head. Each player chooses for itself; what is on
 * them is always the flag of the squad it goes with now. Every client is told of every player, so that badges are seen wherever a player is drawn.
 */
public final class Badges {
    public static final int CHEST = 1, ARM = 2, BACK = 4, NAME = 8, CAPE = 16;
    private static final int ALL = CHEST | ARM | BACK | NAME | CAPE;
    /** What one wears who has not chosen yet. */
    public static final int FIRST = CHEST | NAME;

    /** What is seen on a player: the badge of this player's squad, and where. */
    public record Worn(Optional<UUID> squad, int where) {
        public static final Worn NONE = new Worn(Optional.empty(), 0);
        public static final StreamCodec<ByteBuf, Worn> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), Worn::squad, ByteBufCodecs.VAR_INT, Worn::where, Worn::new);

        public Worn {
            where &= ALL;
        }

        public boolean on(int place) {
            return squad.isPresent() && (where & place) != 0;
        }
    }

    private Badges() {
    }

    public static Worn of(ServerPlayer player) {
        Squad flies = SquadPage.enabled() ? Squads.flownBy(player) : null;
        int where = player.getData(SoulAttachments.SQUAD_BADGES);
        // A cape is for who goes with a squad that has won it.
        return new Worn(Optional.ofNullable(flies).map(Squad::owner), flies != null && SquadPrize.CAPE.isOpen(flies.stars()) ? where : where & ~CAPE);
    }

    /** Tells everybody what this player wears, if that is not what they were told last. */
    public static void look(ServerPlayer player) {
        Worn now = of(player);
        if (!now.equals(player.getData(SoulAttachments.SQUAD_WORN))) {
            player.setData(SoulAttachments.SQUAD_WORN, now);
            BleachNetwork.sendSquadWorn(player.server, player.getUUID(), now);
        }
    }

    /** The player chose where to wear them. */
    public static void wear(ServerPlayer player, int where) {
        // While the squad it goes with has no capes, the player does not know of one it wears with another, and it is kept.
        boolean capes = Optional.ofNullable(Squads.flownBy(player)).filter(squad -> SquadPrize.CAPE.isOpen(squad.stars())).isPresent();
        player.setData(SoulAttachments.SQUAD_BADGES, (capes ? where : where & ~CAPE | player.getData(SoulAttachments.SQUAD_BADGES) & CAPE) & ALL);
        look(player);
    }

    /** Who comes into the game is told what all the others wear. */
    static void tell(ServerPlayer player) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other != player && !other.getData(SoulAttachments.SQUAD_WORN).equals(Worn.NONE)) {
                BleachNetwork.sendSquadWorn(player, other.getUUID(), other.getData(SoulAttachments.SQUAD_WORN));
            }
        }
        look(player);
    }
}
