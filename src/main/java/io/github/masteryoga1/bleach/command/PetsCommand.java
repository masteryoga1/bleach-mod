package io.github.masteryoga1.bleach.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetPage;
import io.github.masteryoga1.bleach.pet.PetRecord;
import io.github.masteryoga1.bleach.pet.Pets;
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

/** {@code /pets}, for every player and no operator's: opens the page of its little spirits. {@code /pets list} says the same in the chat, with words to click to call one or send it home. */
public final class PetsCommand {
    private static final String NAME = "pets", CALLED = "name";

    private PetsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var call = Commands.literal("call");
        var name = Commands.literal("name");
        for (PetKind kind : PetKind.values()) {
            call.then(Commands.literal(kind.getSerializedName()).executes(context -> done(context, player -> Pets.call(player, kind))));
            name.then(Commands.literal(kind.getSerializedName()).then(Commands.argument(CALLED, StringArgumentType.greedyString())
                    .executes(context -> done(context, player -> Pets.rename(player, kind, StringArgumentType.getString(context, CALLED))))));
        }
        dispatcher.register(Commands.literal(NAME).executes(context -> {
            PetPage.open(context.getSource().getPlayerOrException());
            return 1;
        }).then(Commands.literal("list").executes(context -> {
            list(context.getSource().getPlayerOrException());
            return 1;
        })).then(call).then(name).then(Commands.literal("home").executes(context -> done(context, Pets::sendHome))));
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
        PetRecord record = Pets.record(player);
        player.sendSystemMessage(Component.translatable("message.bleach.pet.list", record.kinds().size(), PetKind.values().length).withStyle(ChatFormatting.LIGHT_PURPLE));
        for (PetKind kind : PetKind.values()) {
            player.sendSystemMessage(line(player, kind, record.pet(kind), record.company() == kind));
        }
    }

    private static Component line(ServerPlayer player, PetKind kind, Pet pet, boolean along) {
        if (pet == null) {
            return Component.literal("? ").append(kind.title()).append(": ").append(kind.home()).withStyle(ChatFormatting.DARK_GRAY);
        }
        MutableComponent line = Component.empty().append(Pets.called(pet)).append(" ").append(Pets.hearts(pet.hearts())).append(" ");
        if (pet.isHungry(player.level().getGameTime())) {
            line.append(Component.translatable("message.bleach.pet.list.hungry", kind.snack().getDescription()).withStyle(ChatFormatting.GOLD)).append(" ");
        }
        line.append(along ? click("home", "/" + NAME + " home", ChatFormatting.YELLOW) : click("call", "/" + NAME + " call " + kind.getSerializedName(), ChatFormatting.GREEN));
        return line.withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.empty().append(kind.title()).append("\n").append(kind.help()))));
    }

    private static Component click(String word, String command, ChatFormatting colour) {
        return ComponentUtils.wrapInSquareBrackets(Component.translatable("message.bleach.pet.click." + word)).withStyle(style -> style.withColor(colour)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }
}
