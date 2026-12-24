package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Harribel's Cascada, released: she holds the great blade straight up while water climbs it, seen over any stone of her
 * court, then it falls, a wall that goes out before her ({@link TiburonWater#passes}). Its way is locked as it begins to
 * climb, so that a soul at a walk has time to pass behind her, as well as to reach a stone. Where her foe stood as it fell it
 * leaves three pools. Bound arms, a Negación or her fall end it where it is, its pools unlaid. Public for the tests.
 */
public final class CascadaGoal extends WindUpGoal {
    /** The ticks of her release she keeps it back for; how near a foe is as she begins; and the ticks from roar to roar. */
    private static final int FIRST = 160, REACH = 24, ROARS = 9;
    private final Harribel her;
    private TiburonWater water;
    /** How far out its pools are still to lie, as her foe stood: once they do, or with no foe, further than it comes. */
    private double pools;

    CascadaGoal(Harribel her) {
        super(her, BleachConfig.HARRIBEL_CASCADA_SECONDS, BleachConfig.HARRIBEL_CASCADA_WIND_UP_TICKS);
        this.her = her;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return BleachConfig.get(BleachConfig.HARRIBEL_CASCADA_SECONDS) > 0 && her.isReleased()
                && her.tickCount - her.releasedAt >= FIRST && her.distanceTo(target) <= REACH;
    }

    /** The frame counts this tick as the wind-up's first, so it falls one sooner than the wind-up is long. */
    @Override
    protected void begins() {
        her.setAct(Harribel.OVERHEAD);
        water = TiburonWater.pour(her, her.position(), TiburonWater.FALLS, her.getYRot(),
                BleachConfig.get(BleachConfig.HARRIBEL_CASCADA_WIND_UP_TICKS) - 1);
    }

    @Override
    protected void winds(int ticks) {
        if (ticks % ROARS == 0 && her.act() == Harribel.OVERHEAD) {
            SpiritSenses.play(her, ModSounds.HARRIBEL_CASCADA.get(), her.getSoundSource(), 1.0F + ticks * 0.02F,
                    0.6F + ticks * 0.01F, false);
        }
    }

    /** The frame has dropped her pose before this: she holds the blade down while the wall goes out. */
    @Override
    protected void loose(Vec3 way) {
        her.setAct(Harribel.FALLING);
        LivingEntity foe = her.getTarget();
        pools = foe == null ? REACH : foe.position().subtract(water.position()).horizontalDistance();
        SpiritSenses.play(her, ModSounds.HARRIBEL_CASCADA_FALLS.get(), her.getSoundSource(), 2.0F, 1.0F, false);
        follows(0, way);
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < TiburonWater.FALL_TICKS;
    }

    @Override
    protected void follows(int ticks, Vec3 way) {
        HarribelArts.wash(her, water, ticks);
        if (her.act() != Harribel.FALLING || TiburonWater.front(ticks) < pools) { // Up, if she has just spared one it met.
            return;
        }
        for (int side = -1; side <= 1; side++) {
            Vec3 at = water.position().add(water.way(side * 30.0F).scale(pools)).add(0.0, 1.0, 0.0);
            if (water.open(at) == Double.MAX_VALUE) {
                TiburonWater.lie(her, at);
            }
        }
        pools = REACH;
    }
}
