package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the Soul King Palace does to those in it. */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class ReiokyuEvents {
    private ReiokyuEvents() {
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer soul && soul.level().dimension() == BleachWorlds.REIOKYU) {
            ReiokyuTravel.tick(soul);
            if (soul.isAlive()) {
                RoyalGifts.tick(soul);
            }
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer soul) {
            Tenchuren.onLeave(soul);
        }
    }
}
