package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.SquadFlagBlockEntity;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What becomes of squads' flags that are put up: whose they are, and what a click on one says. */
public final class SquadFlags {
    private SquadFlags() {
    }

    /**
     * A player put this flag up. One with no mark yet, or with that of a squad there is none of, gets that of the squad the player goes with. Who has none is shown how
     * to make one, and the flag is its own then.
     */
    public static void putUp(ServerPlayer player, SquadFlagBlockEntity flag) {
        Squads squads = Squads.get(player.server);
        Squad flies = Squads.flownBy(player);
        if (flag.mark() == null || flies != null && squads.of(flag.mark().owner()) == null) {
            flag.mark(flies != null ? new SquadMark(flies.owner(), flies.by()) : new SquadMark(player.getUUID(), player.getGameProfile().getName()));
        }
        if (squads.of(flag.mark().owner()) != null) {
            Milestones.grant(player, Milestones.SQUAD_FLAG);
        } else if (flag.mark().owner().equals(player.getUUID())) {
            SquadPage.open(player);
        }
    }

    /** A click: the page of a squad for who is in it, and for all others whose flag it is. */
    public static void used(ServerPlayer player, SquadFlagBlockEntity flag) {
        SquadMark mark = flag.mark();
        Squad squad = mark == null ? null : Squads.get(player.server).of(mark.owner()), flies = Squads.flownBy(player);
        if (mark == null || mark.owner().equals(player.getUUID()) || flies != null && flies.owner().equals(mark.owner())) {
            SquadPage.open(player);
        } else {
            player.displayClientMessage(squad == null ? SquadPage.words("flag.none", mark.by())
                    : SquadPage.words("flag.whose", Component.literal(squad.look().name()).withStyle(ChatFormatting.GOLD), squad.by()), true);
        }
    }

    /** Tells a client how the squads look whose flags it sees. */
    public static void tell(ServerPlayer player, List<UUID> owners) {
        Squads squads = Squads.get(player.server);
        owners.forEach(owner -> BleachNetwork.sendSquadLook(player, owner, SquadPage.enabled() ? Optional.ofNullable(squads.of(owner)) : Optional.empty()));
    }
}
