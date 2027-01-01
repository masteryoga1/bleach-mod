package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** {@code /festival}, for every player: when and where the next festival is. {@code /bleach festival} has operators begin one, end it, or have its great fireworks at once. */
public final class FestivalCommand {
    public static final String NAME = "festival";

    private FestivalCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME).executes(context -> {
            context.getSource().sendSuccess(() -> Festival.news(context.getSource().getServer().overworld()), false);
            return 1;
        }));
    }

    /** What operators may do with one. */
    static LiteralArgumentBuilder<CommandSourceStack> operators() {
        return Commands.literal(NAME)
                .then(Commands.literal("start").executes(context -> begin(context.getSource(), 0)))
                .then(Commands.literal("finale").executes(context -> begin(context.getSource(), Festival.FINALE - 120)))
                .then(Commands.literal("stop").executes(context -> {
                    ServerLevel overworld = context.getSource().getServer().overworld();
                    if (!Festival.on(overworld)) {
                        return not(context.getSource(), "message.bleach.festival.not_on");
                    }
                    Festival.end(overworld);
                    return done(context.getSource(), "stop");
                }));
    }

    private static int begin(CommandSourceStack source, int age) {
        ServerLevel overworld = source.getServer().overworld();
        BlockPos corner = KarakuraTown.corner(overworld);
        if (corner == null) {
            return not(source, "message.bleach.festival.no_town");
        }
        if (TownTrouble.active() != null) {
            return not(source, "message.bleach.festival.trouble");
        }
        if (Festival.on(overworld)) {
            if (age == 0) {
                return not(source, "message.bleach.festival.already");
            }
            Festival.skipTo(overworld, age);
        } else {
            Festival.begin(overworld, corner, age, true);
        }
        return done(source, age == 0 ? "start" : "finale");
    }

    private static int done(CommandSourceStack source, String what) {
        source.sendSuccess(() -> Component.translatable("commands.bleach.festival." + what), true);
        return 1;
    }

    private static int not(CommandSourceStack source, String why) {
        source.sendFailure(Component.translatable(why));
        return 0;
    }
}
