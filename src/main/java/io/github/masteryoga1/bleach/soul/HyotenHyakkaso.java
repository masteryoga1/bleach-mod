package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.IceDragon;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Hyōten Hyakkasō, the last art of Daiguren Hyōrinmaru: snow falls about the place where the creature its wielder looked at
 * stood, and each second a flower of ice opens on everyone in it. As the last falls they all freeze at once, each body as
 * hard as it has flowers, wherever it has gone, and one that stood in the snow to the end is held in the ice.
 */
final class HyotenHyakkaso implements BankaiArt {
    static final HyotenHyakkaso ART = new HyotenHyakkaso();
    /** How many times flowers open, and ticks from one to the next; how far off he can call it, and how far it falls. */
    static final int BLOOMS = 8, EVERY = 20;
    static final double REACH = 24.0, RADIUS = 9.0;
    /** How far from it he loses it, and from him a body with flowers must be to be spared; which bloom lays the rime. */
    private static final double LOST = 48.0;
    private static final int RIME_AT = 2, ICE = 0xBFE6F5;
    private static final String HOLD = "hyoten_hyakkaso";
    private static final DustParticleOptions PETAL = new DustParticleOptions(Vec3.fromRGB24(ICE).toVector3f(), 1.4F);

    private HyotenHyakkaso() {
    }

    @Override
    public String id() {
        return "hyoten_hyakkaso";
    }

    @Override
    public double cost() {
        return 0.4;
    }

    @Override
    public int waitSeconds() {
        return 120;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = new Snow(BankaiArts.lookedAt(wielder, REACH).getBoundingBox().getCenter(), new HashMap<>(), now);
        SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0F, 0.5F, false);
    }

    /** The snow about here since this game time, and how many flowers each body has. */
    record Snow(Vec3 at, Map<LivingEntity, Integer> flowers, long since) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long age = now - since;
            if (wielder.position().distanceTo(at) > LOST) {
                Cloud.end(data, now, 0);
                return;
            }
            if (age % 4 == 0) {
                SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, at.x, at.y + 5.0, at.z, 30, RADIUS * 0.5, 1.5,
                        RADIUS * 0.5, 0.01);
            }
            if (age > 0 && age % EVERY == 0) {
                for (LivingEntity each : BankaiArts.within(level, wielder, at, RADIUS)) {
                    if (flowers.merge(each, 1, Integer::sum) == RIME_AT && KidoLogic.mayBind(wielder, each)) {
                        RimeEffect.lay(each, 1, wielder);
                    }
                }
                flowers.keySet().removeIf(each -> !each.isAlive() || each.level() != level);
                flowers.forEach((each, open) -> {
                    Vec3 on = each.getBoundingBox().getCenter();
                    double aside = each.getBbWidth() * 0.4;
                    SpiritSenses.particles(level, PETAL, on.x, on.y, on.z, 3 * open, aside, each.getBbHeight() * 0.3, aside, 0.0);
                    bloom(level, on, open, aside + 0.6);
                });
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F,
                        0.6F + 0.1F * age / EVERY, false);
            }
            if (age >= BLOOMS * EVERY) {
                Cloud.end(data, now, 0);
                List.copyOf(flowers.entrySet()).forEach(each -> freeze(level, wielder, data, each.getKey(), each.getValue()));
            }
        }

        /** A flower of ice about this point: so many petals of eight, each this long, leaning up and out. */
        private static void bloom(ServerLevel level, Vec3 at, int petals, double length) {
            for (int petal = 0; petal < petals; petal++) {
                Vec3 out = Vec3.directionFromRotation(-30.0F, petal * 360.0F / BLOOMS).scale(length);
                CeroBeam.trace(level, null, new CeroBeam.Shot(at, at.add(out), false, false, List.of(), 0), 0.12F, ICE, 16);
            }
        }

        /** From under its feet, so no shield is in the way of what has opened on the body itself. */
        private static void freeze(ServerLevel level, Player wielder, SoulData data, LivingEntity on, int open) {
            if (!CeroBeam.mayStrike(wielder, on) || on.distanceTo(wielder) > LOST) {
                return;
            }
            Vec3 at = on.getBoundingBox().getCenter();
            SpiritSenses.particles(level, PETAL, at.x, at.y, at.z, 10 * open, 0.8, 1.2, 0.8, 0.0);
            bloom(level, at, BLOOMS, 0.8 + 0.2 * open);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5F, 0.6F, false);
            float harm = Hyorinmaru.harmOf(wielder, data,
                    BleachConfig.get(BleachConfig.BANKAI_HYOTEN_HYAKKASO_SHARE) * open / BLOOMS);
            if (BankaiArts.strike(level, wielder, on, IceDragon.KIND, on.position(), harm) && on.isAlive() && open >= BLOOMS
                    && !RimeEffect.inTheHeat(on)) {
                SpiritArts.hold(wielder, on, HOLD, BleachConfig.get(BleachConfig.BANKAI_SENNEN_HYORO_HOLD_SECONDS), ICE);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
