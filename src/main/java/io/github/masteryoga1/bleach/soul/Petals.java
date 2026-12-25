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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Senbonzakura's blade in Shikai: petals, which cut all who stand in their {@link Cloud} at once, or stand before a wielder
 * who sneaked as the key went down as a {@link Wall}: one or the other until it is let go.
 */
public final class Petals implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("senbonzakura"));
    static final Cloud CLOUD = new Cloud(20.0, BleachConfig.SENBONZAKURA_SPEED, BleachConfig.SENBONZAKURA_DRAG,
            BleachConfig.SENBONZAKURA_COST_PER_SECOND, 2.0, Petals::draw, Petals::cut);
    static final SpiritArt ART = new Petals();
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vec3(1.0, 1.0, 1.0).toVector3f(), 1.0F);

    /** Ticks the wall takes to rise, and how wide it is, in degrees about where his head faces. */
    private static final int RISES = 6, ARC = 130;

    private Petals() {
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return CLOUD.affords(data);
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        if (wielder.isShiftKeyDown()) {
            data.cast = new Wall(now + RISES);
        } else {
            CLOUD.begin(wielder, data, now);
        }
    }

    /** The petals before their wielder, up from this game time, at the cloud's cost and for as long, but with no way home. */
    record Wall(long upAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (!CLOUD.held(data, now)) {
                Cloud.end(data, now, Cloud.REST_TICKS);
            } else if (now >= upAt && now % 2 == 0) {
                for (int turn = -52; turn <= 52; turn += 26) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, wielder.getYHeadRot() + turn).scale(2.0);
                    SpiritSenses.particles(level, WHITE, wielder.getX() + way.x, wielder.getY() + 1.0, wielder.getZ() + way.z,
                            4, 0.25, 0.45, 0.25, 0.0);
                }
            }
        }

        /** His body, not the petals: so a crescent, some ticks on its way, has struck him before it tears his wall down. */
        @Override
        public AABB box(Player wielder) {
            return wielder.getBoundingBox();
        }
    }

    /**
     * A share of a blow by a living attacker or a projectile passes the wall held up in its way. Whole is one that a Kidō
     * shield there would let by ({@link KidoWard#meets}), or from within his own box, inside the wall.
     */
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (event.getEntity() instanceof Player wielder
                && (source.getEntity() instanceof LivingEntity || source.getDirectEntity() instanceof Projectile)) {
            SoulData data = SoulLogic.get(wielder);
            if (data.cast instanceof Wall wall && data.isGathering() && wielder.level().getGameTime() >= wall.upAt()
                    && KidoWard.meets(wielder, source, ARC)
                    && !wielder.getBoundingBox().contains(source.getSourcePosition())) {
                event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.SENBONZAKURA_WALL_SHARE));
                SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.9F, false);
            }
        }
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
