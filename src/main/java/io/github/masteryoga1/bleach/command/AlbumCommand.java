package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import io.github.masteryoga1.bleach.camera.Album;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** {@code /album}, for every player: opens its album of pictures ({@link Album}). */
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
}
