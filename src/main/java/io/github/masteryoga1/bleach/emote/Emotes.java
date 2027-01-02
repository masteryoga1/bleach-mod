package io.github.masteryoga1.bleach.emote;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Who strikes a pose or dances ({@link Emote}), as the server has it. It changes nothing but how a player looks: the client stops it at the first step,
 * jump or blow of its player, and the server where the player is hurt, carried off or can do it no longer. Nothing of it is saved.
 */
public final class Emotes {
    /** How far one may be pushed about, by those who dance beside it, before it counts as having gone away, in blocks. */
    private static final double ROOM = 1.5;
    /** From how far one may join another, and how far away one still follows whom it joined, in blocks. */
    public static final double NEAR = 12.0, FOLLOWED = 32.0;
    /** How long after one a player may ask for the next, in ticks. */
    private static final int LEAST = 4;

    /**
     * What a player does now.
     *
     * @param since  the game time it began
     * @param at     where it did
     * @param leader whom it joined: what that one does next, it does too; null for one that began by itself
     */
    public record Doing(Emote emote, long since, Vec3 at, @Nullable UUID leader) {
    }

    private Emotes() {
    }

    public static void register(IEventBus bus) {
        bus.addListener(Emotes::onTick);
        bus.addListener(Emotes::onHurt);
        bus.addListener(Emotes::onStartTracking);
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                stop(player);
            }
        });
    }

    /** What this player does now, or null. */
    @Nullable
    public static Doing of(ServerPlayer player) {
        return player.getExistingData(SoulAttachments.EMOTE).orElse(null);
    }

    /** Why this player can do none now, in the words {@code message.bleach.emote.not.<why>}, or null if it can. */
    @Nullable
    public static String refusal(ServerPlayer player) {
        return !able(player) ? "held" : player.isPassenger() ? "riding" : player.isSleeping() ? "asleep" : player.onGround() || player.getAbilities().flying ? null : "air";
    }

    /** Whether its body is its own to move: it lives, and nothing has hold of it. */
    private static boolean able(ServerPlayer player) {
        return !SoulForm.isHeld(player) && !(SoulLogic.hasSoul(player) && VisoredLogic.takenOver(SoulLogic.get(player)));
    }

    /** Whether the player may ask for one now. No hand is quicker than this, and all who see it are told of each. */
    public static boolean asks(ServerPlayer player) {
        int now = player.server.getTickCount();
        if (player.getData(SoulAttachments.EMOTE_ASKED) + LEAST > now) {
            return false;
        }
        player.setData(SoulAttachments.EMOTE_ASKED, now);
        return true;
    }

    /** Begins this, or changes to it, and shows it to all who see the player, and those who joined it do the same; returns why not where it can't. */
    @Nullable
    public static Component start(ServerPlayer player, Emote emote) {
        Component not = start(player, emote, null);
        if (not == null) {
            lead(player, player, emote);
        }
        return not;
    }

    /** Has all who follow this one do the same, and from now on follow the first of them; whoever is too far off or can no longer see that one is let go. */
    private static void lead(ServerPlayer first, ServerPlayer followed, Emote emote) {
        for (ServerPlayer other : first.serverLevel().players()) {
            if (other == first || !(of(other) instanceof Doing doing) || !followed.getUUID().equals(doing.leader)) {
                continue;
            }
            if (other.distanceToSqr(first) > FOLLOWED * FOLLOWED || !sees(other, first)) {
                other.setData(SoulAttachments.EMOTE, new Doing(doing.emote, doing.since, doing.at, null));
            } else if (start(other, emote, first.getUUID()) == null) {
                lead(first, other, emote);
            }
        }
    }

    /** Whether this player has the other before its eyes as far as spirits and the unseen go, which most of the living don't. */
    public static boolean sees(ServerPlayer player, ServerPlayer other) {
        return (!SoulLogic.isSpirit(other) || SoulLogic.seesSpirits(player)) && !other.isInvisibleTo(player);
    }

    /** Does what this other player does, and from now on whatever it does next; or what the one does whom that one joined. Nothing where there is nothing to see. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer other) {
        if (other == player || other.level() != player.level() || other.distanceToSqr(player) > NEAR * NEAR || !(of(other) instanceof Doing doing) || !sees(player, other)) {
            return null;
        }
        ServerPlayer first = doing.leader == null ? null : player.server.getPlayerList().getPlayer(doing.leader);
        boolean led = first != null && first != player && first.level() == player.level() && first.distanceToSqr(player) <= FOLLOWED * FOLLOWED && of(first) != null && sees(player, first);
        // Who is joined by the one it joined leads on.
        ServerPlayer leads = led || first == player ? first : other;
        Component not = start(player, doing.emote, leads == player ? null : leads.getUUID());
        if (not == null) {
            lead(leads, player, doing.emote);
        }
        if (not == null && doing.emote.isDance()) {
            Milestones.grant(player, Milestones.DANCE_FRIENDS);
            Milestones.grant(other, Milestones.DANCE_FRIENDS);
        }
        return not;
    }

    @Nullable
    private static Component start(ServerPlayer player, Emote emote, @Nullable UUID leader) {
        String not = refusal(player);
        if (not != null) {
            return Component.translatable("message.bleach.emote.not." + not);
        }
        if (of(player) instanceof Doing doing && doing.emote == emote) {
            player.setData(SoulAttachments.EMOTE, new Doing(emote, doing.since, doing.at, leader));
            return null;
        }
        player.setData(SoulAttachments.EMOTE, new Doing(emote, player.level().getGameTime(), player.position(), leader));
        BleachNetwork.broadcastEmote(player, Optional.of(emote));
        Milestones.grant(player, Milestones.EMOTE);
        return null;
    }

    /** The nearest who dances within so many blocks of this creature and is seen by it, as spirits are by none of the living; or null. */
    @Nullable
    public static ServerPlayer dancerNear(LivingEntity from, double far) {
        ServerPlayer nearest = null;
        for (Player each : from.level().players()) {
            if (each instanceof ServerPlayer player && of(player) instanceof Doing doing && doing.emote.isDance() && player.distanceToSqr(from) <= far * far
                    && (!SoulLogic.isSpirit(player) || SoulLogic.isSpirit(from) || Festival.allAreSeen(from.level())) && !player.isInvisible()
                    && (nearest == null || player.distanceToSqr(from) < nearest.distanceToSqr(from))) {
                nearest = player;
            }
        }
        return nearest;
    }

    /** Ends it, if it does any. */
    public static void stop(ServerPlayer player) {
        if (player.removeData(SoulAttachments.EMOTE) != null) {
            BleachNetwork.broadcastEmote(player, Optional.empty());
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && of(player) instanceof Doing doing && (!able(player) || player.isPassenger() || player.isSleeping()
                || player.isFallFlying() || player.isSwimming() || player.position().distanceToSqr(doing.at) > ROOM * ROOM)) {
            stop(player);
        }
    }

    /** A blow ends it; an empty belly does not, or a hungry Hollow could not dance for long. */
    private static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0.0F && !event.getSource().is(DamageTypes.STARVE) && !event.getSource().is(HollowBody.SOUL_HUNGER)) {
            stop(player);
        }
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target && of(target) instanceof Doing doing) {
            BleachNetwork.sendEmote(viewer, target, doing);
        }
    }
}
