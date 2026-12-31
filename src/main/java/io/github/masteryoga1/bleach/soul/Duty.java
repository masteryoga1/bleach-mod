package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.PlusSpirit;
import io.github.masteryoga1.bleach.entity.ShinigamiNpc;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.soul.Orders.Deed;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoBlade;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import java.util.Comparator;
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
 * our notes, at second hand, in canon the First leads, the Second is tied to the Stealth Force, the Fourth heals, the Ninth
 * guards Seireitei, the Eleventh fights by the sword alone and the Twelfth does research; the deeds asked here are the
 * mod's own, and so are the other seven duties.
 */
public enum Duty implements Orders.Task {
    /** The Captain-Commander's word carried to two other halls. It trains whichever art its member is weakest in. */
    FIRST(Division.FIRST, Deed.SPOKEN, 2, null),
    /** With the bare hand, or by any blow at all from behind. */
    SECOND(Division.SECOND, 3, Stat.HAKUDA, fall -> fall.byHand() || fall.fromBehind()),
    THIRD(Division.THIRD, 3, Stat.ZANJUTSU, Fall::unhurt),
    /** Two of them are a heart. */
    FOURTH(Division.FOURTH, Deed.MENDED, 40, Stat.KIDO),
    FIFTH(Division.FIFTH, 3, Stat.KIDO, fall -> fall.blow().is(KidoEvents.HADO)),
    /** After a proud house, which does not draw for little. */
    SIXTH(Division.SIXTH, 3, Stat.ZANJUTSU, fall -> fall.byBlade() && fall.sealed()),
    SEVENTH(Division.SEVENTH, 3, Stat.HAKUDA, Fall::guards),
    /** One sitting of {@link JinzenLogic#REST_TICKS}, after a captain who takes his ease. */
    EIGHTH(Division.EIGHTH, Deed.RESTED, 1, Stat.ZANJUTSU),
    /** The rounds are a long way to walk, so they train the step. */
    NINTH(Division.NINTH, Deed.GATE, 4, Stat.HOHO),
    TENTH(Division.TENTH, 3, Stat.ZANJUTSU, fall -> fall.night() && fall.hollow().level().dimension() == Level.OVERWORLD),
    /** The blade's own blow, sealed or released, but none of its arts. */
    ELEVENTH(Division.ELEVENTH, 4, Stat.ZANJUTSU, Fall::byBlade),
    /** Masks for the laboratory. What becomes of the Hollow is nothing to it. */
    TWELFTH(Division.TWELFTH, Deed.CRACKED, 3, Stat.KIDO),
    THIRTEENTH(Division.THIRTEENTH, Deed.SENT_ON, 4, Stat.HOHO);

    /** How near a Hollow somebody must stand, as it falls, to have been guarded from it. */
    private static final double GUARDED = 16.0;

    private final Division division;
    private final Deed deed;
    private final int need;
    /** Null for whichever art the member is weakest in. */
    @Nullable
    private final Stat art;
    private final Predicate<Fall> counts;

    Duty(Division division, int need, Stat art, Predicate<Fall> counts) {
        this(division, Deed.FELLED, need, art, counts);
    }

    /** One that no Hollow's fall is a deed for, however it fell. */
    Duty(Division division, Deed deed, int need, @Nullable Stat art) {
        this(division, deed, need, art, fall -> false);
    }

    Duty(Division division, Deed deed, int need, @Nullable Stat art, Predicate<Fall> counts) {
        this.division = division;
        this.deed = deed;
        this.need = need;
        this.art = art;
        this.counts = counts;
    }

    /** This division's duty: each has one. Null for no division. */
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

    /** For a duty with none of its own, the lowest, by level and then by xp, of the four arts the Academy examines. */
    @Override
    public Stat art(SoulData data) {
        return art != null ? art : ShinigamiNpc.EXAMINED_ARTS.stream()
                .min(Comparator.<Stat>comparingInt(data::level).thenComparingInt(data::xp)).orElseThrow();
    }

    /**
     * How a Hollow fell to a member: all a duty or a {@link Mission} may ask of it, at the moment it falls. For a duty only
     * what the member itself dealt comes here ({@link Orders#felled}), for a mission what it helped with too. A Hollow that
     * dies of a fall it was pushed into or withers under a soul's reiatsu has nobody's blow for its last, and is nobody's.
     * None burns: no fire harms a Hollow.
     *
     * @param blow  the last blow; for a duty always one, for a mission null where a Menos got away some time after it
     * @param night whether it is night in the Hollow's world
     * @param now   its world's time
     */
    public record Fall(Player member, Hollow hollow, @Nullable DamageSource blow, boolean night, long now) {
        SoulData soul() {
            return SoulLogic.get(member);
        }

        /** Whether the last blow was its own, and not that of another it helped. */
        boolean own() {
            return blow != null && blow.getEntity() == member;
        }

        /** A blow of the bare hand: an art's harm comes from no hand, even one that strikes as its wielder does. */
        private boolean byHand() {
            return HollowLogic.swung(blow) && member.getMainHandItem().isEmpty();
        }

        /** Whether the member stands at the Hollow's back, wherever the blow itself came from. */
        private boolean fromBehind() {
            return Crests.Side.of(hollow, member.position()) == Crests.Side.BACK;
        }

        boolean unhurt() {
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
        boolean guards() {
            return !hollow.level().getEntitiesOfClass(LivingEntity.class, hollow.getBoundingBox().inflate(GUARDED),
                    near -> near != member && near.isAlive() && near.closerThan(hollow, GUARDED)
                            && (near instanceof AbstractVillager || near instanceof Citizen || near instanceof TownFolk || near instanceof PlusSpirit plus && !plus.isDeparting()
                            || near instanceof Player player && !player.isSpectator())).isEmpty();
        }
    }
}
