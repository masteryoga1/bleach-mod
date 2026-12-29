package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.List;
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
 * The last two acts of Karamatsu Shinjū. Dangyo no Fuchi: the lovers go into the water; it closes over whom he looks at and
 * those by it, holds them, and drinks their reiryoku. Itokiribasami Chizome no Nodobue: a white thread from his finger is
 * about a throat, and is drawn tight, the worse the more of the play that one has been in.
 */
final class KaramatsuAct implements BankaiArt {
    static final KaramatsuAct ABYSS = new KaramatsuAct("dangyo_no_fuchi", 0.2, 45),
            THREAD = new KaramatsuAct("itokiribasami_chizome_no_nodobue", 0.5, 180);
    /** How far the water goes from the body's sides, how long it stands, and the ticks between two of its harms. */
    private static final double WIDE = 4.0;
    static final int STANDS = 60, DROWNS_EACH = 15;
    /** What it draws off each time, of maximum reiryoku. */
    private static final double DRINKS = 0.05;
    /** Ticks the thread is about a throat before it is drawn; and how far off it is lost. */
    static final int DRAWN = 30;
    private static final double LONGEST = 24.0;
    private static final int WHITE = 0xFFFFFF, DEEP = 0x1B3A5E;
    private static final DustParticleOptions WATER = new DustParticleOptions(Vec3.fromRGB24(DEEP).toVector3f(), 1.6F);

    private final String id;
    private final double cost;
    private final int waitSeconds;

    private KaramatsuAct(String id, double cost, int waitSeconds) {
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
        LivingEntity seen = BankaiArts.lookedAt(wielder, Karamatsu.GLOOM);
        return seen == null || data.play == null ? ShikaiEvents.Result.NO_TARGET
                : this == THREAD && data.play.played(seen) == 0 ? ShikaiEvents.Result.NO_ACT : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity on = BankaiArts.lookedAt(wielder, Karamatsu.GLOOM);
        if (this == THREAD) {
            data.cast = new Thread(on, now + DRAWN);
            SpiritSenses.play(on, SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 2.0F, 0.6F, false);
        } else {
            data.cast = new Water(on.position(), BankaiArts.about(on, WIDE), now);
            SpiritSenses.play(on, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.PLAYERS, 2.0F, 0.6F, false);
        }
    }

    /** The water, standing about this place since this game time. */
    private record Water(Vec3 at, double radius, long from) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long since = now - from;
            if (since > STANDS || data.play == null) {
                Cloud.end(data, now, 0);
                return;
            }
            if (since % DROWNS_EACH == 0L && since > 0L) {
                float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_DANGYO_NO_FUCHI_SHARE), true);
                for (LivingEntity each : BankaiArts.within(level, wielder, at.add(0.0, 1.0, 0.0), radius)) {
                    data.play.act(each, Karamatsu.ABYSS);
                    if (since == DROWNS_EACH) {
                        SpiritArts.hold(wielder, each, "dangyo_no_fuchi", (STANDS - DROWNS_EACH) / 20.0, DEEP);
                    }
                    if (Karamatsu.wound(level, wielder, each, harm) && each.isAlive() && SoulLogic.hasSoul(each)) {
                        SoulLogic.drawOff(SoulLogic.get(each), DRINKS, now);
                    }
                }
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.PLAYER_HURT_DROWN, SoundSource.PLAYERS, 1.0F, 0.6F, false);
            }
            for (int i = 0; i < 24; i++) {
                Vec3 out = Vec3.directionFromRotation(0.0F, i * 15.0F + now * 4.0F).scale(radius);
                SpiritSenses.particles(level, WATER, at.x + out.x, at.y + (now * 7L + i * 5L) % 40L / 10.0, at.z + out.z, 1, 0.1,
                        0.2, 0.1, 0.0);
            }
            SpiritSenses.particles(level, WATER, at.x, at.y + 1.5, at.z, 24, radius * 0.45, 1.2, radius * 0.45, 0.0);
            SpiritSenses.particles(level, ParticleTypes.BUBBLE_POP, at.x, at.y + 1.5, at.z, 10, radius * 0.4, 1.2, radius * 0.4,
                    0.02);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }

    /** The thread, about this one's throat, and drawn at this game time. */
    private record Thread(LivingEntity foe, long drawn) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (!foe.isAlive() || foe.level() != level || foe.distanceTo(wielder) > LONGEST || data.play == null) {
                Cloud.end(data, now, 0);
                return;
            }
            Vec3 hand = CeroBeam.muzzleOf(wielder, 1.0F), throat = foe.getEyePosition().subtract(0.0, 0.25, 0.0);
            if (now < drawn) {
                if (now % 2L == 0L) {
                    CeroBeam.trace(level, wielder, new CeroBeam.Shot(hand, throat, false, false, List.of(), 0), 0.03F, WHITE, 3);
                }
                return;
            }
            Cloud.end(data, now, 0);
            Karamatsu.wound(level, wielder, foe, ZanpakutoLogic.artDamage(data,
                    BleachConfig.get(BleachConfig.BANKAI_ITOKIRIBASAMI_SHARE)
                            + data.play.played(foe) * BleachConfig.get(BleachConfig.KARAMATSU_ACT_SHARE), true));
            data.play.acts.remove(foe);
            data.play.bleeds.remove(foe);
            SpiritSenses.particles(level, new DustParticleOptions(new Vec3(0.7, 0.02, 0.05).toVector3f(), 1.5F), throat.x, throat.y,
                    throat.z, 70, 0.3, 0.2, 0.3, 0.0);
            SpiritSenses.play(foe, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 2.0F, 0.6F, false);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
