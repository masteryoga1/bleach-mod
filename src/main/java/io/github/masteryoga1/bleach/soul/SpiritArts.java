package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.InnerHollow;
import io.github.masteryoga1.bleach.kido.KidoSpell;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirit;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Which art each spirit's ability is, and what they share. */
public final class SpiritArts {
    /** The share of a swing past which vanilla has it sweep: hurried blows, which land more often, lay nothing. */
    static final float FULL_SWING = 0.9F;

    private SpiritArts() {
    }

    /** Null for one with none for the key, and for Getsuga Tenshō, whose own way {@link ShikaiEvents} keeps. */
    @Nullable
    static SpiritArt of(ZanpakutoSpirit.Ability ability) {
        return switch (ability) {
            case PETALS -> Petals.ART;
            case ICE_DRAGON -> Hyorinmaru.ART;
            case DANCES -> Dances.ART;
            case WHIRLING_WATER -> Whirl.ART;
            case ASH -> Ash.ART;
            case WEIGHT -> Weights.ART;
            case EXTENDING -> Shinso.ART;
            case FIREBALLS -> Tobiume.ART;
            case NUMBING -> Ashisogi.ART;
            case FLAMES -> Ryujin.ART;
            case CHAINED_SICKLES -> Kazeshini.ART;
            case TWIN_BLADES -> Sogyo.ART;
            case GAMES -> Katen.ART;
            case SPLITTING -> Hozukimaru.ART;
            case GIANT_ARM -> Tenken.ART;
            case SONG -> Suzumushi.ART;
            case SCENT -> Sakanade.ART;
            case WHIP -> Kinshara.ART;
            case GALE -> Tachikaze.ART;
            case DESIGNED -> OwnArt.ART;
            case NONE, GETSUGA_TENSHO, SEGMENT_LASH, SAME_SIDE -> null;
        };
    }

    /** What a melee blow of this ability's released blade does past its harm, once it has done this much. */
    static void struck(ZanpakutoSpirit.Ability ability, Player wielder, LivingEntity target, float harm) {
        if (ability == ZanpakutoSpirit.Ability.ICE_DRAGON) {
            Hyorinmaru.struck(wielder, target);
        } else if (ability == ZanpakutoSpirit.Ability.SAME_SIDE) {
            Crests.landed(wielder, target, harm);
        } else if (ability == ZanpakutoSpirit.Ability.WEIGHT && touches(wielder, target)) {
            WeightEffect.lay(target, wielder);
        } else if (ability == ZanpakutoSpirit.Ability.NUMBING && touches(wielder, target)) {
            Ashisogi.cut(wielder, target);
        } else if (ability == ZanpakutoSpirit.Ability.FLAMES && touches(wielder, target)
                && !BankaiForms.remnantFlame(wielder, SoulLogic.get(wielder))) {
            Ryujin.lights(target);
        } else if (ability == ZanpakutoSpirit.Ability.DESIGNED && touches(wielder, target)) {
            OwnArt.struck(wielder, target);
        } else if (ability == ZanpakutoSpirit.Ability.GALE) {
            Tekken.lands(wielder, target);
        }
    }

    /** Whether a blow of his leaves on this body what his blade leaves by touch, such as a coat of rime: if swung in full. */
    static boolean touches(Player wielder, LivingEntity target) {
        return target.isAlive() && wielder.getAttackStrengthScale(0.5F) > FULL_SWING;
    }

    /**
     * How much a body bears from this wielder of a state that builds up, such as coats of rime: all of {@code most} from one
     * as strong, less the more its reiatsu outweighs his, by the ratio Kidō's binds go by, and never less than one.
     */
    static int grip(LivingEntity from, LivingEntity on, int most) {
        return Math.max(1, Math.round(most * Math.min(1.0F, ratio(from, on))));
    }

    /** Ticks a state of so many seconds lasts on a body: as long as a Bakudō of his would, and none if it shrugs that off. */
    static int lasts(LivingEntity from, LivingEntity on, double seconds) {
        return KidoLogic.bindTicks((float) seconds, ratio(from, on));
    }

    private static float ratio(LivingEntity from, LivingEntity on) {
        return KidoLogic.bindRatio(SoulLogic.reiatsu(from) * QuincyLogic.reiatsuFactor(from), on);
    }

    /**
     * Holds a body fast as a Bakudō does ({@link KidoEvents#bindOne}), by the wielder's bare reiatsu: for these seconds, or
     * the share of them that ratio leaves. It fails, and changes nothing, on whom no Bakudō would hold, on one a longer bind
     * holds already, and on one still wary of this key: an art's own, and the same whoever wields it.
     */
    public static boolean hold(Player from, LivingEntity on, String key, double seconds, int colour) {
        long now = on.level().getGameTime();
        int ticks = lasts(from, on, seconds);
        if (ticks == 0 || on instanceof InnerHollow || !KidoLogic.mayBind(from, on) || KidoLogic.wary(on, key, now)
                || !on.addEffect(new MobEffectInstance(ModEffects.BAKUDO_HELD, ticks, 0, false, false, false), from)) {
            return false;
        }
        KidoLogic.markWary(on, key, now, ticks);
        BakudoEffect.markLook(on, true, new KidoSpell.Look(colour, Optional.empty(), 1.0F, Optional.empty(),
                KidoSpell.BindStyle.GLOW));
        return true;
    }
}
