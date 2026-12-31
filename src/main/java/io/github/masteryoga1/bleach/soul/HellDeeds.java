package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.HellBeing;
import io.github.masteryoga1.bleach.friends.TookPart;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

/** What a soul gains by felling those Hell keeps. */
public final class HellDeeds {
    private HellDeeds() {
    }

    /** A sinner or a warden felled by a player's own hand, blade or art: it grows by that kill as by any spirit's, learns by it, and pays its toll; and so do all who had a part in it. */
    public static void onFelled(HellBeing fallen, DamageSource source) {
        if (!(source.getEntity() instanceof Player killer) || killer instanceof FakePlayer || !SoulLogic.hasSoul(killer)) {
            return;
        }
        credit(fallen, killer);
        for (ServerPlayer helper : TookPart.others(fallen, killer)) {
            TookPart.tell(helper, fallen);
            credit(fallen, helper);
        }
    }

    private static void credit(HellBeing fallen, Player killer) {
        SoulData data = SoulLogic.get(killer);
        SoulLogic.grow(data, HollowLogic.killGrowth(SoulLogic.reiatsu(fallen), data.maxReiryoku(), false));
        killer.giveExperiencePoints(fallen.experience());
        HellTravel.pay(killer, fallen.toll());
        if (killer instanceof ServerPlayer player) {
            Milestones.grant(player, fallen.milestone());
        }
    }
}
