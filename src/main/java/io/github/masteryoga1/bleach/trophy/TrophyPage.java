package io.github.masteryoga1.bleach.trophy;

import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** The Trophies page as the server knows it: how each trophy stands for a player, and what it may take from there. */
public final class TrophyPage {
    /** How a trophy stands: still to win; won and never handed over; handed over long enough ago for another one; or lately. */
    public enum Stand {
        LEFT, WAITS, AGAIN, HANDED;

        public static final StreamCodec<ByteBuf, Stand> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Stand::ordinal);

        public boolean isWon() {
            return this != LEFT;
        }

        public boolean canBeTaken() {
            return this == WAITS || this == AGAIN;
        }
    }

    /** What is asked for on the page: how it stands, one trophy, or all that wait. */
    public enum Act {
        LOOK, TAKE, TAKE_ALL;

        public static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Act::ordinal);
    }

    /** What the page answers: nothing, that it was put into the bag, that there is no room there, or that now is no time for it. */
    public enum Answer {
        NONE, TAKEN, FULL, NOT_NOW;

        public static final StreamCodec<ByteBuf, Answer> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[Mth.clamp(index, 0, values().length - 1)], Answer::ordinal);
    }

    /** After this long another one of the same may be had, for one that was lost: a day of the world's. */
    public static final int AGAIN_TICKS = Level.TICKS_PER_DAY;

    private TrophyPage() {
    }

    public static Stand stand(ServerPlayer player, Trophy trophy) {
        if (!Trophies.isWon(player, trophy)) {
            return Stand.LEFT;
        }
        Long handed = player.getData(SoulAttachments.TROPHIES).handed().get(trophy.id());
        long since = handed == null ? 0L : player.level().getGameTime() - handed;
        // A world whose clock was set back would hold it back for ever.
        return handed == null ? Stand.WAITS : since < 0L || since >= AGAIN_TICKS ? Stand.AGAIN : Stand.HANDED;
    }

    /** How each of them stands, in their order. */
    public static List<Stand> stands(ServerPlayer player) {
        return Arrays.stream(Trophy.values()).map(trophy -> stand(player, trophy)).toList();
    }

    /** How many are won and were never handed over. */
    static int waiting(ServerPlayer player) {
        return (int) stands(player).stream().filter(stand -> stand == Stand.WAITS).count();
    }

    /** Does what a player's page asks for, and sends the page back as it stands then. */
    public static Answer act(ServerPlayer player, Act act, Trophy trophy) {
        Answer answer = switch (act) {
            case LOOK -> Answer.NONE;
            case TAKE -> stand(player, trophy).canBeTaken() ? take(player, trophy) : Answer.NONE;
            case TAKE_ALL -> takeAll(player);
        };
        if (answer == Answer.TAKEN) {
            player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
        }
        BleachNetwork.sendTrophies(player, stands(player), answer);
        return answer;
    }

    private static Answer take(ServerPlayer player, Trophy trophy) {
        return !player.isAlive() || player.isSpectator() || Duel.isGuest(player) ? Answer.NOT_NOW : Trophies.hand(player, trophy) ? Answer.TAKEN : Answer.FULL;
    }

    /** All that wait, for as long as there is room. */
    private static Answer takeAll(ServerPlayer player) {
        Answer answer = Answer.NONE;
        for (Trophy trophy : Trophy.values()) {
            if (stand(player, trophy) == Stand.WAITS) {
                answer = take(player, trophy);
                if (answer != Answer.TAKEN) {
                    return answer;
                }
            }
        }
        return answer;
    }
}
