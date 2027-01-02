package io.github.masteryoga1.bleach.soul;

import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/** What a player may ask of the tournaments ({@link Tournament}), with {@code /tournament}: which cups there are, and the ways in and out. */
public final class TournamentPage {
    private TournamentPage() {
    }

    /** Tells this player which cups there are, and how it may come to each. */
    public static void open(ServerPlayer player) {
        TournamentRecord record = Tournament.record(player);
        player.sendSystemMessage(words("what").copy().withStyle(ChatFormatting.GRAY));
        for (Cup cup : Cup.values()) {
            MutableComponent line = cup.title().copy().append(" ");
            if (record.open(cup)) {
                line.append(words("cup.won", record.won(cup)).copy().withStyle(ChatFormatting.GRAY)).append(" ")
                        .append(Tournament.click("click.alone", "start " + cup.key())).append(" ").append(Tournament.click("click.friends", "start " + cup.key() + " friends"));
            } else {
                line.append(words("not.closed", cup.before().title()).copy().withStyle(ChatFormatting.DARK_GRAY));
            }
            player.sendSystemMessage(line);
        }
    }

    /** Begins one for this cup; or why not, in words. */
    @Nullable
    public static Component start(ServerPlayer player, Cup cup, boolean friends) {
        String not = Tournament.refusal(player);
        return not != null ? words("not." + not) : !Tournament.record(player).open(cup) ? words("not.closed", cup.before().title())
                : Tournament.begin(player, cup, friends) ? null : words("not.full");
    }

    /** Takes this one into the one its friend is in; or why not, in words. */
    @Nullable
    public static Component join(ServerPlayer player, ServerPlayer friend) {
        String not = Tournament.refusal(player);
        Tournament game = Tournament.of(friend);
        return not != null ? words("not." + not) : game == null ? words("not_in", friend.getDisplayName())
                : game.phase() == Tournament.Phase.CHEER ? words("over", friend.getDisplayName()) : Tournament.join(player, friend) ? null : words("not.full");
    }

    /** Begins the one it waits in at once; or why not, in words. */
    @Nullable
    public static Component go(ServerPlayer player) {
        return Tournament.go(player) ? null : words("not_waiting");
    }

    /** Takes this one home; or why not, in words. */
    @Nullable
    public static Component stop(ServerPlayer player) {
        return Tournament.of(player) != null && XcutionGame.leave(player) ? null : words("none");
    }

    private static Component words(String last, Object... about) {
        return Tournament.words(last, about);
    }
}
