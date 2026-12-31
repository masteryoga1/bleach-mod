package io.github.masteryoga1.bleach.friends;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerPlayer;

/** {@code /friends}, for every player and no operator's: who is on its team, and all that {@link FriendsEvents} does with one. */
public final class FriendsCommand {
    static final String NAME = "friends";
    private static final String PLAYER = "player";

    private FriendsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> list(context.getSource().getPlayerOrException()))
                .then(Commands.literal("invite").then(Commands.argument(PLAYER, EntityArgument.player())
                        .executes(context -> {
                            ServerPlayer other = EntityArgument.getPlayer(context, PLAYER);
                            return done(context, player -> FriendsEvents.invite(player, other));
                        })))
                .then(Commands.literal("yes").executes(context -> done(context, player -> FriendsEvents.answer(player, null, true)))
                        .then(asker((player, who) -> FriendsEvents.answer(player, who, true))))
                .then(Commands.literal("no").executes(context -> done(context, player -> FriendsEvents.answer(player, null, false)))
                        .then(asker((player, who) -> FriendsEvents.answer(player, who, false))))
                .then(Commands.literal("leave").executes(context -> done(context, FriendsEvents::leave)))
                .then(Commands.literal("remove").then(Commands.argument(PLAYER, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                context.getSource().getPlayer() instanceof ServerPlayer player ? team(player).values() : List.of(), builder))
                        .executes(FriendsCommand::remove))));
    }

    static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?> asker(BiPredicate<ServerPlayer, UUID> act) {
        return Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
            UUID who = EntityArgument.getPlayer(context, PLAYER).getUUID();
            return done(context, player -> act.test(player, who));
        });
    }

    static int done(CommandContext<CommandSourceStack> context, Predicate<ServerPlayer> act) throws CommandSyntaxException {
        return act.test(context.getSource().getPlayerOrException()) ? 1 : 0;
    }

    private static Map<UUID, String> team(ServerPlayer player) {
        return Friends.get(player.server).team(player.getUUID());
    }

    /** By the name it was last seen by, as it may be away. */
    private static int remove(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, PLAYER);
        return done(context, player -> {
            UUID soul = team(player).entrySet().stream().filter(each -> each.getValue().equalsIgnoreCase(name))
                    .map(Map.Entry::getKey).findFirst().orElse(null);
            if (soul == null) {
                FriendsEvents.tell(player, ChatFormatting.RED, "not_on");
                return false;
            }
            return FriendsEvents.sendAway(player, soul);
        });
    }

    private static int list(ServerPlayer player) {
        Map<UUID, String> team = team(player);
        if (team.isEmpty()) {
            FriendsEvents.tell(player, ChatFormatting.GRAY, "no_team");
            FriendsEvents.tell(player, ChatFormatting.GRAY, "how");
            return 0;
        }
        Component names = ComponentUtils.formatList(team.entrySet(), each -> Component.literal(each.getValue())
                .withStyle(player.server.getPlayerList().getPlayer(each.getKey()) != null ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        FriendsEvents.tell(player, ChatFormatting.GRAY, "team", names);
        return team.size();
    }
}
