package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.BleachMod;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** What the game tells of squads. */
@EventBusSubscriber(modid = BleachMod.MODID)
final class SquadEvents {
    /** In how many ticks the clients are told once of what changed. */
    private static final int NEWS = 10;
    /** And in how many it is looked whose badges each player wears, who may have gone over to another team. */
    private static final int WORN = 20;

    private SquadEvents() {
    }

    /** Every flag that was put up shows at once what was painted. */
    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % WORN == 0) {
            event.getServer().getPlayerList().getPlayers().forEach(Badges::look);
        }
        if (event.getServer().getTickCount() % NEWS == 0) {
            List<UUID> news = List.copyOf(Squads.get(event.getServer()).news());
            if (!news.isEmpty()) {
                event.getServer().getPlayerList().getPlayers().forEach(player -> SquadFlags.tell(player, news));
            }
        }
    }

    @SubscribeEvent
    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Squads.get(player.server).called(player.getUUID(), player.getGameProfile().getName());
            Badges.tell(player);
        }
    }
}
