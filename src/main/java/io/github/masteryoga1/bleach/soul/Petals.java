package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import java.util.List;
import java.util.function.Predicate;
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
 * who sneaked as the key went down as a {@link Wall}: one or the other until it is let go. In Senbonzakura Kageyoshi there
 * are so many more that they are two clouds, or a wall all round him.
 */
public final class Petals implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("senbonzakura"));
    static final Cloud CLOUD = new Cloud(20.0, BleachConfig.SENBONZAKURA_SPEED, Petals::dragged,
            BleachConfig.SENBONZAKURA_COST_PER_SECOND, 2.0, Cloud.HALF, 0.0, (level, at) -> draw(level, at, 0.5),
            (level, wielder, data, at, in) -> cut(level, wielder, data, at, in, 0.5));
    /**
     * Senbonzakura Kageyoshi's two. They fly far faster, but after a cut no faster than Shikai's one: at the same share of
     * their own pace they would keep up with a sprint. They come to rest one at each side of the body he looks at, where a
     * shield turned to him would meet neither, so wherever a body stands in one the cut comes from his side.
     */
    static final Cloud KAGEYOSHI = new Cloud(20.0, BleachConfig.SENBONZAKURA_BANKAI_SPEED, Petals::dragged,
            BleachConfig.SENBONZAKURA_COST_PER_SECOND, 2.0, 1.6, 1.5, (level, at) -> draw(level, at, 0.64),
            (level, wielder, data, at, in) -> cut(level, wielder, data, at, in, Double.MAX_VALUE));
    static final SpiritArt ART = new Petals();
    private static final DustParticleOptions WHITE = new DustParticleOptions(new Vec3(1.0, 1.0, 1.0).toVector3f(), 1.0F);

    /** Ticks the wall takes to rise; and in degrees, its width about where his head faces, and from puff to puff. */
    private static final int RISES = 6, ARC = 130, PUFF = 26;

    private Petals() {
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return CLOUD.affords(data);
    }

    @Override
    public void press(Player wielder, SoulData data, long now) {
        boolean two = BankaiForms.twoClouds(wielder, data);
        if (wielder.isShiftKeyDown()) {
            data.cast = new Wall(now + RISES, two ? 360 : ARC);
        } else {
            (two ? KAGEYOSHI : CLOUD).begin(wielder, data, now);
        }
    }

    /** How far they fly in a tick for half a second after each cut, in Bankai too: a share of Shikai's pace. */
    private static double dragged() {
        return BleachConfig.get(BleachConfig.SENBONZAKURA_SPEED) * BleachConfig.get(BleachConfig.SENBONZAKURA_DRAG);
    }

    /**
     * The rows of blades that rise as Senbonzakura Kageyoshi is called, streaks of light six a side, that stand for some
     * three seconds and go out by themselves: seen, and nothing else.
     */
    static void rows(ServerLevel level, Player wielder) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, wielder.getYRot()), aside = new Vec3(-ahead.z, 0.0, ahead.x);
        for (int i = 0; i < 12; i++) {
            Vec3 at = wielder.position().add(ahead.scale(2.0 * (i / 2) - 3.0)).add(aside.scale(i % 2 == 0 ? 3.0 : -3.0));
            SpiritSenses.particles(level, ParticleTypes.END_ROD, at.x, at.y + 2.0, at.z, 12, 0.0, 0.9, 0.0, 0.0);
        }
    }

    /**
     * The petals before their wielder, or all about him in Bankai, across this arc: up from this game time, at the cloud's
     * cost and for as long, but with no way home.
     */
    record Wall(long upAt, int arc) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (!CLOUD.held(data, now)) {
                Cloud.end(data, now, Cloud.REST_TICKS);
            } else if (now >= upAt && now % 2 == 0) {
                for (int turn = -2 * PUFF; turn < arc - 2 * PUFF; turn += PUFF) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, wielder.getYHeadRot() + turn).scale(2.0);
                    SpiritSenses.particles(level, WHITE, wielder.getX() + way.x, wielder.getY() + 1.0, wielder.getZ() + way.z,
                            4, 0.25, 0.45, 0.25, 0.0);
                }
            }
        }

        /** His body, not the petals: so a crescent, some ticks on its way, has struck him before it tears his wall down. */
        @Override
        public SpiritArt.Cast blown(Player wielder, Predicate<AABB> met) {
            return met.test(wielder.getBoundingBox()) ? null : this;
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
                    && KidoWard.meets(wielder, source, wall.arc())
                    && !wielder.getBoundingBox().contains(source.getSourcePosition())) {
                event.setAmount(event.getAmount() * (float) BleachConfig.get(BleachConfig.SENBONZAKURA_WALL_SHARE));
                SpiritSenses.play(wielder, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.9F, false);
            }
        }
    }

    private static void cut(ServerLevel level, Player wielder, SoulData data, Vec3 at, List<LivingEntity> in, double about) {
        SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.6F, false);
        float harm = ZanpakutoLogic.artDamage(data, BleachConfig.get(BleachConfig.SENBONZAKURA_HARM_SHARE),
                BankaiForms.inBankai(wielder, data));
        for (LivingEntity each : in) {
            Marker side = new Marker(EntityType.MARKER, level);
            side.setPos(sideOf(each, at, wielder, about));
            each.hurt(CeroBeam.sourceOf(level, wielder, side, new CeroBeam.Kind(DAMAGE, true, 1)), harm);
        }
    }

    /** Where a shield meets a cut: at the petals, as with a Bala, or, once they are this near its bearer, on his side. */
    private static Vec3 sideOf(LivingEntity body, Vec3 at, Player wielder, double about) {
        Vec3 middle = body.getBoundingBox().getCenter();
        return at.subtract(middle).horizontalDistance() >= about ? at
                : middle.add(wielder.position().subtract(middle).multiply(1.0, 0.0, 1.0).normalize());
    }

    /** White, with a glint of vanilla's pink leaves: few, as those sink through the air for up to 15 seconds. */
    private static void draw(ServerLevel level, Vec3 at, double wide) {
        SpiritSenses.particles(level, WHITE, at.x, at.y, at.z, 21, wide, wide, wide, 0.0);
        SpiritSenses.particles(level, ParticleTypes.CHERRY_LEAVES, at.x, at.y, at.z, 3, wide, wide, wide, 0.0);
    }
}
