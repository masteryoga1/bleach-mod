package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Starrk's pack, released: he throws up both hands, light runs out of his coat's fur and his cartridge belts, and {@link
 * PackWolf wolves} of it run at those who struck him, as many however many those are. He stands there, his hands empty, till
 * the last is gone or 10 seconds are over, and draws ({@link Starrk#handsEmpty}). What ends every wind-up ends this and them.
 */
public final class PackGoal extends WindUpGoal {
    /** In ticks: how long he calls, and how long they may run; in blocks: how far off a foe may be, and they start. */
    static final int TELL = 30, LASTS = 200;
    private static final double REACH = 24.0, ABOUT = 1.5;

    private final Starrk his;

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
        sends(his, 0); // None sent before goes on in it.
        his.calls();
    }

    /** Nor does it go on after a hold so short that he still draws. */
    @Override
    public boolean canContinueToUse() {
        return his.calling() && super.canContinueToUse();
    }

    @Override
    protected void winds(int ticks) {
        light(his, (double) ticks / TELL);
    }

    /** The light, with so much of the tell done: from his collar down past his belts, and out to where they will start. */
    static void light(Starrk his, double done) {
        if (done < 1.0) {
            his.motes((ServerLevel) his.level(), his.position().add(0.0, 1.5 - 1.2 * done, 0.0), 8, 0.2 + 0.6 * done);
        }
    }

    @Override
    protected void loose(Vec3 way) {
        his.setAct(Starrk.SPREADS);
        his.once("empty");
        sends(his, BleachConfig.get(BleachConfig.STARRK_WOLVES));
    }

    /** Sends so many at those who struck him, in place of any he has out. */
    static void sends(Starrk his, int wolves) {
        his.pack.forEach(PackWolf::discard);
        List<LivingEntity> foes = his.foes();
        int souls = foes.size(), all = souls == 0 ? 0 : wolves;
        // Spread evenly round him as they start, and each soul's own round it, however many it has.
        his.pack = IntStream.range(0, all).mapToObj(wolf -> PackWolf.send(his, foes.get(wolf % souls).getId(),
                Vec3.directionFromRotation(0.0F, 360.0F * wolf / all).scale(ABOUT)).from(360.0F * (wolf % souls) / all
                + 360.0F * (wolf / souls) / ((all - 1 - wolf % souls) / souls + 1))).toList();
    }

    @Override
    protected boolean goesOn(int ticks) {
        return ticks < LASTS && his.pack.stream().anyMatch(PackWolf::isAlive);
    }
}
