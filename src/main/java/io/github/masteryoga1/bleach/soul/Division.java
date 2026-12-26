package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;

/**
 * The thirteen divisions of the Gotei 13, in order. A command takes one by its number or by its id ("sixth"), and a soul's
 * record saves the number. The three others that fly a banner are none of the thirteen, and nobody holds a seat in them.
 */
public enum Division implements StringRepresentable {
    FIRST, SECOND, THIRD, FOURTH, FIFTH, SIXTH, SEVENTH, EIGHTH, NINTH, TENTH, ELEVENTH, TWELFTH, THIRTEENTH;

    /** In every compound's template, before its turn: on the path, two steps in from under the gate's roof. */
    private static final BlockPos YARD = new BlockPos(16, 1, 4);

    /** The division of this number, 1 to 13, or null for any other. */
    @Nullable
    public static Division of(int number) {
        return number >= 1 && number <= values().length ? values()[number - 1] : null;
    }

    /** The division this names by id or by number, or null. */
    @Nullable
    public static Division named(String name) {
        for (Division division : values()) {
            if (division.getSerializedName().equalsIgnoreCase(name) || Integer.toString(division.number()).equals(name)) {
                return division;
            }
        }
        return null;
    }

    public int number() {
        return ordinal() + 1;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its name, "Sixth Division": the one its banner bears. */
    public Component displayName() {
        return Component.translatable("block.bleach.division_banner." + getSerializedName());
    }

    /**
     * Whether canon leaves this post empty in the war with the Arrancar, the moment the mod is set in. By our notes, which
     * have it at second hand, Aizen and two more captains have left theirs, and nobody has followed the Thirteenth's dead
     * lieutenant.
     */
    public boolean vacant(int seat) {
        return seat == ShinigamiProgress.Gotei.CAPTAIN ? this == THIRD || this == FIFTH || this == NINTH : this == THIRTEENTH;
    }

    /** Canon's own holder of this post at that moment, by the same notes, or null where canon leaves it empty. */
    @Nullable
    public Component holder(int seat) {
        return vacant(seat) ? null
                : Component.translatable("rank.bleach.gotei.holder." + getSerializedName() + "." + seat);
    }

    /** Where it lives: its barracks, in Seireitei's own plan. */
    public SeireiteiPlan.Site site() {
        return SeireiteiPlan.sites("barracks").get(ordinal());
    }

    /** The spot in its yard, just inside the gate, where a member's Senkaimon home comes out ({@link Gotei#home}). */
    public Vec3 yard() {
        SeireiteiPlan.Site site = site();
        return Vec3.atBottomCenterOf(new BlockPos(site.x(), SeireiteiPlan.PLATEAU_Y, site.z())
                .offset(YARD.rotate(site.rotation())));
    }
}
