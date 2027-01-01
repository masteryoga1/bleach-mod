package io.github.masteryoga1.bleach.soul;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What a dug up treasure is worth to a soul beside what lies in the chest ({@code Hunts}): emeralds, or souls for a Hollow, which has no use for those. */
public final class HuntPay {
    /** What it is worth to a Hollow, in the gifts of {@link Missions}: for one found with help, and for one without. */
    private static final int WORTH = 1, CLEVER_WORTH = 2;

    private HuntPay() {
    }

    /** Hands it over and tells what it was, in words. */
    public static List<Component> pay(ServerPlayer soul, int emeralds, int points, boolean clever) {
        SoulData data = SoulLogic.get(soul);
        List<Component> gifts = new ArrayList<>();
        if (data.state() == SoulState.HOLLOW) {
            int worth = clever ? CLEVER_WORTH : WORTH;
            gifts.addAll(Missions.gifts(data, Mission.Side.HOLLOW, worth));
            Missions.gift(soul, data, Mission.Side.HOLLOW, worth);
            SoulEvents.refresh(soul);
        } else if (emeralds > 0) {
            gifts.add(Missions.reward("pay", emeralds));
            TownFavours.pay(soul, emeralds);
        }
        soul.giveExperiencePoints(points);
        return gifts;
    }
}
