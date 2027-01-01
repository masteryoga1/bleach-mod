package io.github.masteryoga1.bleach.emote;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.VisoredLogic;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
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

    /**
     * What a player does now.
     *
     * @param since the game time it began
     * @param at    where it did
     */
    public record Doing(Emote emote, long since, Vec3 at) {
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

    /** Begins this, or changes to it, and shows it to all who see the player; returns why not where it can't. */
    @Nullable
    public static Component start(ServerPlayer player, Emote emote) {
        String not = refusal(player);
        if (not != null) {
            return Component.translatable("message.bleach.emote.not." + not);
        }
        if (of(player) instanceof Doing doing && doing.emote == emote) {
            return null;
        }
        player.setData(SoulAttachments.EMOTE, new Doing(emote, player.level().getGameTime(), player.position()));
        BleachNetwork.broadcastEmote(player, Optional.of(emote));
        Milestones.grant(player, Milestones.EMOTE);
        return null;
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
