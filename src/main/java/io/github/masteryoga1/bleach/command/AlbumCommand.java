package io.github.masteryoga1.bleach.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.masteryoga1.bleach.camera.Album;
import io.github.masteryoga1.bleach.camera.Photo;
import io.github.masteryoga1.bleach.camera.PictureStore;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.camera.Prints;
import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /album}, for every player: opens its album of pictures ({@link Album}). And {@code /bleach pictures}, for who looks after a server with friends on it. */
public final class AlbumCommand {
    public static final String NAME = "album";

    private AlbumCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME).executes(context -> {
            Album.open(context.getSource().getPlayerOrException());
            return 1;
        }));
    }

    /** How many pictures there are, and two ways to be rid of some: the one held or looked at, and all in somebody's album. */
    static LiteralArgumentBuilder<CommandSourceStack> pictures() {
        return Commands.literal("pictures")
                .executes(context -> {
                    int count = PictureStore.get(context.getSource().getServer()).count();
                    context.getSource().sendSuccess(() -> Component.translatable("commands.bleach.pictures", count, BleachConfig.get(BleachConfig.WORLD_PICTURES)), false);
                    return count;
                })
                .then(Commands.literal("remove").executes(context -> remove(context.getSource(), context.getSource().getPlayerOrException())))
                .then(Commands.literal("clear").then(Commands.argument("players", GameProfileArgument.gameProfile())
                        .executes(context -> clear(context.getSource(), GameProfileArgument.getGameProfiles(context, "players")))));
    }

    private static int remove(CommandSourceStack source, ServerPlayer player) {
        Print print = Prints.before(player);
        if (print == null || !Album.remove(player.server, print.photo().id())) {
            source.sendFailure(Component.translatable("commands.bleach.pictures.none"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.bleach.pictures.removed", 1), true);
        return 1;
    }

    private static int clear(CommandSourceStack source, Collection<GameProfile> players) {
        int count = 0;
        for (GameProfile player : players) {
            for (Photo photo : PictureStore.get(source.getServer()).album(player.getId())) {
                count += Album.remove(source.getServer(), photo.id()) ? 1 : 0;
            }
        }
        int removed = count;
        source.sendSuccess(() -> Component.translatable("commands.bleach.pictures.removed", removed), true);
        return removed;
    }
}
