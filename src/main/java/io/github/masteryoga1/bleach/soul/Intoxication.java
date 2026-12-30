package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Intoxication, Zommari's Amor: an eye opens and takes whom its bearer looks at, which fights for it from then on as one in love
 * does ({@link TheLove}). In the second release more eyes open, and take up to five.
 */
final class Intoxication implements AspectArt {
    static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("amor"));
    static final AspectArt ART = new Intoxication();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    private static final double REACH = 20.0;
    private static final int MOST = 1, FULL_MOST = 5;
    private static final DustParticleOptions PUPIL = new DustParticleOptions(Vec3.fromRGB24(0x3A0A2E).toVector3f(), 1.2F);

    private Intoxication() {
    }

    @Override
    @Nullable
    public Component press(ServerLevel level, Player bearer, SoulData data, boolean full, long now) {
        List<LivingEntity> seen = AspectEvents.looked(level, bearer, REACH, full ? FULL_MOST : MOST);
        if (seen.isEmpty()) {
            return Component.translatable("message.bleach.aspect.nobody");
        }
        Vec3 from = bearer.getEyePosition();
        for (LivingEntity each : seen) {
            opens(level, each.position().add(0.0, each.getBbHeight() + 0.8, 0.0), from);
            BankaiArts.strikeBeside(level, bearer, each, KIND, from, AspectLogic.harm(data, DeathAspect.INTOXICATION, full));
            TheLove.falls(level, bearer, data, each, TheLove.Spell.AMOR, full ? FULL_MOST : MOST, now);
            SpiritSenses.play(each, ModSounds.ZOMMARI_AMOR_TAKES.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        }
        bearer.swing(InteractionHand.MAIN_HAND, true);
        SpiritSenses.play(bearer, ModSounds.ZOMMARI_AMOR_OPENS.get(), SoundSource.PLAYERS, 1.5F, 1.0F, false);
        return null;
    }

    /** An eye of light here, turned to this point. */
    private static void opens(ServerLevel level, Vec3 at, Vec3 to) {
        Vec3 way = to.subtract(at).multiply(1.0, 0.0, 1.0).normalize(), side = new Vec3(-way.z, 0.0, way.x);
        DustParticleOptions lid = AspectEvents.dust(DeathAspect.INTOXICATION, 1.0F);
        for (int i = -8; i <= 8; i++) {
            double out = i / 8.0;
            for (int half = -1; half <= 1; half += 2) {
                Vec3 dot = at.add(side.scale(out * 0.8)).add(0.0, half * 0.4 * (1.0 - out * out), 0.0);
                SpiritSenses.particles(level, lid, dot.x, dot.y, dot.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        SpiritSenses.particles(level, PUPIL, at.x, at.y, at.z, 8, 0.08, 0.12, 0.08, 0.0);
    }
}
