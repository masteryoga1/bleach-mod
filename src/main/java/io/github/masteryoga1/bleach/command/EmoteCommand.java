package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /emote}, for every player: opens the page of poses and dances, or strikes or dances the one named, or stops. */
public final class EmoteCommand {
    public static final String NAME = "emote";
    private static final String WHICH = "which";
    private static final SimpleCommandExceptionType NO_EMOTE = new SimpleCommandExceptionType(Component.translatable("message.bleach.emote.no_emote"));

    private EmoteCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> {
                    BleachNetwork.openEmotes(context.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("stop").executes(context -> {
                    Emotes.stop(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.argument(WHICH, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Emote.values()).map(Emote::key), builder))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            Component not = Emotes.start(player, Emote.named(StringArgumentType.getString(context, WHICH)).orElseThrow(NO_EMOTE::create));
                            if (not != null) {
                                player.sendSystemMessage(not.copy().withStyle(ChatFormatting.RED));
                            }
                            return not == null ? 1 : 0;
                        })));
    }
}
