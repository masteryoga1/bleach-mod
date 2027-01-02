package io.github.masteryoga1.bleach.friends;

import com.mojang.brigadier.CommandDispatcher;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.Tournament;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** {@code /duel}, for every player: how one asks another to practise on each other, and gives up; the duel itself is {@link Duel}. */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class DuelCommand {
    private static final String NAME = "duel", PLAYER = "player";
    private static final Asks ASKS = new Asks();

    private DuelCommand() {
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(NAME)
                .then(Commands.literal("yes").executes(context -> FriendsCommand.done(context, player -> answer(player, null, true)))
                        .then(FriendsCommand.asker((player, who) -> answer(player, who, true))))
                .then(Commands.literal("no").executes(context -> FriendsCommand.done(context, player -> answer(player, null, false)))
                        .then(FriendsCommand.asker((player, who) -> answer(player, who, false))))
                .then(Commands.literal("stop").executes(context -> FriendsCommand.done(context, DuelCommand::stop)))
                .then(Commands.argument(PLAYER, EntityArgument.player()).executes(context -> {
                    ServerPlayer other = EntityArgument.getPlayer(context, PLAYER);
                    return FriendsCommand.done(context, player -> challenge(player, other));
                })));
    }

    /** Asks the other for a duel; true if it was asked. One who was asked first and asks back has said yes by it. */
    public static boolean challenge(ServerPlayer by, ServerPlayer of) {
        if (by == of) {
            tell(by, ChatFormatting.RED, "self");
            return false;
        }
        if (ASKS.stands(of.getUUID(), by)) {
            return answer(by, of.getUUID(), true);
        }
        if (hindered(by, by, of)) {
            return false;
        }
        if (!ASKS.ask(by, of)) {
            tell(by, ChatFormatting.RED, "asked_already", of.getDisplayName());
            return false;
        }
        tell(by, ChatFormatting.GRAY, "asked", of.getDisplayName());
        of.sendSystemMessage(words("ask", by.getDisplayName()).withStyle(ChatFormatting.GOLD).append(Asks.answers(NAME, by)));
        tell(of, ChatFormatting.GRAY, "what");
        of.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    /** This player's answer to who asked it for a duel, or to whoever did last; true if there was somebody to answer and it could be done. */
    public static boolean answer(ServerPlayer of, @Nullable UUID who, boolean yes) {
        UUID by = who != null ? who : ASKS.last(of);
        ServerPlayer other = by == null ? null : of.server.getPlayerList().getPlayer(by);
        if (other == null || !ASKS.stands(by, of)) {
            tell(of, ChatFormatting.RED, "no_ask");
            return false;
        }
        // What hinders them now may be over in a moment, so the ask stands on.
        if (yes && hindered(of, other, of)) {
            return false;
        }
        ASKS.take(by, of);
        if (!yes) {
            tell(of, ChatFormatting.GRAY, "said_no", other.getDisplayName());
            tell(other, ChatFormatting.GRAY, "refused", of.getDisplayName());
            return true;
        }
        if (!Duel.begin(other, of)) {
            tell(of, ChatFormatting.RED, "no_stage");
            tell(other, ChatFormatting.RED, "no_stage");
            return false;
        }
        ASKS.forget(by);
        ASKS.forget(of.getUUID());
        return true;
    }

    /** Whether one of these two may begin no duel now, which the first is told, and why. */
    private static boolean hindered(ServerPlayer told, ServerPlayer... souls) {
        for (ServerPlayer soul : souls) {
            String why = Duel.refusal(soul);
            if (why != null) {
                tell(told, ChatFormatting.RED, "not." + why, soul.getDisplayName());
                return true;
            }
        }
        return false;
    }

    /** Gives the duel up that this player is in. One that gives up a match of a tournament is beaten, but still there. */
    public static boolean stop(ServerPlayer soul) {
        if (Duel.lost(soul, Tournament.of(soul) == null)) {
            return true;
        }
        tell(soul, ChatFormatting.RED, "none");
        return false;
    }

    /** Whether the first has asked the second for a duel, and has no answer yet. */
    static boolean asks(ServerPlayer by, ServerPlayer of) {
        return ASKS.stands(by.getUUID(), of);
    }

    private static MutableComponent words(String last, Object... about) {
        return Component.translatable("message.bleach.duel." + last, about);
    }

    private static void tell(ServerPlayer player, ChatFormatting colour, String last, Object... about) {
        player.sendSystemMessage(words(last, about).withStyle(colour));
    }

    @SubscribeEvent
    static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ASKS.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        ASKS.clear();
    }

    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }
}
