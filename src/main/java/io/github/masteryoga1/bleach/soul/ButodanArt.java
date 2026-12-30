package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The two arts of Kinshara Butōdan, programs its dancers dance for whoever hears it. Prometheus: they close in on one body,
 * fire between their hands, and it goes up in flames, with whoever stands by it. Ein Heldenleben, a hero's life: nobody who
 * hears it can stir until it is over, and then it is over.
 */
record ButodanArt(String id, double cost, int waitSeconds) implements BankaiArt, BankaiArts.Shut {
    static final ButodanArt FIRE = new ButodanArt("prometheus", 0.2, 45), LIFE = new ButodanArt("ein_heldenleben", 0.4, 180);
    /** How far off one may be whom the fire is for, how far it goes about him, and from how far off its wielder loses it. */
    private static final double REACH = 20.0, ROOM = 3.5, LOST = 32.0;
    /** The ticks for which they gather it, how fast it follows, and for how many seconds one burns after. */
    static final int GATHERS = 24;
    private static final double FOLLOWS = 0.2;
    private static final int BURNS = 4;
    /** How long the life lasts. */
    static final int LASTS = 50;

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        List<LivingEntity> hearers = Butodan.hearers(data);
        if (this == LIFE) {
            return hearers.isEmpty() ? ShikaiEvents.Result.NOBODY_HEARS : null;
        }
        LivingEntity on = BankaiArts.lookedAt(wielder, REACH);
        return on == null ? ShikaiEvents.Result.NO_TARGET : hearers.contains(on) ? null : ShikaiEvents.Result.NOBODY_HEARS;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == LIFE) {
            data.cast = new Life(now);
            return;
        }
        LivingEntity on = BankaiArts.lookedAt(wielder, REACH);
        data.cast = new BankaiArts.Closing(this, on.position(), BankaiArts.about(on, ROOM), on, LOST, now + GATHERS);
        SpiritSenses.play(wielder, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 2.0F, 0.5F, false);
    }

    // ---- Prometheus ----

    @Override
    public double follows() {
        return FOLLOWS;
    }

    /** Fire runs in to the middle from all about it. */
    @Override
    public void gather(ServerLevel level, Vec3 at, double radius, long left) {
        double off = radius * left / GATHERS;
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3.0 + left * 0.25;
            SpiritSenses.particles(level, ParticleTypes.FLAME, at.x + off * Math.cos(angle), at.y + 0.2, at.z + off * Math.sin(angle),
                    2, 0.1, 0.3, 0.1, 0.01);
        }
        if (left % 6L == 0L) {
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 2.0F, 0.8F, false);
        }
    }

    @Override
    public void close(ServerLevel level, Player wielder, SoulData data, Vec3 at, double radius, List<LivingEntity> in) {
        double share = BleachConfig.get(BleachConfig.BANKAI_PROMETHEUS_SHARE);
        List<LivingEntity> hearers = Butodan.hearers(data);
        for (LivingEntity each : in) {
            if (hearers.contains(each)) {
                Butodan.plays(level, wielder, data, each, share, level.getGameTime());
                each.igniteForSeconds(BURNS);
            }
        }
        for (int i = 0; i < 5; i++) {
            SpiritSenses.particles(level, ParticleTypes.FLAME, at.x, at.y + 0.4 + 0.9 * i, at.z, 50, radius * 0.4, 0.4, radius * 0.4, 0.05);
        }
        SpiritSenses.particles(level, ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 24, radius * 0.4, 0.5, radius * 0.4, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.5F, 0.7F, false);
    }

    // ---- Ein Heldenleben ----

    record Life(long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long into = now - from;
            if (into == 1L) {
                Butodan.hearers(data).forEach(each -> SpiritArts.hold(wielder, each, "heldenleben",
                        BleachConfig.get(BleachConfig.KINSHARA_LIFE_SECONDS), Kinshara.COLOUR));
            }
            if (into % 5L == 0L && into < LASTS) { // It rises, and grows.
                float part = (float) into / LASTS;
                SpiritSenses.play(wielder, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F + 2.0F * part,
                        Mth.lerp(part, 0.5F, 1.9F), false);
                SpiritSenses.play(wielder, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0F + 2.0F * part, 0.6F, false);
                Butodan.hearers(data).forEach(each -> SpiritSenses.particles(level, ParticleTypes.END_ROD, each.getX(),
                        each.getY() + 0.2, each.getZ(), 4, 0.4, 0.1, 0.4, 0.06));
            }
            if (into < LASTS) {
                return;
            }
            Cloud.end(data, now, 0);
            double share = BleachConfig.get(BleachConfig.BANKAI_EIN_HELDENLEBEN_SHARE);
            for (LivingEntity each : Butodan.hearers(data)) {
                Vec3 at = each.getBoundingBox().getCenter();
                Butodan.plays(level, wielder, data, each, share, now);
                SpiritSenses.particles(level, Kinshara.GOLD, at.x, at.y, at.z, 50, 0.5, 0.8, 0.5, 0.0);
                SpiritSenses.particles(level, ParticleTypes.END_ROD, at.x, at.y, at.z, 24, 0.3, 0.6, 0.3, 0.25);
            }
            SpiritSenses.play(wielder, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            SpiritSenses.play(wielder, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4.0F, 0.7F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
