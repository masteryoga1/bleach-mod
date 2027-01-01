package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.github.masteryoga1.bleach.race.RaceTrack;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.function.Function;

/** {@code /race}, for every player: begins a ring race alone or calls friends to one, joins one, and leaves it ({@link Race}). */
public final class RaceCommand {
    public static final String NAME = "race";
    private static final String WORDS = "message.bleach.race.", TRACK = "track", PLAYER = "player";
    private static final SimpleCommandExceptionType NO_TRACK = new SimpleCommandExceptionType(Component.translatable(WORDS + "no_track"));

    private RaceCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .then(Commands.literal("start").then(Commands.argument(TRACK, StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(RaceTrack.values()).map(RaceTrack::key), builder))
                        .executes(context -> start(context, false))
                        .then(Commands.literal("friends").executes(context -> start(context, true)))))
                .then(Commands.literal("join").then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer friend = EntityArgument.getPlayer(context, PLAYER);
                    return done(context, player -> join(player, friend));
                })))
                .then(Commands.literal("go").executes(context -> done(context, player -> Race.go(player) ? null : words("none"))))
                .then(Commands.literal("again").executes(context -> done(context, player -> Race.again(player) ? null : words("off".equals(Race.refusal(player)) ? "not.off" : "not_over"))))
                .then(Commands.literal("stop").executes(context -> done(context, player -> Race.of(player) != null && XcutionGame.leave(player) ? null : words("none")))));
    }

    private static int start(CommandContext<CommandSourceStack> context, boolean friends) throws CommandSyntaxException {
        String key = StringArgumentType.getString(context, TRACK);
        RaceTrack track = Arrays.stream(RaceTrack.values()).filter(each -> each.key().equals(key)).findFirst().orElseThrow(NO_TRACK::create);
        return done(context, player -> start(player, track, friends));
    }

    /** Begins a race for this one; why not, if it can't. */
    @Nullable
    public static Component start(ServerPlayer player, RaceTrack track, boolean friends) {
        String not = Race.refusal(player);
        return not != null ? words("not." + not) : Race.begin(player, track, friends) ? null : words("not.full");
    }

    /** Takes this one into the race its friend is in; why not, if it can't. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = Race.refusal(player);
        Race race = Race.of(friend);
        return not != null ? words("not." + not) : race == null ? words("no_race", friend.getDisplayName()) : race.running() ? words("running", friend.getDisplayName())
                : Race.join(player, friend) ? null : words("not.full");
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
