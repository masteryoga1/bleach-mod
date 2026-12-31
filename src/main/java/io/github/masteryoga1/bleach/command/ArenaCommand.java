package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.soul.ArenaPage;
import io.github.masteryoga1.bleach.soul.ArenaWaves;
import io.github.masteryoga1.bleach.soul.WaveArena;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /arena}, for every player and no operator's but for {@code wave}: opens the Hollow arena's page ({@link ArenaPage}), or does at once what that has buttons for. */
public final class ArenaCommand {
    public static final String NAME = "arena";
    private static final String WAVE = "wave", PLAYER = "player";

    private ArenaCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    ArenaPage.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start").executes(context -> done(context, player -> ArenaPage.start(player, 1)))
                        .then(Commands.argument(WAVE, IntegerArgumentType.integer(1))
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(context.getSource().getPlayer() instanceof ServerPlayer player
                                        ? ArenaWaves.beginnings(WaveArena.record(player).best()).stream().map(String::valueOf) : Stream.of(), builder))
                                .executes(context -> done(context, player -> ArenaPage.start(player, IntegerArgumentType.getInteger(context, WAVE))))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> ArenaPage.join(player, friend));
                })))
                .then(Commands.literal("stop").executes(context -> done(context, ArenaPage::stop)))
                .then(Commands.literal(WAVE).requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.argument(WAVE, IntegerArgumentType.integer(1, 1_000)).executes(context ->
                                WaveArena.skipTo(context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, WAVE)) ? 1 : 0))));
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
