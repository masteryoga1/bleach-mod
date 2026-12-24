package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Nnoitra's four scythes, released alone: every arm raised, gold motes low over the floor showing the quarter circle on each
 * side of his front, then a stroke for each {@link Nnoitra.Arm} in turn ({@link NnoitraArts#stroke}). It outlasts the pause
 * between two arts, so its waits count from its end. Public for the tests.
 */
public final class ScythesGoal extends WindUpGoal {
    /**
     * The ticks from one stroke to the next: the game's own pause after a blow, while the struck creature's {@code
     * invulnerableTime}, set to 20 and one less on each tick of its own, is over 10. By the next stroke it has ticked 10
     * times, whether it ticks before him or after, so that one lands whole.
     */
    private static final int APART = 10;
    private static final Nnoitra.Arm[] ARMS = Nnoitra.Arm.values();
    private final Nnoitra nnoitra;

    ScythesGoal(Nnoitra nnoitra) {
        super(nnoitra, BleachConfig.NNOITRA_SCYTHES_SECONDS, BleachConfig.NNOITRA_SCYTHES_WIND_UP_TICKS);
        this.nnoitra = nnoitra;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return BleachConfig.get(BleachConfig.NNOITRA_SCYTHES_SECONDS) > 0 && nnoitra.isReleased()
                && nnoitra.distanceTo(target) <= NnoitraArts.STROKE_REACH;
    }

    @Override
    protected void begins() {
        nnoitra.setWinds(Nnoitra.SCYTHES);
        SpiritSenses.play(nnoitra, ModSounds.NNOITRA_SCYTHES.get(), nnoitra.getSoundSource(), 1.0F, 0.5F, false);
    }

    @Override
    protected void winds(int ticks) {
        if (ticks % 4 == 0 && nnoitra.raises(ARMS[0]) && nnoitra.level() instanceof ServerLevel server) {
            Vec3 way = Vec3.directionFromRotation(0.0F, nnoitra.getYRot());
            NnoitraArts.traceStroke(server, nnoitra, false, way, 0.3, NnoitraArts.MOTE);
            NnoitraArts.traceStroke(server, nnoitra, true, way, 0.3, NnoitraArts.MOTE);
        }
    }

    @Override
    protected void loose(Vec3 way) {
        stroke(0, way);
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < APART * (ARMS.length - 1);
    }

    @Override
    protected void follows(int ticks, Vec3 way) {
        if (ticks % APART == 0) {
            stroke(ticks / APART, way);
        }
    }

    /** Brings this one of his arms down: with the last none is up, and he winds up no more. */
    private void stroke(int arm, Vec3 way) {
        nnoitra.setWinds(arm + 1 < ARMS.length ? (byte) (Nnoitra.SCYTHES + arm + 1) : Nnoitra.NOTHING);
        NnoitraArts.stroke(nnoitra, ARMS[arm], way);
    }

    @Override
    public void stop() {
        super.stop();
        rests();
    }
}
