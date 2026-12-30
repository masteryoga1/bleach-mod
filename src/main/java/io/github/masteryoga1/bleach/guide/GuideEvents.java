package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The guide speaking up in chat: once, how to open it, and once for each step that becomes the next one, its title. All else
 * it knows waits on its page.
 */
public final class GuideEvents {
    /** How often a player's goals are looked at, and how long it has been in the game before the first look, in ticks. */
    private static final int LOOK_TICKS = 100, SETTLE_TICKS = 200;

    private GuideEvents() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(GuideEvents::onPlayerTick);
    }

    /** Remembers that this player did this ({@link GuideRecord}'s marks). */
    public static void mark(Player player, String mark) {
        if (player instanceof ServerPlayer) {
            GuideRecord record = player.getData(SoulAttachments.GUIDE);
            if (!record.has(mark)) {
                player.setData(SoulAttachments.GUIDE, record.with(mark));
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && player.tickCount >= SETTLE_TICKS && player.tickCount % LOOK_TICKS == 0) {
            look(player);
        }
    }

    /**
     * Tells this player what it has not been told yet: nothing while it is dead, watching, or still to say what blood it was
     * born with, nor where the server keeps the guide quiet. Each step is told once ever, so going back and forth between
     * two paths repeats nothing. Public for the tests, as is what it answers: the lines it said.
     */
    public static List<Component> look(ServerPlayer player) {
        if (!BleachConfig.get(BleachConfig.GUIDE_CHAT) || !player.isAlive() || player.isSpectator()
                || !SoulLogic.hasSoul(player) || QuincyLogic.needsBloodlineChoice(SoulLogic.get(player))) {
            return List.of();
        }
        List<Component> said = new ArrayList<>();
        GuideView view = GuideView.of(player);
        if (!view.record().has(GuideRecord.WELCOMED)) {
            mark(player, GuideRecord.WELCOMED);
            said.add(Component.translatable("guide.bleach.welcome", GuideBook.key("soul_screen"),
                    Component.translatable("screen.bleach.guide").withStyle(ChatFormatting.YELLOW))
                    .withStyle(ChatFormatting.AQUA));
        }
        for (GuideBook.Goal goal : GuideBook.goals(view)) {
            if (!view.record().has(goal.key())) {
                mark(player, goal.key());
                said.add(Component.translatable("guide.bleach.next",
                        goal.title().copy().withStyle(ChatFormatting.WHITE), GuideBook.key("soul_screen"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        said.forEach(player::sendSystemMessage);
        return said;
    }
}
