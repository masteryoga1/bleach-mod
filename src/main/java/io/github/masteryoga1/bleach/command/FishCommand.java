package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import io.github.masteryoga1.bleach.fish.FishPage;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** {@code /fish}, for every player and no operator's: opens the book of the spirit fish it has caught ({@link FishPage}). */
public final class FishCommand {
    private FishCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fish").executes(context -> {
            FishPage.show(context.getSource().getPlayerOrException(), true);
            return 1;
        }));
    }
}
