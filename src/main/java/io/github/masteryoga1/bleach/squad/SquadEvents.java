package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** What the game tells of squads. */
@EventBusSubscriber(modid = BleachMod.MODID)
final class SquadEvents {
    private SquadEvents() {
    }

    @SubscribeEvent
    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Squads.get(player.server).called(player.getUUID(), player.getGameProfile().getName());
        }
    }
}
