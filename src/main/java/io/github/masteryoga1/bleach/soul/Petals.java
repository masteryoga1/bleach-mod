package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Senbonzakura's blade in Shikai: petals, which cut all who stand in their {@link Cloud} at once. */
public final class Petals {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("senbonzakura"));
    static final Cloud CLOUD = new Cloud(20.0, BleachConfig.SENBONZAKURA_SPEED, BleachConfig.SENBONZAKURA_DRAG,
            BleachConfig.SENBONZAKURA_COST_PER_SECOND, 2.0, Petals::draw, Petals::cut);
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vec3(1.0, 1.0, 1.0).toVector3f(), 1.0F);

    private Petals() {
    }

    private static void cut(ServerLevel level, Player wielder, SoulData data, Vec3 at, List<LivingEntity> in) {
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.6F, false);
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SENBONZAKURA_HARM_SHARE),
                BankaiForms.inBankai(wielder, data));
        for (LivingEntity each : in) {
            Marker side = new Marker(EntityType.MARKER, level);
            side.setPos(sideOf(each, at, wielder));
            each.hurt(CeroBeam.sourceOf(level, wielder, side, new CeroBeam.Kind(DAMAGE, true, 1)), harm);
        }
    }

    /** Where a shield meets a cut: at the petals, as with a Bala, or, once they are all about its bearer, on his side. */
    private static Vec3 sideOf(LivingEntity body, Vec3 at, Player wielder) {
        Vec3 middle = body.getBoundingBox().getCenter();
        return at.subtract(middle).horizontalDistance() >= 0.5 ? at
                : middle.add(wielder.position().subtract(middle).multiply(1.0, 0.0, 1.0).normalize());
    }

    /** White, with a glint of vanilla's pink leaves: few, as those sink through the air for up to 15 seconds. */
    private static void draw(ServerLevel level, Vec3 at) {
        SpiritSenses.particles(level, WHITE, at.x, at.y, at.z, 21, 0.5, 0.5, 0.5, 0.0);
        SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 3, 0.5, 0.5, 0.5, 0.0);
    }
}
