package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.RacePage;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.function.Function;

/** {@code /race}, for every player: opens the page of the ring races ({@link RacePage}), or does at once what that does: begins one alone or calls friends to one, joins one, and leaves it ({@link Race}). */
public final class RaceCommand {
    public static final String NAME = "race";
    private static final String WORDS = "message.bleach.race.", TRACK = "track", PLAYER = "player";
    private static final SimpleCommandExceptionType NO_TRACK = new SimpleCommandExceptionType(Component.translatable(WORDS + "no_track"));

    private RaceCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    RacePage.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start").then(Commands.argument(TRACK, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(RaceTrack.values()).map(RaceTrack::key), builder))
                        .executes(context -> start(context, false))
                        .then(Commands.literal("friends").executes(context -> start(context, true)))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> RacePage.join(player, friend));
                })))
                .then(Commands.literal("go").executes(context -> done(context, player -> Race.go(player) ? null : words("none"))))
                .then(Commands.literal("again").executes(context -> done(context, RacePage::again)))
                .then(Commands.literal("stop").executes(context -> done(context, RacePage::stop))));
    }

    private static int start(CommandContext<CommandSourceStack> context, boolean friends) throws CommandSyntaxException {
        String key = StringArgumentType.getString(context, TRACK);
        RaceTrack track = Arrays.stream(RaceTrack.values()).filter(each -> each.key().equals(key)).findFirst().orElseThrow(NO_TRACK::create);
        return done(context, player -> RacePage.start(player, track, friends));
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

    private static Component words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }
}
