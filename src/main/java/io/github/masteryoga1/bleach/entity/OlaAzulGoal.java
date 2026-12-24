package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Harribel's Ola Azul, once her blade is lit: she draws it back and throws its light at a foe some way off or steeply over
 * her, or raises it and cuts about her at a near one. Which, and where the bolt goes, is settled as she begins, so the way
 * out is to step aside, or back. Then she stands, the blade empty. Public for the tests.
 */
public final class OlaAzulGoal extends WindUpGoal {
    /** The nearest and the furthest a foe stands for the bolt, as far as a {@link Dart} flies; and the ticks she is spent. */
    private static final int NEAR = 5, FAR = 24, SPENT_TICKS = 22;
    private final Harribel her;
    /** Where the bolt goes, the middle of her foe as she began; or null for the cut. */
    @Nullable
    private Vec3 aim;

    OlaAzulGoal(Harribel her) {
        super(her, BleachConfig.HARRIBEL_OLA_AZUL_SECONDS, BleachConfig.HARRIBEL_OLA_AZUL_WIND_UP_TICKS);
        this.her = her;
    }

    /** Whether this foe is so steeply over her, or under her, that her level cut would pass it by, however near it is. */
    private boolean steep(LivingEntity foe) {
        Vec3 off = foe.getBoundingBox().getCenter().subtract(AaronieroArts.chest(her));
        return Math.abs(off.y) > 3.0 * off.horizontalDistance();
    }

    /** Sealed, her hollow lit. Not at one too near for the bolt and past the cut's reach: she walks in on it first. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        double off = her.distanceTo(target);
        return !her.isReleased() && her.act() == Harribel.LIT
                && (off < HarribelArts.REACH || off <= FAR && (off >= NEAR || steep(target)));
    }

    @Override
    protected void begins() {
        LivingEntity foe = her.getTarget();
        aim = foe == null || her.distanceTo(foe) < NEAR && !steep(foe) ? null : foe.getBoundingBox().getCenter();
        her.setAct(aim == null ? Harribel.RAISED : Harribel.DRAWN);
        SpiritSenses.play(her, ModSounds.HARRIBEL_OLA_AZUL.get(), her.getSoundSource(), 1.0F, 1.0F, false);
    }

    /** Spent, she is held as her wind-up held her, and ended as it is. */
    @Override
    protected boolean goesOn(int ticks) {
        return her.act() == Harribel.SPENT && ticks < SPENT_TICKS - 1;
    }

    /** Spent before it strikes: if she spares whom the cut meets, all she is at ends there. */
    @Override
    protected void loose(Vec3 way) {
        her.setAct(Harribel.SPENT);
        if (aim == null) {
            HarribelArts.cut(her, way);
        } else {
            HarribelArts.bolt(her, aim);
        }
    }
}
