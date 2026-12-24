package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Starrk's pack, released: he throws up both hands, light runs out of his coat's fur and his cartridge belts, and {@link
 * PackWolf wolves} of it run at those who struck him, as many however many those are. He stands with his arms wide, struck as
 * ever, till the last is gone or 10 seconds are over. What ends every wind-up ends this and them ({@link Starrk#calling}).
 */
public final class PackGoal extends WindUpGoal {
    /** In ticks: how long he calls, and how long they may run; in blocks: how far off a foe may be, and they start. */
    private static final int TELL = 30, LASTS = 200;
    private static final double REACH = 24.0, ABOUT = 1.5;

    private final Starrk his;
    private List<PackWolf> wolves = List.of();

    PackGoal(Starrk his) {
        super(his, BleachConfig.STARRK_PACK_SECONDS, () -> TELL);
        this.his = his;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return BleachConfig.get(BleachConfig.STARRK_PACK_SECONDS) > 0 && his.isReleased() && his.distanceTo(target) < REACH;
    }

    @Override
    protected void begins() {
        wolves.forEach(PackWolf::discard); // Where one call follows on another at once, none of the last's goes on in it.
        his.calls();
    }

    /** The light, from his collar down past his belts, and out to where they will start. */
    @Override
    protected void winds(int ticks) {
        if (ticks < TELL) {
            his.motes((ServerLevel) his.level(), his.position().add(0.0, 1.5 - 0.04 * ticks, 0.0), 8, 0.2 + 0.02 * ticks);
        }
    }

    @Override
    protected void loose(Vec3 way) {
        his.setAct(Starrk.SPREADS);
        List<LivingEntity> foes = his.foes();
        int all = foes.isEmpty() ? 0 : BleachConfig.get(BleachConfig.STARRK_WOLVES);
        wolves = IntStream.range(0, all).mapToObj(wolf -> PackWolf.send(his, foes.get(wolf % foes.size()).getId(),
                Vec3.directionFromRotation(0.0F, 360.0F * wolf / all).scale(ABOUT))).toList();
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < LASTS && wolves.stream().anyMatch(PackWolf::isAlive);
    }
}
