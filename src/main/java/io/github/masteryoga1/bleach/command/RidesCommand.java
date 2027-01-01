package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.RidePage;
import io.github.masteryoga1.bleach.ride.RideRecord;
import io.github.masteryoga1.bleach.ride.Rides;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** {@code /rides}, for every player and no operator's: opens the page of those it can ride ({@link RidePage}), or does by words what may be done there. */
public final class RidesCommand {
    private static final String NAME = "rides", CALLED = "name";

    private RidesCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var call = Commands.literal("call");
        var name = Commands.literal("name");
        for (RideKind kind : RideKind.values()) {
            call.then(Commands.literal(kind.getSerializedName()).executes(context -> done(context, player -> Rides.call(player, kind))));
            name.then(Commands.literal(kind.getSerializedName()).then(Commands.argument(CALLED, StringArgumentType.greedyString())
                    .executes(context -> done(context, player -> Rides.rename(player, kind, StringArgumentType.getString(context, CALLED))))));
        }
        dispatcher.register(Commands.literal(NAME).executes(context -> {
            RidePage.open(context.getSource().getPlayerOrException());
            return 1;
        }).then(Commands.literal("list").executes(context -> {
            list(context.getSource().getPlayerOrException());
            return 1;
        })).then(call).then(name).then(Commands.literal("home").executes(context -> done(context, Rides::sendHome))));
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

    private static void list(ServerPlayer player) {
        RideRecord record = Rides.record(player);
        player.sendSystemMessage(Rides.words("list", record.kinds().size(), RideKind.values().length).withStyle(ChatFormatting.GREEN));
        for (RideKind kind : RideKind.values()) {
            player.sendSystemMessage(line(kind, record.ride(kind), record.company() == kind));
        }
    }

    private static Component line(RideKind kind, Ride ride, boolean out) {
        if (ride == null) {
            return Component.literal("? ").append(kind.title()).append(": ").append(kind.home()).withStyle(ChatFormatting.DARK_GRAY);
        }
        MutableComponent line = Component.empty().append(Rides.called(ride)).append(" ").append(Rides.hearts(ride.hearts())).append(" ")
                .append(click("call", "/" + NAME + " call " + kind.getSerializedName(), ChatFormatting.GREEN));
        if (out) {
            line.append(" ").append(click("home", "/" + NAME + " home", ChatFormatting.YELLOW));
        }
        return line.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.empty().append(kind.title()).append("\n").append(kind.help()))));
    }

    private static Component click(String word, String command, ChatFormatting colour) {
        return ComponentUtils.wrapInSquareBrackets(Rides.words("click." + word)).withStyle(style -> style.withColor(colour)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }
}
