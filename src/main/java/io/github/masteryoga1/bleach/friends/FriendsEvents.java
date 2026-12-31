package io.github.masteryoga1.bleach.friends;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * How players come onto a team and off it, by {@link FriendsCommand} or by the page on the soul screen: one asks, and the other
 * has a minute to say yes. Whoever is on a team may ask, and its leader alone may send one away. The teams are {@link Friends}'.
 */
@EventBusSubscriber(modid = BleachMod.MODID)
public final class FriendsEvents {
    static final String WORDS = "message.bleach.friends.";
    private static final Asks ASKS = new Asks();

    private FriendsEvents() {
    }

    // ---- On and off a team ----

    /** Asks this player onto the other's team. What comes of it is told in chat, and is true if it was asked. */
    public static boolean invite(ServerPlayer by, ServerPlayer of) {
        Friends friends = Friends.get(by.server);
        // One who was asked first and asks back has said yes by it.
        if (friends.team(by.getUUID()).isEmpty() && ASKS.stands(of.getUUID(), by)) {
            return answer(by, of.getUUID(), true);
        }
        String refused = by.getUUID().equals(of.getUUID()) ? "self"
                : friends.together(by.getUUID(), of.getUUID()) ? "already"
                : !friends.team(of.getUUID()).isEmpty() ? "taken"
                : !friends.hasRoom(by.getUUID()) ? "full" : null;
        if (refused == null && !ASKS.ask(by, of)) {
            refused = "asked_already";
        }
        if (refused != null) {
            tell(by, ChatFormatting.RED, refused, of.getDisplayName());
            return false;
        }
        tell(by, ChatFormatting.GRAY, "asked", of.getDisplayName());
        of.sendSystemMessage(words("ask", by.getDisplayName()).withStyle(ChatFormatting.AQUA).append(Asks.answers(FriendsCommand.NAME, by)));
        of.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
        return true;
    }

    /** This player's answer to who asked it, or to whoever did last; true if there was somebody to answer and it could be done. */
    public static boolean answer(ServerPlayer of, @Nullable UUID who, boolean yes) {
        UUID by = who != null ? who : ASKS.last(of);
        ServerPlayer host = by == null ? null : of.server.getPlayerList().getPlayer(by);
        if (host == null || !ASKS.take(by, of)) {
            tell(of, ChatFormatting.RED, "no_ask");
            return false;
        }
        if (!yes) {
            tell(of, ChatFormatting.GRAY, "said_no", host.getDisplayName());
            tell(host, ChatFormatting.GRAY, "refused", of.getDisplayName());
            return true;
        }
        Friends friends = Friends.get(of.server);
        boolean on = !friends.team(of.getUUID()).isEmpty();
        if (on || !friends.join(by, host.getGameProfile().getName(), of.getUUID(), of.getGameProfile().getName())) {
            tell(of, ChatFormatting.RED, on ? "leave_first" : "full", host.getDisplayName());
            return false;
        }
        for (ServerPlayer mate : Friends.mates(of)) {
            tell(mate, ChatFormatting.GREEN, "joined", of.getDisplayName());
        }
        tell(of, ChatFormatting.GREEN, "you_joined", host.getDisplayName());
        Milestones.grant(of, Milestones.FRIENDS);
        Milestones.grant(host, Milestones.FRIENDS);
        tell(of, ChatFormatting.GRAY, "what");
        tell(host, ChatFormatting.GRAY, "what");
        return true;
    }

    /** Whether the first has asked the second onto its team, and has no answer yet. */
    static boolean asks(ServerPlayer by, ServerPlayer of) {
        return ASKS.stands(by.getUUID(), of);
    }

    /** Takes this player off its team, and tells the rest. */
    public static boolean leave(ServerPlayer soul) {
        var mates = Friends.mates(soul);
        if (!Friends.get(soul.server).leave(soul.getUUID())) {
            tell(soul, ChatFormatting.RED, "no_team");
            return false;
        }
        tell(soul, ChatFormatting.GRAY, "you_left");
        mates.forEach(mate -> tell(mate, ChatFormatting.GRAY, "left", soul.getDisplayName()));
        return true;
    }

    /** Its leader sends this one off the team, in the game or away. */
    public static boolean sendAway(ServerPlayer leader, UUID soul) {
        Friends friends = Friends.get(leader.server);
        String name = friends.team(leader.getUUID()).get(soul);
        String refused = name == null ? "not_on" : !friends.leads(leader.getUUID()) ? "not_leader" : soul.equals(leader.getUUID()) ? "self" : null;
        if (refused != null) {
            tell(leader, ChatFormatting.RED, refused);
            return false;
        }
        var mates = Friends.mates(leader);
        friends.leave(soul);
        tell(leader, ChatFormatting.GRAY, "left", name);
        for (ServerPlayer mate : mates) {
            tell(mate, ChatFormatting.GRAY, mate.getUUID().equals(soul) ? "sent_away" : "left", name);
        }
        return true;
    }

    static MutableComponent words(String last, Object... about) {
        return Component.translatable(WORDS + last, about);
    }

    static void tell(ServerPlayer player, ChatFormatting colour, String last, Object... about) {
        player.sendSystemMessage(words(last, about).withStyle(colour));
    }

    // ---- Events ----

    /** A friend's blow, or a friend's companion's, does nothing to a friend's companion, which no game rule keeps by itself. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (Friends.spares(event.getSource().getEntity(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Friends.get(player.server).called(player.getUUID(), player.getGameProfile().getName());
        }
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
        FriendsCommand.register(event.getDispatcher());
    }
}
