package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What Wahrwelt, and the throne that leads to it, do to those there. */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class WahrweltEvents {
    private WahrweltEvents() {
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer soul) {
            if (soul.level().dimension() == BleachWorlds.WAHRWELT) {
                WahrweltTravel.tick(soul);
            } else if (soul.level().dimension() == BleachWorlds.SCHATTEN_BEREICH) {
                WahrweltTravel.atThrone(soul);
            }
        }
    }
}
