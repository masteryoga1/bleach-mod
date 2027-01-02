package io.github.masteryoga1.bleach.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadCheer;
import io.github.masteryoga1.bleach.squad.SquadFlag;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.Squads;
import java.util.Collection;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /squad}, for every player: opens the page of its squad ({@link SquadPage}), or gives it a name or cheers at once. And {@code /bleach squads}, for who looks after a
 * server with friends on it.
 */
public final class SquadCommand {
    public static final String NAME = "squad";

    private SquadCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .executes(context -> SquadPage.open(context.getSource().getPlayerOrException()) ? 1 : 0)
                .then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(context -> name(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name")))))
                .then(Commands.literal("cheer").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    Component not = SquadCheer.cheer(player);
                    if (not != null) {
                        player.sendSystemMessage(not.copy().withStyle(ChatFormatting.RED));
                    }
                    return not == null ? 1 : 0;
                })));
    }

    /** Names the player's own squad; one that has none gets it with a flag made by chance. */
    private static int name(ServerPlayer player, String name) {
        if (!SquadPage.enabled()) {
            SquadPage.open(player);
            return 0;
        }
        Squad own = Squads.get(player.server).of(player.getUUID());
        player.sendSystemMessage(SquadPage.put(player, new SquadLook(name, own != null ? own.look().flag() : SquadFlag.surprise(player.getRandom()))).copy().withStyle(ChatFormatting.GREEN));
        return 1;
    }

    /** Which squads there are, and a way to be rid of one. */
    static LiteralArgumentBuilder<CommandSourceStack> squads() {
        return Commands.literal("squads")
                .executes(context -> {
                    Collection<Squad> all = Squads.get(context.getSource().getServer()).all();
                    context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.squads", all.size(),
                            ComponentUtils.formatList(all, each -> Component.literal(each.look().name() + " (" + each.by() + ")"))), false);
                    return all.size();
                })
                .then(Commands.literal("remove").then(Commands.argument("players", GameProfileArgument.gameProfile())
                        .executes(context -> remove(context.getSource(), GameProfileArgument.getGameProfiles(context, "players")))));
    }

    private static int remove(CommandSourceStack source, Collection<GameProfile> players) {
        int removed = (int) players.stream().filter(player -> Squads.get(source.getServer()).remove(player.getId())).count();
        if (removed == 0) {
            source.sendFailure(Component.translatable("commands.bleach.squads.none"));
        } else {
            source.sendSuccess(() -> Component.translatable("commands.bleach.squads.removed", removed), true);
        }
        return removed;
    }
}
