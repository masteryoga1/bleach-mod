package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.BurntDead;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The other two sides of Zanka no Tachi. To the south, Kaka Jūmanokushi Daisōjin, the ashes of those his fire has burned get
 * up and go at his foes ({@link BurntDead}). To the north, Tenchi Kaijin, he gathers the edge for a second and puts all of it
 * in one cut, to which all in its line are ash.
 */
public record ZankaArt(String id, double cost, int waitSeconds) implements BankaiArt {
    static final BankaiArt DEAD = new ZankaArt("kaka_jumanokushi_daisojin", 0.2, 30),
            TENCHI_KAIJIN = new ZankaArt("tenchi_kaijin", 0.5, 180);
    /** How many get up, and how far from him. */
    public static final int DEAD_UP = 6;
    private static final double ABOUT = 2.5;
    /** Ticks he gathers the last cut, how far it goes, how far up and down and how long it is seen, and half how wide it is. */
    static final int GATHERS = 20;
    private static final double REACH = 20.0, HIGH = 2.4;
    private static final float WIDE = 1.2F;
    private static final int SEEN = 20;

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        if (this == TENCHI_KAIJIN) {
            data.cast = new Edge(now + GATHERS);
            SpiritSenses.play(wielder, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 0.4F, false);
            return;
        }
        for (int i = 0; i < DEAD_UP; i++) {
            float yaw = wielder.getYRot() + (i + 0.5F) * 360.0F / DEAD_UP;
            BurntDead.rise(level, wielder, wielder.position().add(Vec3.directionFromRotation(0.0F, yaw).scale(ABOUT)));
        }
        SpiritSenses.play(wielder, SoundEvents.WITHER_SKELETON_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.5F, false);
    }

    /** Whether he holds the Bankai whose dead they are. */
    public static boolean has(Player wielder) {
        return BankaiForms.remnantFlame(wielder, SoulLogic.get(wielder));
    }

    /** One of the dead burns this body, with all that is left in it. True if it was hurt. */
    public static boolean burn(ServerLevel level, Player wielder, LivingEntity body) {
        return Ryujin.scorch(level, wielder, body, ZanpakutoLogic.artDamage(SoulLogic.get(wielder),
                BleachConfig.get(BleachConfig.BANKAI_DAISOJIN_SHARE), true));
    }

    /** All of the edge, gathered until this game time, and then let go where he looks. */
    record Edge(long goesAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 blade = CeroBeam.muzzleOf(wielder, 1.0F);
            if (now < goesAt) {
                SpiritSenses.particles(level, ParticleTypes.WHITE_ASH, blade.x, blade.y, blade.z, 12, 0.5, 0.8, 0.5, 0.0);
                SpiritSenses.particles(level, ParticleTypes.SMALL_FLAME, blade.x, blade.y, blade.z, 1, 0.3, 0.6, 0.3, 0.0);
                return;
            }
            Cloud.end(data, now, 0);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            Zanka.cut(level, wielder, data, BleachConfig.get(BleachConfig.BANKAI_TENCHI_KAIJIN_SHARE), REACH, WIDE, HIGH, SEEN);
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
