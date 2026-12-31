package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.soul.Mission;
import io.github.masteryoga1.bleach.soul.MissionRecord;
import io.github.masteryoga1.bleach.soul.MissionRecord.Offer;
import io.github.masteryoga1.bleach.soul.Missions;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.function.BiPredicate;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** {@code /missions}, for every player and no operator's: today's missions, each with a word to click that starts it. */
public final class MissionsCommand {
    private static final String NAME = "missions", MISSION = "mission";

    private MissionsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> done(context, MissionsCommand::list))
                .then(Commands.literal("start").then(Commands.argument(MISSION, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                context.getSource().getPlayer() instanceof ServerPlayer player
                                        ? Missions.record(player).offers().stream().filter(offer -> !offer.finished()).map(Offer::mission) : Stream.of(), builder))
                        .executes(context -> done(context, (player, data) ->
                                Missions.start(player, data, Mission.named(StringArgumentType.getString(context, MISSION)))))))
                .then(Commands.literal("stop").executes(context -> done(context, (player, data) -> Missions.stop(player)))));
    }

    private static int done(CommandContext<CommandSourceStack> context, BiPredicate<ServerPlayer, SoulData> act) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        return act.test(player, SoulLogic.get(player)) ? 1 : 0;
    }

    /** Tells this soul of its board, or why it has none; whether it has one. */
    public static boolean list(ServerPlayer player, SoulData data) {
        String refusal = Missions.refusal(player, data);
        MissionRecord record = Missions.board(player, data);
        if (refusal != null || record.offers().isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.bleach.mission.none." + (refusal != null ? refusal : "nothing")).withStyle(ChatFormatting.GRAY));
            return false;
        }
        player.sendSystemMessage(Component.translatable("message.bleach.mission.today", record.finished(), record.offers().size()).withStyle(ChatFormatting.AQUA));
        record.offers().forEach(offer -> player.sendSystemMessage(line(player, data, record, offer)));
        return true;
    }

    /** One of them: how it stands, how hard it is, and what to click; how it is done and what it pays while pointed at. */
    private static Component line(ServerPlayer player, SoulData data, MissionRecord record, Offer offer) {
        Mission mission = offer.what();
        boolean on = record.onIt() == mission;
        MutableComponent title = mission.title().withStyle(offer.finished() ? ChatFormatting.DARK_GRAY : on ? ChatFormatting.GOLD : ChatFormatting.WHITE);
        MutableComponent line = Component.literal(offer.finished() ? "✔ " : on ? "▶ " : "• ").withStyle(offer.finished() ? ChatFormatting.GREEN : ChatFormatting.GOLD).append(title);
        if (offer.finished()) {
            return line;
        }
        line.append(Component.literal(" " + "★".repeat(mission.worth())).withStyle(ChatFormatting.YELLOW));
        if (offer.done() > 0) {
            line.append(Component.translatable("message.bleach.mission.so_far", offer.done(), mission.need()).withStyle(ChatFormatting.GRAY));
        }
        Component about = Component.empty().append(mission.how()).append(CommonComponents.NEW_LINE).append(Component.translatable("message.bleach.mission.pays",
                ComponentUtils.formatList(Missions.pays(player, data, mission), Component.literal(", "))).withStyle(ChatFormatting.AQUA));
        line.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, about)));
        return line.append(CommonComponents.SPACE).append(on ? click("stop", "/" + NAME + " stop", ChatFormatting.GRAY)
                : click("start", "/" + NAME + " start " + offer.mission(), ChatFormatting.GREEN));
    }

    /** The words to click that show the board. */
    public static Component opens() {
        return click("see", "/" + NAME, ChatFormatting.GREEN);
    }

    private static Component click(String word, String typed, ChatFormatting colour) {
        return ComponentUtils.wrapInSquareBrackets(Component.translatable("message.bleach.mission.click." + word)).withStyle(style -> style
                .withColor(colour).withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, typed)));
    }
}
