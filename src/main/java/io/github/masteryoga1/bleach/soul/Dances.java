package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Sode no Shirayuki's dances. The Technique key gives the first: a {@link Ring} on the ground her wielder looks at. */
public final class Dances implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("sode_no_shirayuki"));
    static final SpiritArt ART = new Dances();
    /** What a dance costs, of maximum reiryoku; and half the pillar's side, of the radius, so that its corners are inside. */
    private static final float COST = 0.08F, DRAWN = 0.7F;
    /**
     * How far off a ring is laid, and how far below where he looks its ground may be; how high over it a body freezes; and
     * how high its line is drawn, and whom it strikes looked for from.
     */
    private static final double REACH = 12.0, DROP = 3.0, HIGH = 5.0, LIFT = 0.2;
    /** Goes with the white of the line, which alone would be lost on snow. */
    private static final DustParticleOptions FROST = new DustParticleOptions(Vec3.fromRGB24(0x86BCDC).toVector3f(), 1.0F);

    private Dances() {
    }

    @Override
    public boolean affords(SoulData data) {
        return data.reiryoku() - COST * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public boolean hasGround(Player wielder, SoulData data) {
        return aim(wielder) != null;
    }

    /** Pays and begins the dance, which goes on by itself: he gathers nothing, and may move and use another art meanwhile. */
    @Override
    public void press(Player wielder, SoulData data, long now) {
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COST * data.maxReiryoku()));
        long closesAt = now + BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_RING_TICKS);
        data.artReadyAt = closesAt + BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_WAIT_TICKS);
        data.cast = new Ring(aim(wielder), now, closesAt);
        data.gatherStartedAt = SoulData.NEVER;
        wielder.swing(InteractionHand.MAIN_HAND, true);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach.tsukishiro"));
    }

    /** Where a ring laid now would lie: under the creature he looks at, or on the block or at its foot. Null for nowhere. */
    @Nullable
    private static Vec3 aim(Player wielder) {
        HitResult seen = GintoSpells.look(wielder, REACH);
        if (seen.getType() == HitResult.Type.MISS) {
            return null;
        }
        return ground(wielder.level(), seen instanceof EntityHitResult creature ? creature.getEntity().position()
                : seen.getLocation().relative(((BlockHitResult) seen).getDirection(), 0.1), DROP);
    }

    /** The top a ring can lie on, this far below here at most. Null on what undoes reiryoku, or where nothing is loaded. */
    @Nullable
    private static Vec3 ground(Level level, Vec3 from, double drop) {
        if (!level.isLoaded(BlockPos.containing(from))) {
            return null;
        }
        SpiritClip.Hit hit = clip(level, from.add(0.0, 0.1, 0.0), from.subtract(0.0, drop, 0.0));
        return hit.block().getType() == HitResult.Type.MISS || hit.block().isInside() || hit.negated() ? null
                : hit.block().getLocation();
    }

    private static SpiritClip.Hit clip(Level level, Vec3 from, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty()));
    }

    /**
     * The first dance: a ring about this point of the ground, whose line runs round it until this game time, when all still
     * inside freeze, once; its wait runs from the press. It ends unclosed if he seals her, puts her away or leaves the world,
     * and if its ground, asked for down into a wall's own block, is dug out, or filled where the line runs.
     */
    record Ring(Vec3 at, long begunAt, long closesAt) implements SpiritArt.Cast {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            double radius = BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_RING_RADIUS);
            if (!(ground(level, at.add(0.0, LIFT - 0.1, 0.0), 0.7) instanceof Vec3 under) || at.y - under.y > 0.1) {
                Cloud.end(data, now, 0);
            } else if (now >= closesAt) {
                Cloud.end(data, now, 0);
                close(level, wielder, data, radius);
            } else if ((now - begunAt) % 2 == 1) {
                for (double tick = -1.0; tick < 1.0; tick += 0.5) { // The line's share of two ticks.
                    double angle = 2.0 * Math.PI * (now - begunAt + tick) / (closesAt - begunAt);
                    Vec3 on = at.add(Math.cos(angle) * radius, LIFT, Math.sin(angle) * radius);
                    SpiritSenses.particles(level, ParticleTypes.END_ROD, on.x, on.y, on.z, 1, 0.0, 0.0, 0.0, 0.0);
                    SpiritSenses.particles(level, FROST, on.x, on.y, on.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }

        private void close(ServerLevel level, Player wielder, SoulData data, double radius) {
            Vec3 top = clip(level, at.add(0.0, LIFT, 0.0), at.add(0.0, HIGH, 0.0)).block().getLocation();
            CeroBeam.trace(level, null, new CeroBeam.Shot(at, top, false, false, List.of(), 0), (float) radius * DRAWN,
                    0xDDF1FA, 12);
            SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.7F, false);
            float harm = Hyorinmaru.harmOf(wielder, data, BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_FIRST_SHARE));
            for (LivingEntity each : in(level, wielder, radius)) {
                Marker below = new Marker(EntityType.MARKER, level); // It comes from under them, so no shield is in its way.
                below.setPos(each.position());
                if (each.hurt(CeroBeam.sourceOf(level, wielder, below, new CeroBeam.Kind(DAMAGE, true, 1)), harm)
                        && each.isAlive()) {
                    RimeEffect.lay(each, 2, wielder);
                }
            }
        }

        /**
         * Those with any part of them in the ring, or over it no higher than the cold goes, whom his Cero could strike and
         * whom neither a floor or a wall nor a Dankū keeps from the middle of its ground.
         */
        private List<LivingEntity> in(ServerLevel level, Player wielder, double radius) {
            Vec3 from = at.add(0.0, LIFT, 0.0);
            AABB pillar = new AABB(at, at.add(0.0, HIGH, 0.0)).inflate(radius, 0.0, radius);
            return SpiritProjectiles.creaturesIn(level, pillar, each -> {
                AABB body = each.getBoundingBox();
                Vec3 middle = body.getCenter(), crown = new Vec3(middle.x, Math.min(body.maxY, pillar.maxY), middle.z);
                return CeroBeam.mayStrike(wielder, each)
                        && body.distanceToSqr(new Vec3(at.x, middle.y, at.z)) <= radius * radius
                        && clip(level, from, crown).block().getType() == HitResult.Type.MISS
                        && !DankuWall.shelters(level, from, middle, wielder, DankuWall.Art.GETSUGA);
            });
        }

        @Override
        public boolean rests() {
            return false;
        }
    }
}
