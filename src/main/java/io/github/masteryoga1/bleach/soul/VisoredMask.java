package io.github.masteryoga1.bleach.soul;

import com.mojang.serialization.Codec;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * The shapes a Visored's Hollow mask takes: canon gives each of its Visored one of their own, and these are the nine.
 * A soul's is settled the first time its Hollow's mask forms, half or whole ({@link VisoredEvents#settleMask}), and kept
 * from then on ({@link ShinigamiProgress.Visored#maskShape}). It comes from how the soul fights ({@link #of}) and is a
 * look alone: every mask gives the same.
 *
 * <p>The place in this list travels to other players ({@link #lookBits}), so a new shape goes at its end.
 */
public enum VisoredMask implements StringRepresentable {
    /** Ichigo's: a skull with red stripes over the left eye. It is Zangetsu's wielder's, and no other soul's. */
    STRIPED("striped", null),
    /** Shinji's: a pharaoh's face, with a striped hood down the neck. */
    PHARAOH("pharaoh", Stat.ZANJUTSU),
    /** Lisa's: a lozenge with an opening like a cross. */
    LOZENGE("lozenge", Stat.ZANJUTSU),
    /** Kensei's: a flat face guard with six slits, held on by three bands a side. */
    GUARD("guard", Stat.HAKUDA),
    /** Mashiro's: a hornet's head. */
    HORNET("hornet", Stat.HAKUDA),
    /** Hiyori's: a skull with one horn on the brow, and a row of lozenges over the eyes. */
    HORNED("horned", Stat.HOHO),
    /** Hachigen's: a demon's face with round eyes, tusks and a crown of spikes. */
    DEMON("demon", Stat.KIDO),
    /** Rose's: a plague doctor's beak. */
    BEAKED("beaked", Stat.KIDO),
    /** Love's: an oni with two horns. */
    ONI("oni", Stat.REIATSU_CONTROL);

    public static final Codec<VisoredMask> CODEC = StringRepresentable.fromEnum(VisoredMask::values);

    private static final VisoredMask[] BY_LOOK = values();

    private final String name;
    @Nullable
    private final Stat stat;

    VisoredMask(String name, @Nullable Stat stat) {
        this.name = name;
        this.stat = stat;
    }

    /** The skill whose masters wear it, as the one Visored in canon who does is best known for; null for Zangetsu's. */
    @Nullable
    public Stat stat() {
        return stat;
    }

    public Component displayName() {
        return Component.translatable("mask.bleach." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /**
     * The shape this soul's mask takes: Zangetsu's own once it knows that name, or else one of its best skill's, of which
     * its id picks where there are two. The best is the highest level, and of those the nearest to the next; its id picks
     * between skills that are level in both.
     */
    public static VisoredMask of(SoulData data, UUID id) {
        ZanpakutoBond bond = data.zanpakuto();
        if (bond.named() && bond.spirit().filter(ZanpakutoSpirits.ZANGETSU.location()::equals).isPresent()) {
            return STRIPED;
        }
        Stat[] stats = Stat.values();
        int own = Math.floorMod(id.hashCode(), stats.length * BY_LOOK.length);
        Stat best = stats[own % stats.length];
        for (int next = 1; next < stats.length; next++) {
            Stat stat = stats[(own + next) % stats.length];
            int ahead = Integer.compare(data.level(stat), data.level(best));
            if (ahead > 0 || ahead == 0 && data.xp(stat) > data.xp(best)) {
                best = stat;
            }
        }
        List<VisoredMask> shapes = new ArrayList<>();
        for (VisoredMask mask : BY_LOOK) {
            if (mask.stat == best) {
                shapes.add(mask);
            }
        }
        return shapes.get(own / stats.length % shapes.size());
    }

    /** This shape in the hollowLook bits. */
    public int lookBits() {
        return ordinal() << HollowPlayerLogic.LOOK_SHAPE_SHIFT;
    }

    /** The shape back out of a hollowLook value: the striped skull for none. */
    public static VisoredMask inLook(int hollowLook) {
        int place = (hollowLook & HollowPlayerLogic.LOOK_SHAPE_MASK) >>> HollowPlayerLogic.LOOK_SHAPE_SHIFT;
        return place < BY_LOOK.length ? BY_LOOK[place] : STRIPED;
    }
}
