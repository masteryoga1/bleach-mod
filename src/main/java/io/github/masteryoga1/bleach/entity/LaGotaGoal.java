package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Harribel's La Gota, released: water gathers at the point of her blade, drawn back, then three drops fly, each at where a
 * soul stands as it leaves. So whoever keeps walking across or away takes none, unless some 5 blocks off or less, too near;
 * whoever walks at her does. Bound arms, a Negación or her fall end it: no more leave, and one in the air flies on.
 */
public final class LaGotaGoal extends WindUpGoal {
    /** The nearest a foe is as she begins, and the furthest any is; the ticks from a drop to the next, and to the last. */
    private static final int NEAR = 3, FAR = 24, APART = 10, LAST = 20;
    private final Harribel her;

    LaGotaGoal(Harribel her) {
        super(her, BleachConfig.HARRIBEL_GOTA_SECONDS, BleachConfig.HARRIBEL_GOTA_WIND_UP_TICKS);
        this.her = her;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return her.isReleased() && her.distanceTo(target) >= NEAR && her.distanceTo(target) <= FAR;
    }

    @Override
    protected void begins() {
        her.setAct(Harribel.GOTA);
        SpiritSenses.play(her, ModSounds.HARRIBEL_LA_GOTA.get(), her.getSoundSource(), 1.0F, 1.0F, false);
    }

    @Override
    protected void winds(int ticks) {
        HarribelArts.gather(her);
    }

    /** The frame has put the blade down before this: it is drawn back again for the drops to come. */
    @Override
    protected void loose(Vec3 way) {
        her.setAct(Harribel.GOTA);
        follows(0, way);
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < LAST;
    }

    /** The drops go in turn to those she may strike and sees, the nearest first, and round again; to nobody if none is. */
    @Override
    protected void follows(int ticks, Vec3 way) {
        if (ticks % APART != 0) {
            return;
        }
        List<LivingEntity> souls = SpiritProjectiles.creaturesIn(her.level(), her.getBoundingBox().inflate(FAR),
                soul -> her.distanceTo(soul) <= FAR && CeroBeam.mayStrike(her, soul) && her.hasLineOfSight(soul));
        souls.sort(Comparator.comparingDouble(her::distanceToSqr));
        if (!souls.isEmpty()) {
            LivingEntity soul = souls.get(ticks / APART % souls.size());
            relock(soul.position().subtract(her.position()));
            HarribelArts.drop(her, soul);
        }
    }
}
