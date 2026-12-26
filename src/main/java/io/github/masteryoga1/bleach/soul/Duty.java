package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.soul.Orders.Deed;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The duties of the divisions: an order of a division's own, which a member's first order is, and every second one after it
 * ({@link Orders#ask}). Its duty is all that sets one division apart from another: none makes its members any stronger. By
 * our notes, at second hand, canon ties the Second to the Stealth Force and has the Eleventh fight by the sword alone; the
 * deeds asked here are the mod's own, and so are the other six duties. The First, Fourth, Eighth, Ninth and Twelfth have
 * none yet.
 */
public enum Duty implements Orders.Task {
    /** With the bare hand, or by any blow at all from behind. */
    SECOND(Division.SECOND, 3, Stat.HAKUDA, fall -> fall.byHand() || fall.fromBehind()),
    THIRD(Division.THIRD, 3, Stat.ZANJUTSU, Fall::unhurt),
    FIFTH(Division.FIFTH, 3, Stat.KIDO, fall -> fall.blow().is(KidoEvents.HADO)),
    /** After a proud house, which does not draw for little. */
    SIXTH(Division.SIXTH, 3, Stat.ZANJUTSU, fall -> fall.byBlade() && fall.sealed()),
    SEVENTH(Division.SEVENTH, 3, Stat.HAKUDA, Fall::guards),
    TENTH(Division.TENTH, 3, Stat.ZANJUTSU, fall -> fall.night() && fall.hollow().level().dimension() == Level.OVERWORLD),
    /** The blade's own blow, sealed or released, but none of its arts. */
    ELEVENTH(Division.ELEVENTH, 4, Stat.ZANJUTSU, Fall::byBlade),
    /** Souls sent on by Konsō, so no Hollow is its deed, however it fell. */
    THIRTEENTH(Division.THIRTEENTH, Deed.SENT_ON, 4, Stat.HOHO, fall -> false);

    /** How near a Hollow somebody must stand, as it falls, to have been guarded from it. */
    private static final double GUARDED = 16.0;

    private final Division division;
    private final Deed deed;
    private final int need;
    private final Stat art;
    private final Predicate<Fall> counts;

    Duty(Division division, int need, Stat art, Predicate<Fall> counts) {
        this(division, Deed.FELLED, need, art, counts);
    }

    Duty(Division division, Deed deed, int need, Stat art, Predicate<Fall> counts) {
        this.division = division;
        this.deed = deed;
        this.need = need;
        this.art = art;
        this.counts = counts;
    }

    /** This division's duty, or null for one that has none yet, and for no division. */
    @Nullable
    public static Duty of(@Nullable Division division) {
        for (Duty duty : values()) {
            if (duty.division == division) {
                return duty;
            }
        }
        return null;
    }

    /** Whether a Hollow that fell so counts towards this duty. It asks and changes nothing. */
    public boolean judge(Fall fall) {
        return counts.test(fall);
    }

    /** Its rule in full, which the few words of its order leave out. */
    public Component rule() {
        return Component.translatable("order.bleach." + getSerializedName() + ".rule");
    }

    @Override
    public String getSerializedName() {
        return "duty_" + division.getSerializedName();
    }

    @Override
    public Deed deed() {
        return deed;
    }

    @Override
    public int need() {
        return need;
    }

    @Override
    public Stat art() {
        return art;
    }

    /**
     * How a Hollow fell to a member: all a duty may ask of it, at the moment it falls. Only what the member itself dealt
     * comes here ({@link Orders#felled}). A Hollow that dies of a fall it was pushed into or withers under a soul's reiatsu
     * has nobody's blow for its last, and is nobody's. None burns: no fire harms a Hollow.
     *
     * @param blow  the last blow
     * @param night whether it is night in the Hollow's world
     * @param now   its world's time
     */
    public record Fall(Player member, Hollow hollow, DamageSource blow, boolean night, long now) {
        /** A blow of the bare hand: an art's harm comes from no hand, even one that strikes as its wielder does. */
        private boolean byHand() {
            return HollowLogic.swung(blow) && member.getMainHandItem().isEmpty();
        }

        /** Whether the member stands at the Hollow's back, wherever the blow itself came from. */
        private boolean fromBehind() {
            return Crests.Side.of(hollow, member.position()) == Crests.Side.BACK;
        }

        private boolean unhurt() {
            return ZanpakutoLogic.untouched(SoulLogic.get(member), now);
        }

        private boolean byBlade() {
            return HollowLogic.byBlade(blow);
        }

        /** Whether the sword in hand is sealed, or has no seal and is not in its Bankai either. */
        private boolean sealed() {
            ZanpakutoBlade blade = ZanpakutoItem.blade(member.getMainHandItem());
            return !blade.released() || blade.constant() && blade.stage() == ZanpakutoStage.SHIKAI;
        }

        /** Whether somebody else stands near the Hollow. The soul that its own end may just have set free does not count. */
        private boolean guards() {
            return !hollow.level().getEntitiesOfClass(LivingEntity.class, hollow.getBoundingBox().inflate(GUARDED),
                    near -> near != member && near.isAlive() && near.closerThan(hollow, GUARDED)
                            && (near instanceof AbstractVillager || near instanceof PlusSpirit plus && !plus.isDeparting()
                            || near instanceof Player player && !player.isSpectator())).isEmpty();
        }
    }
}
