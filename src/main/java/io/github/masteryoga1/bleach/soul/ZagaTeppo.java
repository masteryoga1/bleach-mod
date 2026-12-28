package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.ZabimaruLash;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Zaga Teppō, the last art of Hihiō Zabimaru, by its true name Sōō Zabimaru, the two kings: the baboon's hand seizes the
 * creature its wielder looks at and holds it, and a moment later the snake's fang goes through it and its jaws of reiatsu
 * shut on the body, and in part on all who are close by. The fang comes from him, so a shield turned to him takes it, and
 * who is out of its reach by then is spared.
 */
final class ZagaTeppo implements BankaiArt {
    static final ZagaTeppo ART = new ZagaTeppo();
    /** Ticks from the hand to the fang, and until there is a serpent again; how far each goes, in blocks. */
    static final int SEIZED = 20, BACK = 40;
    static final double REACH = 8.0;
    private static final double FANG = 12.0, ROOM = 2.5, NEAR_SHARE = 0.4;
    /** Seconds it is held, and by which key a body is wary of the hand. */
    private static final double HOLD_SECONDS = 1.5;
    private static final String HOLD = "soo_zabimaru";
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(ZabimaruLash.SERPENT_DAMAGE, true, 1);
    private static final int BONE = 0xEADFC8, REIATSU = 0xE0452B;

    private ZagaTeppo() {
    }

    @Override
    public String id() {
        return "zaga_teppo";
    }

    @Override
    public double cost() {
        return 0.35;
    }

    @Override
    public int waitSeconds() {
        return 90;
    }

    @Override
    @Nullable
    public ShikaiEvents.Result refuses(Player wielder, SoulData data) {
        return data.lashRetractUntil != ZanpakutoBond.NEVER ? ShikaiEvents.Result.BUSY
                : BankaiArts.lookedAt(wielder, REACH) == null ? ShikaiEvents.Result.NO_TARGET : null;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        LivingEntity on = BankaiArts.lookedAt(wielder, REACH);
        SpiritArts.hold(wielder, on, HOLD, HOLD_SECONDS, BONE);
        beam(level, wielder, on.getBoundingBox().getCenter(), 0.4F, BONE, SEIZED);
        wielder.swing(InteractionHand.OFF_HAND, true);
        SpiritSenses.play(wielder, ModSounds.ZABIMARU_LASH.get(), SoundSource.PLAYERS, 1.2F, 0.4F, false);
        data.cast = new Seized(on, now + SEIZED);
        data.lashRetractUntil = now + SEIZED + BACK;
        BankaiForms.keep(wielder, data);
    }

    private static void beam(ServerLevel level, Player wielder, Vec3 to, float wide, int colour, int ticks) {
        CeroBeam.trace(level, wielder, new CeroBeam.Shot(CeroBeam.muzzleOf(wielder, 1.0F), to, false, false, List.of(), 0),
                wide, colour, ticks);
    }

    private static void shut(ServerLevel level, Player wielder, SoulData data, LivingEntity on) {
        Vec3 at = on.getBoundingBox().getCenter(), from = wielder.getEyePosition();
        if (!BankaiArts.within(level, wielder, from, FANG).contains(on)) {
            return; // Too far, behind stone or a Dankū, or no longer one he may strike.
        }
        ZabimaruLash.serpent(level, wielder, at);
        beam(level, wielder, at, 0.6F, REIATSU, 12);
        SpiritSenses.particles(level, ParticleTypes.EXPLOSION, at.x, at.y, at.z, 8, 1.0, 0.8, 1.0, 0.0);
        SpiritSenses.play(level, at.x, at.y, at.z, ModSounds.GETSUGA_FIRE.get(), SoundSource.PLAYERS, 2.0F, 0.5F, false);
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_ZAGA_TEPPO_SHARE), true);
        for (LivingEntity each : BankaiArts.within(level, wielder, at, BankaiArts.about(on, ROOM))) {
            BankaiArts.strike(level, wielder, each, KIND, from, each == on ? harm : harm * (float) NEAR_SHARE);
        }
    }

    /** One in the baboon's hand, whom the fang goes through at this game time. */
    record Seized(LivingEntity on, long fangAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (!on.isAlive() || on.level() != level) {
                Cloud.end(data, now, 0);
            } else if (now >= fangAt) {
                Cloud.end(data, now, 0);
                shut(level, wielder, data, on);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
