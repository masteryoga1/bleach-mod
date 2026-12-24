package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Nnoitra's throw of his great blade on its chain ({@link ThrownCrescent}), sealed, at a foe off beyond his blows. Until it
 * is home this goes on, so he stands hauling along its line, open on every other side. Public for the tests.
 */
public final class CrescentGoal extends WindUpGoal {
    /** How far off a foe may stand, in blocks across the ground, which the blade reaches; and how far over or under him. */
    private static final double NEAR = 5.0, FAR = 14.0, LEVEL = 1.0;
    /** The most ticks he hauls, one over its whole way: for a blade left where nothing ticks, or killed by a command. */
    private static final int MOST = 45;
    private final Nnoitra nnoitra;

    CrescentGoal(Nnoitra nnoitra) {
        super(nnoitra, BleachConfig.NNOITRA_THROW_SECONDS, BleachConfig.NNOITRA_THROW_WIND_UP_TICKS);
        this.nnoitra = nnoitra;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        double off = NnoitraArts.off(nnoitra, target);
        return BleachConfig.get(BleachConfig.NNOITRA_THROW_SECONDS) > 0 && !nnoitra.isReleased() && off >= NEAR && off <= FAR
                && Math.abs(target.getY() - nnoitra.getY()) <= LEVEL && nnoitra.onHisGround(target);
    }

    @Override
    protected void begins() {
        nnoitra.setWinds(Nnoitra.THROW);
        SpiritSenses.play(nnoitra, ModSounds.NNOITRA_CHAIN.get(), nnoitra.getSoundSource(), 1.0F, 0.5F, false);
    }

    @Override
    protected void loose(Vec3 way) {
        ThrownCrescent.launch(nnoitra, way);
        SpiritSenses.play(nnoitra, ModSounds.NNOITRA_CHAIN.get(), nnoitra.getSoundSource(), 1.5F, 0.6F, false);
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < MOST;
    }
}
