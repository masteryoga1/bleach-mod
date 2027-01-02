package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.story.Chapter;
import io.github.masteryoga1.bleach.story.Stories;
import io.github.masteryoga1.bleach.story.StoryRun;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /story}: the story adventure, for everybody; and what operators may do with one ({@code /bleach story}). */
public final class StoryCommand {
    public static final String NAME = "story";
    private static final String PLAYER = "player", PLAYERS = "players", CHAPTER = "chapter", SCENE = "scene";

    private StoryCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> done(context, Stories::begin))
                .then(Commands.literal("start").executes(context -> done(context, Stories::begin))
                        .then(Commands.argument(CHAPTER, IntegerArgumentType.integer(1, Chapter.values().length))
                                .executes(context -> done(context, player -> Stories.begin(player, Chapter.values()[IntegerArgumentType.getInteger(context, CHAPTER) - 1])))))
                .then(Commands.literal("friends").executes(context -> done(context, Stories::call)))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> Stories.join(player, friend));
                })))
                .then(Commands.literal("home").executes(context -> done(context, Stories::home)))
                .then(Commands.literal("stop").executes(context -> done(context, Stories::leave))));
    }

    /** What operators may do: have somebody know so many chapters, or stand at some scene of one. */
    static LiteralArgumentBuilder<CommandSourceStack> operators() {
        return Commands.literal(NAME).then(Commands.argument(PLAYERS, EntityArgument.players())
                .then(Commands.literal("forget").executes(context -> all(context, "forget", player -> Stories.know(player, List.of()))))
                .then(Commands.literal("know").executes(context -> all(context, "know", player -> Stories.know(player, List.of(Chapter.values())))))
                .then(Commands.literal("next").executes(context -> all(context, "next", player -> {
                    StoryRun run = Stories.of(player);
                    if (run != null) {
                        run.lead(run.at() + 1);
                        Stories.changed(player.server);
                    }
                })))
                .then(Commands.literal("go").then(Commands.argument(CHAPTER, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Chapter.values()).map(Chapter::key), builder))
                        .executes(context -> go(context, 1))
                        .then(Commands.argument(SCENE, IntegerArgumentType.integer(1)).executes(context -> go(context, IntegerArgumentType.getInteger(context, SCENE)))))));
    }

    private static int go(CommandContext<CommandSourceStack> context, int scene) throws CommandSyntaxException {
        Chapter chapter = Chapter.of(StringArgumentType.getString(context, CHAPTER));
        if (chapter == null) {
            context.getSource().sendFailure(Component.translatable("commands.bleach.story.no_chapter"));
            return 0;
        }
        return all(context, "go", player -> {
            Stories.know(player, Arrays.stream(Chapter.values()).limit(chapter.ordinal()).toList());
            Stories.begin(player, chapter);
            StoryRun run = Stories.of(player);
            if (run != null) {
                run.lead(scene - 1);
                Stories.changed(player.server);
            }
        });
    }

    private static int all(CommandContext<CommandSourceStack> context, String what, Consumer<ServerPlayer> act) throws CommandSyntaxException {
        List<ServerPlayer> players = List.copyOf(EntityArgument.getPlayers(context, PLAYERS));
        players.forEach(act);
        context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.story." + what, players.size()), true);
        return players.size();
    }

    /** Does this for whoever typed it, and tells it why not where it can't be done. */
    private static int done(CommandContext<CommandSourceStack> context, Function<ServerPlayer, Component> act) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Component not = act.apply(player);
        if (not != null) {
            player.sendSystemMessage(not.copy().withStyle(ChatFormatting.RED));
        }
        return not == null ? 1 : 0;
    }
}
