package io.github.masteryoga1.bleach.guide;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.quincy.BloodlineMode;
import io.github.masteryoga1.bleach.soul.QuincyLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

/**
 * Leaves a new player time to look round. What comes by itself only to be played with waits its turn, one thing after the
 * other, and is told of at length only so often: who does not go to it has heard, and is busy.
 */
public final class FirstSteps {
    /** How long one has played in this world before it is told of the page of fun things, before little spirits and before beasts to ride come, in ticks. */
    public static final int FUN = 6000, PETS = 9600, RIDES = 26400;
    /** How often one is told at length of each of these. */
    private static final int AT_LENGTH = 2;

    private FirstSteps() {
    }

    /** Whether this player has said what blood it was born with and has played for so long in this world. */
    public static boolean played(ServerPlayer player, int ticks) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) >= ticks
                && !(SoulLogic.hasSoul(player) && awaitsBlood(SoulLogic.get(player)));
    }

    /** Whether this soul has yet to hear what blood it was born with: never where the server neither asks nor rolls for it. */
    static boolean awaitsBlood(SoulData data) {
        return QuincyLogic.needsBloodlineChoice(data) && BleachConfig.get(BleachConfig.QUINCY_BLOODLINE_MODE) != BloodlineMode.OFF;
    }

    /** Whether this player has heard of these at length as often as it ever will. */
    public static boolean heard(ServerPlayer player, String what) {
        return player.getData(SoulAttachments.GUIDE).has(mark(what, AT_LENGTH));
    }

    /** Whether this player is to be told of these at length now, and not in a few words; that is noted. */
    public static boolean atLength(ServerPlayer player, String what) {
        GuideRecord record = player.getData(SoulAttachments.GUIDE);
        for (int time = 1; time <= AT_LENGTH; time++) {
            if (!record.has(mark(what, time))) {
                GuideEvents.mark(player, mark(what, time));
                return true;
            }
        }
        return false;
    }

    private static String mark(String what, int time) {
        return "heard." + what + "." + time;
    }
}
