package io.github.masteryoga1.bleach.client;

import com.google.common.collect.MapMaker;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Who strikes a pose or dances, as this client knows it from the server, and how far each is into it. Dances go by one clock, the world's, so that all who dance
 * the same are in step; it is kept even here, as the world's own jumps a little with every word from the server. While its own player does one, the camera steps
 * out and looks at it.
 */
final class ClientEmotes {
    /** How long a body takes into a pose and out of it, in ticks. */
    private static final float FADE = 5.0F;
    /** Further than this from the world's clock ours is set to it, and nearer it is led there by this share each tick. */
    private static final double FAR = 8.0, LED = 0.1;

    /** What one player does, since when by the world's clock, and when this client saw it begin; and what it did before, until that moment, and how much of that was seen. */
    private static final class Act {
        @Nullable
        private Emote now, before;
        private double since, began, beforeSince;
        private float beforeShare;
    }

    /** One stance a body is in now, and how much of the way. */
    record Part(Stance stance, float share) {
    }

    /** By the very player, not by its number as the game compares them: one that comes into sight again is another. */
    private static final Map<Player, Act> ACTS = new MapMaker().weakKeys().makeMap();
    private static double clock;
    /** Whether the camera has stepped out of its player's eyes for this, to go back after. */
    private static boolean outside;

    private ClientEmotes() {
    }

    /** What the server says this player does now. */
    static void set(Player player, Optional<Emote> emote, long since) {
        Act act = ACTS.computeIfAbsent(player, key -> new Act());
        Emote next = emote.orElse(null);
        if (next == act.now) {
            return;
        }
        act.beforeShare = share(act, clock);
        act.before = act.now;
        act.beforeSince = act.since;
        act.now = next;
        act.since = since;
        // One that has been at it since before it came into sight is not seen to begin.
        act.began = next != null && clock - since > 2.0F * FADE ? since : clock;
        if (player == Minecraft.getInstance().player) {
            look(next != null);
        }
    }

    /** What this player does now, or null. */
    @Nullable
    static Emote of(Player player) {
        Act act = ACTS.get(player);
        return act == null ? null : act.now;
    }

    /** How much of the way a body is into what it does. */
    private static float share(Act act, double at) {
        float way = Mth.clamp((float) (at - act.began) / FADE, 0.0F, 1.0F);
        return way * way * (3.0F - 2.0F * way);
    }

    /** All the stances a player's body is in at this moment, each put on over the one before; none for one that does nothing. */
    static List<Part> parts(Player player, float partialTick) {
        Act act = ACTS.get(player);
        if (act == null) {
            return List.of();
        }
        double at = clock + partialTick;
        float share = share(act, at);
        List<Part> parts = new ArrayList<>(2);
        // Out of the last one as it goes into the next, or back to how it stands.
        if (act.before != null && share < 1.0F) {
            parts.add(new Part(EmoteMoves.at(act.before, beat(act.before, at, act.beforeSince)), act.beforeShare * (1.0F - share)));
        }
        if (act.now != null) {
            parts.add(new Part(EmoteMoves.at(act.now, beat(act.now, at, act.since)), share));
        }
        return parts;
    }

    /** The beat all dances are at now. */
    static float beat(float partialTick) {
        return (float) ((clock + partialTick) / Emote.BEAT % Emote.ROUND);
    }

    /** The beat a dance is at, the same for all, or how many beats a pose has been held. */
    private static float beat(Emote emote, double at, double since) {
        return (float) (emote.isDance() ? at / Emote.BEAT % Emote.ROUND : (at - since) / Emote.BEAT);
    }

    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.level == null || player == null) {
            return;
        }
        double before = clock, behind = minecraft.level.getGameTime() - clock;
        if (Math.abs(behind) > FAR) {
            clock += behind;
        } else if (!minecraft.isPaused() && minecraft.level.tickRateManager().runsNormally()) {
            clock += 1.0 + (behind - 1.0) * LED;
        }
        if (of(player) != null && moves(minecraft, player)) {
            stop(player);
        }
        DanceParty.tick(minecraft, minecraft.level, player, before, clock);
    }

    /** Whether the camera is out to look at its player. */
    static boolean isOutside() {
        return outside;
    }

    /** The time all dances go by, in ticks. */
    static double clock(float partialTick) {
        return clock + partialTick;
    }

    /** Whether the player wants to do something else: go, jump, sneak, strike or use what it holds. */
    private static boolean moves(Minecraft minecraft, LocalPlayer player) {
        return player.input.forwardImpulse != 0.0F || player.input.leftImpulse != 0.0F || player.input.jumping || player.input.shiftKeyDown
                || minecraft.screen == null && (minecraft.options.keyAttack.isDown() || minecraft.options.keyUse.isDown()) || !player.isAlive();
    }

    /** At once here, and the server tells the others. */
    private static void stop(LocalPlayer player) {
        set(player, Optional.empty(), 0L);
        BleachNetwork.requestEmote(Optional.empty());
    }

    /** Steps out of the player's eyes to look at it, or back in, if the camera is still where that put it. */
    private static void look(boolean out) {
        Minecraft minecraft = Minecraft.getInstance();
        if (out && !outside && !CameraView.isUp() && BleachClientConfig.emoteCamera() && minecraft.options.getCameraType().isFirstPerson()) {
            outside = true;
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (!out && outside) {
            outside = false;
            if (minecraft.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
                minecraft.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
    }

    /** Out of the world, and into another body: whatever it did is over. */
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTS.clear();
        DanceParty.clear();
        look(false);
    }

    static void onNewBody(ClientPlayerNetworkEvent.Clone event) {
        look(false);
    }
}
