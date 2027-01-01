package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.github.masteryoga1.bleach.hunt.Hunts;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Function;

/** {@code /treasure}, for every player: opens the page of the treasure hunts ({@link HuntPage}), or does at once what that does: begins one, calls friends to it or goes to theirs, helps, and ends it ({@link Hunts}). */
public final class TreasureCommand {
    public static final String NAME = "treasure";
    private static final String PLAYER = "player";

    private TreasureCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    HuntPage.open(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("start").executes(context -> done(context, player -> Hunts.begin(player, false))))
                .then(Commands.literal("friends").executes(context -> done(context, player -> Hunts.of(player) == null ? Hunts.begin(player, true) : Hunts.call(player))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> Hunts.join(player, friend));
                })))
                .then(Commands.literal("help").executes(context -> done(context, Hunts::help)))
                .then(Commands.literal("map").executes(context -> done(context, player -> {
                    Hunts.giveMap(player);
                    return null;
                })))
                .then(Commands.literal("stop").executes(context -> done(context, Hunts::stop))));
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
