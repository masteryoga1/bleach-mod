package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.IceDragon;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sennen Hyōrō, the first art of Daiguren Hyōrinmaru: pillars of ice gather in a ring about the creature its wielder looks
 * at, close in on it, and after two and a half seconds shut on all inside, who are held in the ice for seconds. They follow
 * it no faster than a walk, so it is for whom something keeps there, or his rime has slowed. On whom the ice cannot hold it
 * lays two coats, and in the Nether it does neither.
 */
final class SennenHyoro implements BankaiArt, BankaiArts.Shut {
    static final SennenHyoro ART = new SennenHyoro();
    /** Ticks until they shut, and how far off he can call them, in blocks. */
    static final int GATHERS = 50;
    static final double REACH = 16.0;
    /** The room they leave at the body's sides, and how much further out they rise. */
    private static final double ROOM = 2.5, RISE = 2.5, LOST = 40.0;
    private static final int PILLARS = 8, EVERY = 5, STANDS = 20, ICE = 0xBFE6F5;
    private static final String HOLD = "sennen_hyoro";

    private SennenHyoro() {
    }

    @Override
    public String id() {
        return "sennen_hyoro";
    }

    @Override
    public double cost() {
        return 0.2;
    }

    @Override
    public int waitSeconds() {
        return 25;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity on = BankaiArts.lookedAt(wielder, REACH);
        data.cast = new BankaiArts.Closing(this, on.getBoundingBox().getCenter(), BankaiArts.about(on, ROOM), on, LOST,
                now + GATHERS);
        BankaiForms.keep(wielder, data);
        SpiritSenses.play(wielder, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.5F, 0.5F, false);
    }

    @Override
    public double follows() {
        return 0.15;
    }

    /** They stand upright this far out, for these ticks. */
    private static void stand(ServerLevel level, Vec3 at, double out, int ticks) {
        for (int which = 0; which < PILLARS; which++) {
            Vec3 foot = at.add(Vec3.directionFromRotation(0.0F, which * 360.0F / PILLARS).scale(out)).add(0.0, -1.5, 0.0);
            CeroBeam.trace(level, null, new CeroBeam.Shot(foot, foot.add(0.0, 5.0, 0.0), false, false, List.of(), 0), 0.35F,
                    ICE, ticks);
        }
    }

    @Override
    public void gather(ServerLevel level, Vec3 at, double radius, long left) {
        if (left % EVERY == 0) {
            stand(level, at, radius + RISE * left / GATHERS, EVERY + 1);
            SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 12, radius * 0.6, 0.8, radius * 0.6, 0.0);
        }
    }

    /** From under their feet, so no shield is in the way of what comes from everywhere. */
    @Override
    public void close(ServerLevel level, Player wielder, SoulData data, Vec3 at, double radius, List<LivingEntity> in) {
        stand(level, at, 0.4 * radius, STANDS);
        SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 80, radius * 0.4, 1.2, radius * 0.4, 0.05);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0F, 0.5F, false);
        float harm = Hyorinmaru.harmOf(wielder, data, BleachConfig.get(BleachConfig.BANKAI_SENNEN_HYORO_SHARE));
        for (LivingEntity each : in) {
            if (BankaiArts.strike(level, wielder, each, IceDragon.KIND, each.position(), harm) && each.isAlive()
                    && !RimeEffect.inTheHeat(each) && !SpiritArts.hold(wielder, each, HOLD,
                    BleachConfig.get(BleachConfig.BANKAI_SENNEN_HYORO_HOLD_SECONDS), ICE)) {
                RimeEffect.lay(each, 2, wielder);
            }
        }
    }
}
