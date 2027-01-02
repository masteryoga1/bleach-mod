package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.soul.HideGame;
import io.github.masteryoga1.bleach.soul.HidePage;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.function.Function;

/** {@code /hide}, for every player: opens the page of hide-and-seek ({@link HidePage}), or does at once what that does: begins a game of hide-and-seek, alone or with friends, joins one, and leaves it ({@link HideGame}). */
public final class HideCommand {
    public static final String NAME = "hide";
    private static final String WORDS = "message.bleach.hide.", PLACE = "place", PLAYER = "player";
    private static final SimpleCommandExceptionType NO_PLACE = new SimpleCommandExceptionType(Component.translatable(WORDS + "no_place"));

    private HideCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var place = Commands.argument(PLACE, StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(HidePlace.values()).map(HidePlace::key), builder));
        for (HideWish wish : HideWish.values()) {
            place.then(Commands.literal(wish.key()).executes(context -> start(context, wish, false))
                    .then(Commands.literal("friends").executes(context -> start(context, wish, true))));
        }
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    HidePage.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start").then(place))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> HidePage.join(player, friend));
                })))
                .then(Commands.literal("go").executes(context -> done(context, player -> HideGame.go(player) ? null : Component.translatable(WORDS + "none"))))
                .then(Commands.literal("again").executes(context -> done(context, HidePage::again)))
                .then(Commands.literal("stop").executes(context -> done(context, HidePage::stop))));
    }

    private static int start(CommandContext<CommandSourceStack> context, HideWish wish, boolean friends) throws CommandSyntaxException {
        String key = StringArgumentType.getString(context, PLACE);
        HidePlace place = Arrays.stream(HidePlace.values()).filter(each -> each.key().equals(key)).findFirst().orElseThrow(NO_PLACE::create);
        return done(context, player -> HidePage.start(player, place, wish, friends));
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
