package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.masteryoga1.bleach.soul.Cup;
import io.github.masteryoga1.bleach.soul.Tournament;
import io.github.masteryoga1.bleach.soul.TournamentPage;
import java.util.Arrays;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /tournament}, for every player: says which cups there are, begins a tournament for one alone or with friends, joins one to fight or look on, and leaves it ({@link Tournament}). */
public final class TournamentCommand {
    public static final String NAME = "tournament";
    private static final String CUP = "cup", PLAYER = "player";
    private static final SimpleCommandExceptionType NO_CUP = new SimpleCommandExceptionType(Component.translatable("message.bleach.tournament.no_cup"));

    private TournamentCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    TournamentPage.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start").then(Commands.argument(CUP, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Cup.values()).map(Cup::key), builder))
                        .executes(context -> start(context, false))
                        .then(Commands.literal("friends").executes(context -> start(context, true)))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> TournamentPage.join(player, friend));
                })))
                .then(Commands.literal("go").executes(context -> done(context, TournamentPage::go)))
                .then(Commands.literal("stop").executes(context -> done(context, TournamentPage::stop))));
    }

    private static int start(CommandContext<CommandSourceStack> context, boolean friends) throws CommandSyntaxException {
        String key = StringArgumentType.getString(context, CUP);
        Cup cup = Arrays.stream(Cup.values()).filter(each -> each.key().equals(key)).findFirst().orElseThrow(NO_CUP::create);
        return done(context, player -> TournamentPage.start(player, cup, friends));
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
