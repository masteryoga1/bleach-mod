package io.github.masteryoga1.bleach.squad;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.trophy.Trophy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The stars a squad wins by whatever those who go with it play to its end: a mission, a race, a cup, a hunt, a game of hide-and-seek, great waves, a boss. Each of them
 * wins some for it, so a squad that plays together has them sooner. They are never spent, and open one {@link SquadPrize} after the other.
 */
public final class SquadStars {
    /** What a boss that fell is worth to each who had a part in it, and a cup to its champion; whatever else there is, one. */
    public static final int BOSS = 3, CHAMPION = 3;

    /** What each boss's milestone is worth: those of the trophies for bosses. A Menos Grande comes with others of its kind, and is worth one. */
    private static final Map<String, Integer> BOSSES = Arrays.stream(Trophy.values()).filter(trophy -> trophy.group() == Trophy.Group.HOLLOW || trophy.group() == Trophy.Group.LAS_NOCHES || trophy.group() == Trophy.Group.QUINCY)
            .collect(Collectors.toMap(Trophy::getSerializedName, trophy -> trophy == Trophy.MENOS_GRANDE ? 1 : BOSS));

    private SquadStars() {
    }

    /** How many stars there are for a fall that gives this milestone, or 0 where it is no boss's. */
    public static int ofBoss(String milestone) {
        return BOSSES.getOrDefault(milestone, 0);
    }

    /** This player has done something that is worth so many stars to the squad it goes with, if it goes with one. */
    public static void earn(ServerPlayer player, int stars) {
        Squad flies = stars > 0 && SquadPage.enabled() ? Squads.flownBy(player) : null;
        if (flies == null) {
            return;
        }
        int before = flies.stars(), now = Squads.get(player.server).earn(flies.owner(), stars);
        Component name = Component.literal(flies.look().name()).withStyle(ChatFormatting.GOLD);
        player.sendSystemMessage(SquadPage.words("stars", stars, name, now).withStyle(ChatFormatting.YELLOW));
        List<SquadPrize> fresh = Arrays.stream(SquadPrize.values()).filter(prize -> prize.isOpen(now) && !prize.isOpen(before)).toList();
        List<ServerPlayer> all = new ArrayList<>(Friends.mates(player));
        all.add(player);
        for (ServerPlayer each : all) {
            for (SquadPrize prize : fresh) {
                each.sendSystemMessage(SquadPage.words("prize", name, prize.title().withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.AQUA).append(" ")
                        .append(SquadPage.words("prize.look").withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/squad")))));
            }
            if (!fresh.isEmpty()) {
                each.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.6F, 1.2F);
            }
            if (SquadPrize.next(now) == null) {
                Milestones.grant(each, Milestones.SQUAD_STARS);
            }
        }
    }
}
