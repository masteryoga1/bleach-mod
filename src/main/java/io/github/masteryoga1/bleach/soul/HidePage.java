package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideWish;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

/** What a player asks for of hide-and-seek, with {@code /hide}, and why not where it can't be done. */
public final class HidePage {
    private HidePage() {
    }

    /** Begins a game for this one; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, HidePlace place, HideWish wish, boolean friends) {
        String not = HideGame.refusal(player);
        return not != null ? words("not." + not) : HideGame.taken(place) ? words("not.taken", place.title()) : HideGame.begin(player, place, wish, friends) ? null : words("not.full");
    }

    /** Takes this one into the game its friend is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = HideGame.refusal(player);
        HideGame game = HideGame.of(friend);
        return not != null ? words("not." + not) : game == null ? words("no_game", friend.getDisplayName()) : game.part() != HideView.Part.WAIT ? words("running", friend.getDisplayName())
                : HideGame.join(player, friend) ? null : words("not.full");
    }

    /** Plays once more; or why not, in words. */
    @Nullable
    public static Component again(ServerPlayer player) {
        HideGame game = HideGame.of(player);
        return HideGame.again(player) ? null : game == null ? words("none") : "off".equals(HideGame.refusal(player)) ? words("not.off") : game.part() != HideView.Part.OVER ? words("not_over")
                : words("not.taken", game.place().title());
    }

    /** Takes this one home from its game; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return HideGame.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Component.translatable("message.bleach.hide." + last, about);
    }
}
