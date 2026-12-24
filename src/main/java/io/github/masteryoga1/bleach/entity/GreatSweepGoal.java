package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Nnoitra's great sweep, whatever his form: his blade raised in one hand, gold motes low over the floor showing where it
 * will pass, and none within the ring it leaves clear ({@link NnoitraArts#sweep}). Public for the tests.
 */
public final class GreatSweepGoal extends WindUpGoal {
    private final Nnoitra nnoitra;

    GreatSweepGoal(Nnoitra nnoitra) {
        super(nnoitra, BleachConfig.NNOITRA_SWEEP_SECONDS, BleachConfig.NNOITRA_SWEEP_WIND_UP_TICKS);
        this.nnoitra = nnoitra;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return NnoitraArts.off(nnoitra, target) > NnoitraArts.CLEAR && nnoitra.distanceTo(target) <= NnoitraArts.WITHIN;
    }

    @Override
    protected void begins() {
        nnoitra.setWinds(Nnoitra.SWEEP);
        SpiritSenses.play(nnoitra, ModSounds.NNOITRA_SWEEP.get(), nnoitra.getSoundSource(), 1.0F, 1.0F, false);
    }

    @Override
    protected void winds(int ticks) {
        if (ticks % 4 == 0 && nnoitra.level() instanceof ServerLevel server) {
            NnoitraArts.trace(server, nnoitra, Vec3.directionFromRotation(0.0F, nnoitra.getYRot()), 0.3, NnoitraArts.MOTE);
        }
    }

    @Override
    protected void loose(Vec3 way) {
        NnoitraArts.sweep(nnoitra, way);
    }
}
