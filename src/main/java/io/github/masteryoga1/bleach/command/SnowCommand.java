package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowPage;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** {@code /snow}, for every player: opens the page of snow days ({@link SnowPage}), and says when it snows next to whoever is none. {@code /bleach snow} has operators begin a snow day, have the snow melt, or be gone at once. */
public final class SnowCommand {
    public static final String NAME = "snow";

    private SnowCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME).executes(context -> {
            ServerPlayer player = context.getSource().getPlayer();
            if (player != null) {
                SnowPage.open(player);
            } else {
                context.getSource().sendSuccess(() -> SnowDay.news(context.getSource().getServer().overworld()), false);
            }
            return 1;
        }));
    }

    /** What operators may do with one. */
    static LiteralArgumentBuilder<CommandSourceStack> operators() {
        return Commands.literal(NAME)
                .then(Commands.literal("start").executes(context -> begin(context.getSource())))
                .then(Commands.literal("white").executes(context -> skip(context.getSource(), "white", SnowCourse.COVERED)))
                .then(Commands.literal("melt").executes(context -> skip(context.getSource(), "melt", SnowCourse.FALLS)))
                .then(Commands.literal("stop").executes(context -> {
                    ServerLevel overworld = context.getSource().getServer().overworld();
                    if (!SnowDay.on(overworld)) {
                        return not(context.getSource(), "message.bleach.snow.not_on");
                    }
                    SnowDay.end(overworld);
                    return done(context.getSource(), "stop");
                }));
    }

    private static int begin(CommandSourceStack source) {
        ServerLevel overworld = source.getServer().overworld();
        BlockPos corner = KarakuraTown.corner(overworld);
        String not = corner == null ? "no_town" : TownTrouble.active() != null ? "trouble" : SnowDay.on(overworld) ? "already" : null;
        if (not != null) {
            return not(source, "message.bleach.snow." + not);
        }
        SnowDay.begin(overworld, corner);
        return done(source, "start");
    }

    /** Has the one that is on be this old now; one that is to be white already may be begun for it. */
    private static int skip(CommandSourceStack source, String what, int age) {
        ServerLevel overworld = source.getServer().overworld();
        if (!SnowDay.on(overworld)) {
            if (age >= SnowCourse.FALLS) {
                return not(source, "message.bleach.snow.not_on");
            }
            if (begin(source) == 0) {
                return 0;
            }
        }
        SnowDay.skipTo(overworld, age);
        return done(source, what);
    }

    private static int done(CommandSourceStack source, String what) {
        source.sendSuccess(() -> Component.translatable("commands.bleach.snow." + what), true);
        return 1;
    }

    private static int not(CommandSourceStack source, String why) {
        source.sendFailure(Component.translatable(why));
        return 0;
    }
}
