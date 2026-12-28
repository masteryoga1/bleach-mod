package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Mugetsu, the last art of Tensa Zangetsu, its wielder become Getsuga himself: two seconds he gathers it, a pillar of black
 * about him, and then the dark goes out before him, far and wide, harder than anything else he has. It takes his Shinigami
 * power with it, which is gone for some minutes as a power given away is ({@link ShinigamiLogic#isPowerLent}). Sealed or
 * bound before it goes out, he keeps his power and has struck nobody.
 */
final class Mugetsu implements BankaiArt {
    static final Mugetsu ART = new Mugetsu();
    /** Ticks he gathers it; how far it goes, in blocks, and how wide, in degrees. */
    static final int GATHERS = 40;
    private static final double REACH = 40.0;
    private static final float ANGLE = 50.0F;
    private static final int PILLAR_EVERY = 8, SEEN = 30, DARK_TICKS = 100;
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(GetsugaTensho.DAMAGE_TYPE, true, 1);

    private Mugetsu() {
    }

    @Override
    public String id() {
        return "mugetsu";
    }

    @Override
    public double cost() {
        return 0.5;
    }

    @Override
    public int waitSeconds() {
        return 300;
    }

    @Override
    public void begin(ServerLevel level, Player wielder, SoulData data, long now) {
        data.cast = new Gathered(now + GATHERS);
        SpiritSenses.play(wielder, ModSounds.GETSUGA_GATHER.get(), SoundSource.PLAYERS, 2.0F, 0.4F, false);
    }

    private static void beam(ServerLevel level, Vec3 from, Vec3 to, float wide, int ticks) {
        CeroBeam.trace(level, null, new CeroBeam.Shot(from, to, false, false, List.of(), 0), wide, CeroBeam.MUGETSU_EDGE, ticks);
    }

    /** From under their feet, as no shield is in its way, only stone and a Dankū that holds. */
    private static void goOut(ServerLevel level, Player wielder, SoulData data, long now) {
        Vec3 from = wielder.getEyePosition(), look = wielder.getLookAngle();
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.BANKAI_MUGETSU_SHARE), true);
        List<LivingEntity> in = CeroBeam.inCone(level, wielder, from, DankuWall.Art.GETSUGA, from, look, REACH, ANGLE);
        for (LivingEntity each : in) {
            if (BankaiArts.strike(level, wielder, each, KIND, each.position(), harm) && each instanceof Player struck) {
                struck.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DARK_TICKS, 0, false, false), wielder);
            }
        }
        for (int turn = -2; turn <= 2; turn++) {
            Vec3 out = from.add(look.scale(2.0)), to = from.add(look.yRot(turn * 0.2F).scale(REACH));
            beam(level, out, SpiritClip.clip(level, new ClipContext(out, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, wielder)).block().getLocation(), 2.5F, SEEN);
        }
        wielder.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(wielder, ModSounds.GETSUGA_FIRE.get(), SoundSource.PLAYERS, 4.0F, 0.4F, false);
        spend(wielder, data, now);
    }

    /** The price: his power is gone, and with it every release, unless he is a creative player or the config asks none. */
    private static void spend(Player wielder, SoulData data, long now) {
        int minutes = BleachConfig.get(BleachConfig.BANKAI_MUGETSU_POWERLESS_MINUTES);
        if (minutes == 0 || wielder.getAbilities().instabuild) {
            return;
        }
        data.setShinigami(data.shinigami().withPowerLentUntil(now + minutes * 1_200L));
        if (data.isReiatsuReleased()) {
            data.setReiatsuReleased(false);
            data.lastReleaseChangeTick = wielder.tickCount;
        }
        ShikaiEvents.forceSeal(wielder, data, null);
        wielder.sendSystemMessage(Component.translatable("message.bleach.mugetsu.spent", minutes)
                .withStyle(ChatFormatting.DARK_RED));
    }

    /** It goes out at this game time, where he looks then. */
    record Gathered(long goesAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now >= goesAt) {
                Cloud.end(data, now, 0);
                goOut(level, wielder, data, now);
            } else if ((goesAt - now) % PILLAR_EVERY == 0) {
                Vec3 feet = wielder.position();
                beam(level, feet, feet.add(0.0, 24.0, 0.0), 1.4F, PILLAR_EVERY + 2);
            }
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
