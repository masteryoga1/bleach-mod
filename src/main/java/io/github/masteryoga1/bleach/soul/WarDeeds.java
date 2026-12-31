package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.PernidaThrall;
import io.github.masteryoga1.bleach.entity.WandenreichQuincy;
import io.github.masteryoga1.bleach.friends.TookPart;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

/** What a soul gains by felling the Wandenreich's own. */
public final class WarDeeds {
    private WarDeeds() {
    }

    /** One felled by a player's own hand, blade or art: that soul grows by the kill as by any spirit's, and all who had a part in it. */
    public static void onFelled(WandenreichQuincy fallen, DamageSource source) {
        if (!(source.getEntity() instanceof Player killer) || killer instanceof FakePlayer || !SoulLogic.hasSoul(killer)) {
            return;
        }
        credit(fallen, killer);
        for (ServerPlayer helper : TookPart.others(fallen, killer)) {
            TookPart.tell(helper, fallen);
            credit(fallen, helper);
        }
    }

    private static void credit(WandenreichQuincy fallen, Player killer) {
        SoulData data = SoulLogic.get(killer);
        SoulLogic.grow(data, HollowLogic.killGrowth(SoulLogic.reiatsu(fallen), data.maxReiryoku(), false));
        // What has come away from Pernida is none of the emperor's own.
        if (killer instanceof ServerPlayer player && !(fallen instanceof PernidaThrall)) {
            Milestones.grant(player, fallen.milestone());
        }
    }

    /** One of those who fought Yhwach to his end: what he had taken from every soul flows back, and the first time some of it stays. */
    public static void onKingFelled(ServerPlayer soul) {
        AdvancementHolder deed = soul.server.getAdvancements().get(BleachMod.id(Milestones.YHWACH));
        boolean first = deed != null && !soul.getAdvancements().getOrStartProgress(deed).isDone();
        Milestones.grant(soul, Milestones.YHWACH);
        if (!SoulLogic.hasSoul(soul)) {
            return;
        }
        SoulData data = SoulLogic.get(soul);
        float before = data.maxReiryoku();
        if (first) {
            SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.EMPERORS_SHARE));
            soul.sendSystemMessage(Component.translatable("message.bleach.almighty.gives_back", Math.round(data.maxReiryoku() - before))
                    .withStyle(ChatFormatting.AQUA));
        }
        data.setReiryoku(data.maxReiryoku());
        soul.heal(soul.getMaxHealth());
    }
}
