package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The black Getsuga held on the blade, the first art of Tensa Zangetsu: it is not loosed but clings to the edge for some
 * seconds, and each blow swung in full bursts, on the body it was aimed at and on all close to that one. The Technique key
 * sends it off the blade at once as a Getsuga Tenshō gathered in full, paid for as any.
 */
public final class KuroiGetsuga implements BankaiArt {
    static final KuroiGetsuga ART = new KuroiGetsuga();
    /** Ticks it clings there, and how far from the sides of the body struck it bursts, in blocks. */
    static final int CLINGS = 160;
    private static final double ROOM = 2.0;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(GetsugaTensho.DAMAGE_TYPE, true, 1);
    private static final DustParticleOptions BLACK = new DustParticleOptions(Vec3.fromRGB24(0x120A12).toVector3f(), 1.3F),
            RED = new DustParticleOptions(Vec3.fromRGB24(0xB0122A).toVector3f(), 0.8F);

    private KuroiGetsuga() {
    }

    @Override
    public String id() {
        return "kuroi_getsuga";
    }

    @Override
    public double cost() {
        return 0.15;
    }

    @Override
    public int waitSeconds() {
        return 20;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = new Clad(now + CLINGS);
        SpiritSenses.play(wielder, ModSounds.GETSUGA_GATHER.get(), SoundSource.PLAYERS, 1.0F, 0.6F, false);
    }

    /** The Technique key goes down with it on the blade: it is off it, and gathered in full since then. False without one. */
    static boolean loosened(SoulData data, long now) {
        if (!(data.cast instanceof Clad)) {
            return false;
        }
        data.cast = null;
        data.gatherStartedAt = now - BleachConfig.get(BleachConfig.GETSUGA_FULL_CHARGE_TICKS);
        return true;
    }

    /**
     * A blow of his landed on the body it was aimed at. It bursts from that body's middle; the blow has only now begun the
     * ticks in which nothing else would hurt that one, and its sweep those of the others. Asked once vanilla is done with the
     * blow, as {@link Crests#sting} is, and for the same reason.
     */
    public static void burst(ServerLevel level, Player wielder, LivingEntity struck) {
        SoulData data = SoulLogic.get(wielder);
        if (!(data.cast instanceof Clad) || wielder.getAttackStrengthScale(0.5F) <= SpiritArts.FULL_SWING) {
            return;
        }
        Vec3 at = struck.getBoundingBox().getCenter();
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_KUROI_GETSUGA_SHARE), true);
        for (LivingEntity each : BankaiArts.within(level, wielder, at, BankaiArts.about(struck, ROOM))) {
            int before = each.invulnerableTime;
            each.invulnerableTime = 0;
            if (!BankaiArts.strike(level, wielder, each, KIND, wielder.getEyePosition(), harm)) {
                each.invulnerableTime = before;
            }
        }
        SpiritSenses.particles(level, BLACK, at.x, at.y, at.z, 40, 0.7, 0.5, 0.7, 0.0);
        SpiritSenses.particles(level, RED, at.x, at.y, at.z, 15, 0.8, 0.6, 0.8, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, ModSounds.GETSUGA_FIRE.get(), SoundSource.PLAYERS, 0.6F, 1.4F, false);
    }

    /** On the blade until this game time. */
    record Clad(long until) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now >= until) {
                Cloud.end(data, now, 0);
                return;
            }
            Vec3 look = wielder.getLookAngle();
            Vec3 hilt = wielder.getEyePosition().add(0.0, -0.6, 0.0)
                    .add(Vec3.directionFromRotation(0.0F, wielder.getYRot() + 90.0F).scale(0.45)).add(look.scale(0.5));
            for (int part = 1; part <= 3; part++) {
                Vec3 on = hilt.add(look.scale(0.4 * part)).add(0.0, 0.25 * part, 0.0);
                SpiritSenses.particles(level, part == 3 && now % 3 == 0 ? RED : BLACK, on.x, on.y, on.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
