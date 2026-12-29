package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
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
 * The two arts of Fushi no Kōjō. Kusari Arashi, a storm of chains: they come down out of the sun about a foe, and close on
 * everyone there. Kōshukei, the gallows: whom the rope holds is hoisted up to the sun, and dropped; the rope is about his own
 * neck too, and he feels it.
 */
final class NooseArt implements BankaiArt, BankaiArts.Shut {
    static final NooseArt KUSARI_ARASHI = new NooseArt("kusari_arashi", 0.2, 30),
            KOSHUKEI = new NooseArt("koshukei", 0.5, 180);
    /** Ticks until the chains close, the room they leave at the body's sides, how fast they follow, and how far off they are lost. */
    static final int GATHERS = 30;
    private static final double ROOM = 3.5, FOLLOWS = 0.15, LOST = 40.0;
    private static final int CHAINS = 10, IRON = 0x2B3034;
    private static final String HOLD = "kusari_arashi";
    /** Ticks he goes up, and hangs, in all; how high over his wielder's eyes; and the part of his own health it costs who hangs him. */
    static final int HOISTS = 40;
    private static final double UP = 4.0;
    private static final float OWN_NECK = 0.3F;

    private final String id;
    private final double cost;
    private final int waitSeconds;

    private NooseArt(String id, double cost, int waitSeconds) {
        this.id = id;
        this.cost = cost;
        this.waitSeconds = waitSeconds;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public double cost() {
        return cost;
    }

    @Override
    public int waitSeconds() {
        return waitSeconds;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return this == KOSHUKEI ? Noose.tied(wielder, data) == null ? ShikaiEvents.Result.NO_NOOSE : null
                : Noose.goal(wielder, data) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == KOSHUKEI) {
            data.cast = new Hanging(Noose.tied(wielder, data), now + HOISTS);
        } else {
            LivingEntity on = Noose.goal(wielder, data);
            data.cast = new BankaiArts.Closing(this, on.getBoundingBox().getCenter(), BankaiArts.about(on, ROOM), on, LOST,
                    now + GATHERS);
        }
        SpiritSenses.play(wielder, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 2.0F, 0.4F, false);
    }

    // ---- The storm ----

    @Override
    public double follows() {
        return FOLLOWS;
    }

    @Override
    public void gather(ServerLevel level, Vec3 at, double radius, long left) {
        if (left % 3L != 0L) {
            return;
        }
        double out = radius * (0.4 + 0.6 * left / GATHERS);
        for (int i = 0; i < CHAINS; i++) {
            Vec3 foot = at.add(Vec3.directionFromRotation(0.0F, i * 360.0F / CHAINS + left * 6.0F).scale(out)).add(0.0, -1.0, 0.0);
            CeroBeam.trace(level, null, new CeroBeam.Shot(foot, foot.add(0.0, 7.0, 0.0), false, false, List.of(), 0), 0.07F,
                    IRON, 4);
        }
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.2F, 0.6F, false);
    }

    /** From under their feet, so no shield is in the way of what comes from everywhere. */
    @Override
    public void close(ServerLevel level, Player wielder, SoulData data, Vec3 at, double radius, List<LivingEntity> in) {
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_KUSARI_ARASHI_SHARE), true);
        for (LivingEntity each : in) {
            if (BankaiArts.strike(level, wielder, each, Kazeshini.KIND, each.position(), harm) && each.isAlive()) {
                SpiritArts.hold(wielder, each, HOLD, BleachConfig.get(BleachConfig.BANKAI_KUSARI_ARASHI_HOLD_SECONDS), IRON);
            }
        }
        SpiritSenses.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 60, radius * 0.4, 1.0, radius * 0.4, 0.3);
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2.0F, 0.5F, false);
    }

    // ---- The gallows ----

    /** Whom the rope holds, on his way up until this game time, when he is dropped. */
    record Hanging(LivingEntity foe, long drops) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (Noose.tied(wielder, data) != foe) {
                Cloud.end(data, now, 0);
                return;
            }
            if (now < drops) {
                Vec3 way = Noose.over(level, wielder, UP).subtract(foe.getEyePosition());
                Kazeshini.pull(foe, way.length() < 0.6 ? way : way.normalize().scale(0.6));
                foe.fallDistance = 0.0F;
                if (now % 5L == 0L) {
                    SpiritSenses.play(foe, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.5F, 0.4F, false);
                }
                return;
            }
            Cloud.end(data, now, 0);
            Kazeshini.pull(foe, new Vec3(0.0, -2.0, 0.0));
            Noose.tighten(level, wielder, data, foe, BleachConfig.get(BleachConfig.BANKAI_KOSHUKEI_SHARE));
            wielder.setHealth(Math.max(Math.min(1.0F, wielder.getHealth()), wielder.getHealth() - OWN_NECK * wielder.getMaxHealth()));
            Vec3 at = foe.getEyePosition();
            SpiritSenses.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 60, 0.4, 0.4, 0.4, 0.5);
            SpiritSenses.play(foe, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2.0F, 0.4F, false);
            SpiritSenses.play(foe, SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 1.2F, 0.6F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
