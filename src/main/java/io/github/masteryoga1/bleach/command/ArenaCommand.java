package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.soul.ArenaRecord;
import io.github.masteryoga1.bleach.soul.ArenaScores;
import io.github.masteryoga1.bleach.soul.ArenaScores.Score;
import io.github.masteryoga1.bleach.soul.ArenaWaves;
import io.github.masteryoga1.bleach.soul.WaveArena;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** {@code /arena}, for every player and no operator's but for {@code wave}: the Hollow arena, each player's best and the world's, with words to click. */
public final class ArenaCommand {
    private static final String NAME = "arena", WAVE = "wave", PLAYER = "player";

    private ArenaCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> done(context, ArenaCommand::show))
                .then(Commands.literal("start").executes(context -> done(context, player -> start(player, 1)))
                        .then(Commands.argument(WAVE, IntegerArgumentType.integer(1))
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(context.getSource().getPlayer() instanceof ServerPlayer player
                                        ? ArenaWaves.beginnings(WaveArena.record(player).best()).stream().map(String::valueOf) : Stream.of(), builder))
                                .executes(context -> done(context, player -> start(player, IntegerArgumentType.getInteger(context, WAVE))))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> join(player, friend));
                })))
                .then(Commands.literal("stop").executes(context -> done(context, ArenaCommand::stop)))
                .then(Commands.literal(WAVE).requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument(WAVE, IntegerArgumentType.integer(1, 1_000)).executes(context ->
                                done(context, player -> WaveArena.skipTo(player, IntegerArgumentType.getInteger(context, WAVE)))))));
    }

    private static int done(CommandContext<CommandSourceStack> context, Predicate<ServerPlayer> act) throws CommandSyntaxException {
        return act.test(context.getSource().getPlayerOrException()) ? 1 : 0;
    }

    /** Begins a game with this wave, or says why not. */
    public static boolean start(ServerPlayer player, int wave) {
        if (hindered(player)) {
            return false;
        }
        if (!ArenaWaves.beginnings(WaveArena.record(player).best()).contains(wave)) {
            tell(player, ChatFormatting.RED, wave % ArenaWaves.STEP == 1 ? "not_yet" : "no_beginning", wave - 1);
            return false;
        }
        if (!WaveArena.begin(player, wave)) {
            tell(player, ChatFormatting.RED, "no_stage");
            return false;
        }
        return true;
    }

    /** Goes into the game this friend of its team is in, or says why not. */
    public static boolean join(ServerPlayer player, ServerPlayer friend) {
        if (hindered(player)) {
            return false;
        }
        String not = !Friends.get(player.server).together(player.getUUID(), friend.getUUID()) ? "no_friend" : WaveArena.of(friend) == null ? "not_there" : null;
        if (not != null || !WaveArena.join(player, friend)) {
            tell(player, ChatFormatting.RED, not == null ? "no_stage" : not, friend.getDisplayName());
            return false;
        }
        return true;
    }

    private static boolean hindered(ServerPlayer player) {
        String why = WaveArena.refusal(player);
        if (why != null) {
            tell(player, ChatFormatting.RED, "not." + why);
        }
        return why != null;
    }

    private static boolean stop(ServerPlayer player) {
        if (WaveArena.of(player) != null) {
            return XcutionGame.leave(player);
        }
        tell(player, ChatFormatting.RED, "none");
        return false;
    }

    /** What it is, how far this one has come, how to begin, whom to join, and the world's best. */
    private static boolean show(ServerPlayer player) {
        ArenaRecord record = WaveArena.record(player);
        tell(player, ChatFormatting.GOLD, "what");
        tell(player, ChatFormatting.GRAY, "what.under");
        if (record.best() > 0) {
            tell(player, ChatFormatting.AQUA, "best", record.alone(), record.helped());
        }
        if (WaveArena.of(player) != null) {
            player.sendSystemMessage(click(words("click.stop"), "/" + NAME + " stop", ChatFormatting.GRAY));
        } else {
            MutableComponent line = Component.empty();
            for (int wave : ArenaWaves.beginnings(record.best())) {
                line.append(click(wave == 1 ? words("click.start") : words("click.start_at", wave), "/" + NAME + " start " + wave, ChatFormatting.GREEN)).append(" ");
            }
            for (ServerPlayer mate : Friends.mates(player)) {
                if (WaveArena.of(mate) != null) {
                    line.append(joins(mate)).append(" ");
                }
            }
            player.sendSystemMessage(line);
        }
        List<Score> best = ArenaScores.get(player.server).best();
        if (!best.isEmpty()) {
            tell(player, ChatFormatting.LIGHT_PURPLE, "list");
            for (int each = 0; each < best.size(); each++) {
                tell(player, best.get(each).souls().contains(player.getUUID()) ? ChatFormatting.GREEN : ChatFormatting.WHITE, "list.line", each + 1,
                        String.join(", ", best.get(each).names()), best.get(each).wave());
            }
        }
        return true;
    }

    /** The words to click that take a friend into this one's game. */
    public static Component joins(ServerPlayer friend) {
        return click(words("click.join", friend.getDisplayName()), "/" + NAME + " join " + friend.getGameProfile().getName(), ChatFormatting.GREEN);
    }

    private static MutableComponent click(Component word, String typed, ChatFormatting colour) {
        return ComponentUtils.wrapInSquareBrackets(word).withStyle(style -> style.withColor(colour).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, typed))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", typed))));
    }

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable("message.bleach.arena." + last, about);
    }

    private static void tell(ServerPlayer player, ChatFormatting colour, String last, Object... about) {
        player.sendSystemMessage(words(last, about).withStyle(colour));
    }
}
