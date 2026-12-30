package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.PernidaThrall;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

/** What a soul gains by felling the Wandenreich's own. */
public final class WarDeeds {
    private WarDeeds() {
    }

    /** One felled by a player's own hand, blade or art: that soul grows by the kill as by any spirit's. */
    public static void onFelled(WandenreichQuincy fallen, DamageSource source) {
        if (!(source.getEntity() instanceof Player killer) || killer instanceof FakePlayer || !SoulLogic.hasSoul(killer)) {
            return;
        }
        SoulData data = SoulLogic.get(killer);
        SoulLogic.grow(data, HollowLogic.killGrowth(SoulLogic.reiatsu(fallen), data.maxReiryoku(), false));
        // What has come away from Pernida is none of the emperor's own.
        if (killer instanceof ServerPlayer player && !(fallen instanceof PernidaThrall)) {
            Milestones.grant(player, fallen.milestone());
        }
    }
}
