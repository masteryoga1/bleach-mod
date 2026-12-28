package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.ZabimaruLash;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Higa Zekkō, the first art of Hihiō Zabimaru: the serpent comes apart, its segments hang in the air about the creature its
 * wielder looks at, and a moment later they stab in from all sides at once. They follow it no faster than a slow walk, so who
 * runs is out of them. Until they are back on the blade there is no serpent to lash or to reach with.
 */
final class HigaZekko implements BankaiArt, BankaiArts.Shut {
    static final HigaZekko ART = new HigaZekko();
    /** Ticks they hang there, and that the serpent takes to draw together after; and how far off he can call them, in blocks. */
    static final int HANGS = 24, BACK = 40;
    static final double REACH = 16.0;
    /** The room they leave at the body's sides; those they stab are nearer than this. */
    private static final double ROOM = 1.75, LOST = 40.0;
    private static final int FANGS = 8, BONE = 0xEADFC8, STAB_TICKS = 8;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(ZabimaruLash.SERPENT_DAMAGE, true, 1);
    private static final DustParticleOptions FANG = new DustParticleOptions(Vec3.fromRGB24(BONE).toVector3f(), 1.8F);

    private HigaZekko() {
    }

    @Override
    public String id() {
        return "higa_zekko";
    }

    @Override
    public double cost() {
        return 0.15;
    }

    @Override
    public int waitSeconds() {
        return 15;
    }

    @Override
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return data.lashRetractUntil != ZanpakutoBond.NEVER ? ShikaiEvents.Result.BUSY
                : BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity on = BankaiArts.lookedAt(wielder, REACH);
        data.cast = new BankaiArts.Closing(this, on.getBoundingBox().getCenter(), BankaiArts.about(on, ROOM), on, LOST,
                now + HANGS);
        data.lashRetractUntil = now + HANGS + BACK;
        BankaiForms.keep(wielder, data);
        SpiritSenses.play(wielder, ModSounds.ZABIMARU_LASH.get(), SoundSource.PLAYERS, 1.0F, 0.5F, false);
    }

    @Override
    public double follows() {
        return 0.12;
    }

    /** Where one of them hangs: four about the body's middle and four higher up between them. */
    private static Vec3 fang(Vec3 at, double radius, int which) {
        return at.add(Vec3.directionFromRotation(which % 2 == 0 ? 0.0F : -45.0F, which * 45.0F).scale(radius + 1.0));
    }

    @Override
    public void gather(ServerLevel level, Vec3 at, double radius, long left) {
        for (int which = 0; which < FANGS; which++) {
            Vec3 on = fang(at, radius, which);
            SpiritSenses.particles(level, FANG, on.x, on.y, on.z, 2, 0.08, 0.08, 0.08, 0.0);
        }
    }

    /** From under their feet, so no shield is in the way of what comes from everywhere. */
    @Override
    public void close(ServerLevel level, Player wielder, SoulData data, Vec3 at, double radius, List<LivingEntity> in) {
        for (int which = 0; which < FANGS; which++) {
            CeroBeam.trace(level, null, new CeroBeam.Shot(fang(at, radius, which), at, false, false, List.of(), 0), 0.12F,
                    BONE, STAB_TICKS);
        }
        SpiritSenses.play(level, at.x, at.y, at.z, ModSounds.ZABIMARU_LASH.get(), SoundSource.PLAYERS, 1.5F, 1.3F, false);
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_HIGA_ZEKKO_SHARE), true);
        in.forEach(each -> BankaiArts.strike(level, wielder, each, KIND, each.position(), harm));
    }
}
