package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Harribel's Hirviendo: once three pools of hers lie and a soul is near one, she points the great blade down and they all
 * boil, then burst at once under whoever still stands in one. One that a drop lays meanwhile lies on, as it gave no
 * warning; one whose time runs out meanwhile is gone. Bound arms or a Negación end it, and the pools lie on, still again;
 * her fall takes them. No blow ends it, nor a Bakudō that holds her where she stands. Public for the tests.
 */
public final class HirviendoGoal extends WindUpGoal {
    /** How many pools lie, at the least, as she begins; and how near the middle of one a soul then is, in blocks. */
    private static final int POOLS = 3;
    private static final double NEAR = 2.5;
    private final Harribel her;

    HirviendoGoal(Harribel her) {
        super(her, BleachConfig.HARRIBEL_HIRVIENDO_SECONDS, BleachConfig.HARRIBEL_HIRVIENDO_WIND_UP_TICKS);
        this.her = her;
    }

    /** For any soul she may strike, not her foe alone. Only released does she leave a pool. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        List<TiburonWater> lying = TiburonWater.of(her);
        return lying.size() >= POOLS && lying.stream().anyMatch(water -> !SpiritProjectiles.creaturesIn(her.level(),
                water.getBoundingBox().inflate(NEAR), soul -> water.distanceTo(soul) <= NEAR
                        && CeroBeam.mayStrike(her, soul)).isEmpty());
    }

    @Override
    protected void begins() {
        her.setAct(Harribel.POINT_DOWN);
        for (TiburonWater water : TiburonWater.of(her)) {
            water.boil();
            SpiritSenses.play(water, ModSounds.HARRIBEL_HIRVIENDO.get(), her.getSoundSource(), 0.6F, 1.0F, false);
        }
    }

    /** The frame has dropped her pose before this, but a pool lies still again only on its own tick, so all still boil. */
    @Override
    protected void loose(Vec3 way) {
        HarribelArts.burst(her);
    }
}
