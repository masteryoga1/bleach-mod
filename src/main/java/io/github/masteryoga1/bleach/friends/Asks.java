package io.github.masteryoga1.bleach.friends;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** What players have asked each other of one kind and got no answer to yet. An ask stands for a minute. Server thread only, never saved. */
final class Asks {
    static final int STANDS_TICKS = 60 * 20;

    /** Who asked whom, and of what world's clock until when it stands; the newest last. */
    private final Map<Ask, Long> open = new LinkedHashMap<>();

    private record Ask(UUID by, UUID of) {
    }

    /** Notes this ask; false if the same one stands already. */
    boolean ask(ServerPlayer by, ServerPlayer of) {
        long now = now(by);
        open.values().removeIf(until -> !stands(until, now));
        return open.putIfAbsent(new Ask(by.getUUID(), of.getUUID()), now + STANDS_TICKS) == null;
    }

    /** Whether the first has asked the second, and has no answer yet. */
    boolean stands(UUID by, ServerPlayer of) {
        Long until = open.get(new Ask(by, of.getUUID()));
        return until != null && stands(until, now(of));
    }

    /** Who asked this player last, or null when nothing that was asked of it stands. */
    @Nullable
    UUID last(ServerPlayer of) {
        UUID last = null;
        for (Ask ask : open.keySet()) {
            if (ask.of.equals(of.getUUID()) && stands(ask.by, of)) {
                last = ask.by;
            }
        }
        return last;
    }

    /** Takes this ask off, answered; whether it stood. */
    boolean take(UUID by, ServerPlayer of) {
        boolean stood = stands(by, of);
        open.remove(new Ask(by, of.getUUID()));
        return stood;
    }

    /** Whoever leaves the game, or plays already, has nothing asked of it or by it any more. */
    void forget(UUID soul) {
        open.keySet().removeIf(ask -> ask.by.equals(soul) || ask.of.equals(soul));
    }

    void clear() {
        open.clear();
    }

    /** A time from another world of this session, or from before the clock was set back, is none. */
    private static boolean stands(long until, long now) {
        return now < until && until <= now + STANDS_TICKS;
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    // ---- The two answers ----

    /** The two words to click after a question, which run {@code /<command> yes <name>} and {@code no}. */
    static Component answers(String command, ServerPlayer by) {
        return Component.literal(" ").append(answer(command, "yes", by, ChatFormatting.GREEN)).append(" ")
                .append(answer(command, "no", by, ChatFormatting.RED));
    }

    private static MutableComponent answer(String command, String word, ServerPlayer by, ChatFormatting colour) {
        String typed = "/" + command + " " + word + " " + by.getGameProfile().getName();
        return ComponentUtils.wrapInSquareBrackets(Component.translatable("message.bleach.friends." + word)).withStyle(style -> style
                .withColor(colour).withBold(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, typed))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.bleach.friends.click", typed))));
    }
}
