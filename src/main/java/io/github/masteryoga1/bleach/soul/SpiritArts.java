package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Which art each spirit's ability is, and what they share. */
final class SpiritArts {
    private SpiritArts() {
    }

    /** Null for one with none for the key, and for Getsuga Tenshō, whose own way {@link ShikaiEvents} keeps. */
    @Nullable
    static SpiritArt of(ZanpakutoSpirit.Ability ability) {
        return switch (ability) {
            case PETALS -> Petals.ART;
            case ICE_DRAGON -> Hyorinmaru.ART;
            case NONE, GETSUGA_TENSHO, SEGMENT_LASH -> null;
        };
    }

    /** What a melee blow of this ability's released blade does past its harm, once it has done some. */
    static void struck(ZanpakutoSpirit.Ability ability, Player wielder, LivingEntity target) {
        if (ability == ZanpakutoSpirit.Ability.ICE_DRAGON) {
            Hyorinmaru.struck(wielder, target);
        }
    }

    /**
     * How much a body bears from this wielder of a state that builds up, such as coats of rime: all of {@code most} from one
     * as strong, less the more its reiatsu outweighs his, by the ratio Kidō's binds go by, and never less than one.
     */
    static int grip(LivingEntity from, LivingEntity on, int most) {
        float ratio = KidoLogic.bindRatio(SoulLogic.reiatsu(from) * QuincyLogic.reiatsuFactor(from), on);
        return Math.max(1, Math.round(most * Math.min(1.0F, ratio)));
    }
}
