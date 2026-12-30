package io.github.masteryoga1.bleach.world;

import io.github.masteryoga1.bleach.entity.Wonderweiss;
import io.github.masteryoga1.bleach.soul.BossLedger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * What Tōsen's screens show whoever lays a hand on one: who of those kept at a post in Las Noches stands there, whose post is
 * empty and for how long yet, and which souls are about. Wonderweiss, while he stands in the room, turns on who does. Gin's
 * set where the hallway in his own room leads ({@link GinHallway}).
 */
public final class Screens {
    private Screens() {
    }

    /** This player lays a hand on the screen there. */
    public static void touched(ServerLevel level, Player soul, BlockPos at) {
        if (GinHallway.inRoom(level, at)) {
            GinHallway.turns(level, soul, at);
            return;
        }
        if (!EspadaGround.WONDERWEISS.holds(level, at)) {
            soul.displayClientMessage(Component.translatable("message.bleach.screen.nothing").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        UUID kept = BossLedger.get(level.getServer()).kept(EspadaKeeper.WONDERWEISS.id());
        if (kept != null && level.getEntity(kept) instanceof Wonderweiss boy && boy.guards(soul)) {
            return;
        }
        level.playSound(null, at, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4F, 1.4F);
        shown(level).forEach(line -> soul.sendSystemMessage(line.copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    /** What they show now, a line for each of the three there is anything of. */
    public static List<Component> shown(ServerLevel hueco) {
        MinecraftServer server = hueco.getServer();
        BossLedger ledger = BossLedger.get(server);
        long now = BossLedger.now(server);
        List<Component> here = new ArrayList<>(), away = new ArrayList<>(), souls = new ArrayList<>();
        for (EspadaKeeper keeper : EspadaKeeper.kept()) {
            long left = ledger.waitLeft(keeper.id(), now);
            if (left > 0L) {
                away.add(Component.translatable("message.bleach.screen.away.one", keeper.name(),
                        String.format(Locale.ROOT, "%.1f", left / (double) BossLedger.TICKS_PER_DAY)));
            } else if (keeper.present(server) > 0 || keeper.mayCome(server, now)) {
                here.add(keeper.name());
            }
        }
        for (ServerPlayer player : hueco.players()) {
            BlockPos at = player.blockPosition();
            if (player.isAlive() && !player.isSpectator() && within(at)) {
                souls.add(EspadaKeeper.kept().stream().filter(keeper -> keeper.standsFor() == null && keeper.ground().holds(hueco, at))
                        .findFirst().<Component>map(keeper -> Component.translatable("message.bleach.screen.souls.one",
                                player.getDisplayName(), keeper.name())).orElse(player.getDisplayName()));
            }
        }
        List<Component> lines = new ArrayList<>();
        line(lines, "here", here);
        line(lines, "away", away);
        line(lines, "souls", souls);
        return lines;
    }

    private static void line(List<Component> lines, String which, List<Component> of) {
        if (!of.isEmpty()) {
            lines.add(Component.translatable("message.bleach.screen." + which, ComponentUtils.formatList(of, Component.literal(", "))));
        }
    }

    /** Whether this cell of Hueco Mundo is inside Las Noches' outer wall. */
    private static boolean within(BlockPos at) {
        return Math.hypot(at.getX() + 0.5, at.getZ() + 0.5) < HuecoMundoPlan.WALL_INNER_RADIUS;
    }
}
