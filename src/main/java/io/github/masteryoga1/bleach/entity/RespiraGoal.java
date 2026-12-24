package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Baraggan's Respira, released only: he draws breath, arms spread, violet dust between his ribs and a rattle that rises, and
 * lets it out before his feet, to creep after the one he then hunts ({@link Respira}). Public for the tests.
 */
public final class RespiraGoal extends WindUpGoal {
    private final Baraggan his;

    RespiraGoal(Baraggan his) {
        super(his, BleachConfig.BARAGGAN_RESPIRA_SECONDS, BleachConfig.BARAGGAN_RESPIRA_WIND_UP_TICKS);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return his.isReleased() && his.distanceTo(target) <= 20.0;
    }

    @Override
    protected void begins() {
        his.setAct(Baraggan.DRAWS, his.getYRot());
    }

    @Override
    protected void winds(int ticks) {
        if (ticks % 10 == 0) {
            SpiritSenses.play(his, ModSounds.BARAGGAN_RATTLE.get(), his.getSoundSource(), 1.5F, 0.8F + ticks * 0.02F, false);
        }
        SpiritSenses.particles((ServerLevel) his.level(), Respira.HEAD, his.getX(), his.getY(0.65), his.getZ(), 1,
                0.3, 0.2, 0.3, 0.0);
    }

    @Override
    protected void loose(Vec3 way) {
        his.breath.goesOut(his.getTarget(), his.getYRot());
    }
}
