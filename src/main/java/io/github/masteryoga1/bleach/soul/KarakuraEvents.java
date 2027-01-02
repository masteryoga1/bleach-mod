package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What a player who walks into Karakura Town is told. */
public final class KarakuraEvents {
    /** How long one has to have been away to read the town's name again, in ticks. */
    private static final int AWAY = 6000;
    /** When each player was last seen in the town, by the game's time. */
    private static final Map<UUID, Long> SEEN = new HashMap<>();

    private KarakuraEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(KarakuraEvents::onPlayerTick);
        bus.addListener(KarakuraEvents::onServerStopped);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && !player.isSpectator()
                && KarakuraTown.contains(player.level(), player.blockPosition())) {
            visit(player);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SEEN.clear();
    }

    /** One look at a player who is in the town: whoever comes reads its name, and the first time a word more. Public for tests. */
    public static void visit(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = SEEN.put(player.getUUID(), now);
        if (last != null && now - last < AWAY) {
            return;
        }
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.bleach.karakura")));
        if (!Milestones.has(player, Milestones.KARAKURA)) {
            player.sendSystemMessage(Component.translatable("message.bleach.karakura.welcome").withStyle(ChatFormatting.AQUA));
            if (!SoulLogic.isSpirit(player)) {
                // Most of the people look right through a spirit.
                player.sendSystemMessage(Component.translatable("message.bleach.karakura.welcome.people").withStyle(ChatFormatting.AQUA));
            }
            Milestones.grant(player, Milestones.KARAKURA);
        }
    }
}
