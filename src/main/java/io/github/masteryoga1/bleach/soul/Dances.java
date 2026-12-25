package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.DankuWall;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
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

/**
 * Sode no Shirayuki's three dances, which the Technique key gives in their order and on the {@link Beat}: a {@link Ring} on
 * the ground her wielder looks at, a {@link Wave} along the ground before him, and a {@link Thrust} of her blade.
 */
public final class Dances implements SpiritArt {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("sode_no_shirayuki"));
    static final SpiritArt ART = new Dances();
    private static final CeroBeam.Kind KIND = new CeroBeam.Kind(DAMAGE, true, 1);
    /** The three as he names them, and what each costs, of maximum reiryoku. */
    private static final List<String> NAMES = List.of("tsukishiro", "hakuren", "shirafune");
    private static final float[] COSTS = {0.08F, 0.08F, 0.06F};
    /** Ticks from one dance's landing to the soonest next, and those the blade rests once the beat is let go. */
    private static final int SOONEST = 10, LOST = 60;
    /** Ticks the wave's marks stand before it breaks, and the ice grows on the blade; and how far each goes, in blocks. */
    private static final int MARKS = 16, GROWS = 8, WAVE_REACH = 10, THRUST_REACH = 6;
    /** Half the side of the ring's pillar, of its radius, so that its corners are inside; and of the thrust as drawn. */
    private static final float DRAWN = 0.7F, THRUST_DRAWN = 0.1F;
    /** How high the wave runs over its ground, which clears a step of one block, and how high it strikes. */
    private static final double OVER = 1.1, WAVE_HIGH = 2.0;
    /**
     * How far off a ring is laid, and how far below where he looks its ground may be; how high over it a body freezes; and
     * how high its line is drawn, and whom it strikes looked for from. A wave's ground is found as far below his feet.
     */
    private static final double REACH = 12.0, DROP = 3.0, HIGH = 5.0, LIFT = 0.2;
    /** Goes with the white of the line, which alone would be lost on snow. */
    private static final DustParticleOptions FROST = new DustParticleOptions(Vec3.fromRGB24(0x86BCDC).toVector3f(), 1.0F);

    private Dances() {
    }

    /** How many of the three this soul has danced: the next is asked for, paid for and given by it. */
    private static int danced(SoulData data) {
        return data.cast instanceof Beat beat ? beat.danced() : 0;
    }

    /** Too soon after a dance costs nothing, not even the beat; too late, and after the third, the blade must rest. */
    @Override
    public ShikaiEvents.GatherResult waits(Player wielder, SoulData data, long now) {
        if (data.cast instanceof Beat beat) {
            return now < beat.landedAt() + SOONEST ? ShikaiEvents.GatherResult.NOT_YET
                    : now > beat.landedAt() + BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_BEAT_TICKS)
                    ? ShikaiEvents.GatherResult.BEAT_LOST : null;
        }
        return data.cast instanceof Ring || data.cast instanceof Wave ? ShikaiEvents.GatherResult.NOT_YET
                : SpiritArt.super.waits(wielder, data, now);
    }

    @Override
    public boolean affords(Player wielder, SoulData data) {
        return data.reiryoku() - COSTS[danced(data)] * data.maxReiryoku() >= ZanpakutoLogic.RESERVE;
    }

    @Override
    public boolean hasGround(Player wielder, SoulData data) {
        return switch (danced(data)) {
            case 0 -> aim(wielder) != null;
            case 1 -> ground(wielder.level(), wielder.position(), DROP) != null;
            default -> true;
        };
    }

    /**
     * Pays and begins the dance, which goes on by itself: he gathers nothing, and may move and use another art meanwhile. A
     * dance broken off leaves the wait of one after which the beat was let go, or, if it was the third, the third's own.
     */
    @Override
    public void press(Player wielder, SoulData data, long now) {
        int danced = danced(data);
        data.setReiryoku(Math.max(ZanpakutoLogic.RESERVE, data.reiryoku() - COSTS[danced] * data.maxReiryoku()));
        long landsAt = now + (danced == 0 ? BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_RING_TICKS)
                : danced == 1 ? MARKS : GROWS);
        data.artReadyAt = landsAt + (danced == 2 ? BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_WAIT_TICKS)
                : BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_BEAT_TICKS) + 1 + LOST);
        data.cast = switch (danced) {
            case 0 -> new Ring(aim(wielder), now, landsAt);
            case 1 -> new Wave(ground(wielder.level(), wielder.position(), DROP),
                    Vec3.directionFromRotation(0.0F, wielder.getYRot()), landsAt, new Vec3[4], new HashSet<>());
            default -> new Thrust(landsAt);
        };
        data.gatherStartedAt = SoulData.NEVER;
        wielder.swing(InteractionHand.MAIN_HAND, true);
        ShikaiEvents.speak(wielder, Component.translatable("speech.bleach." + NAMES.get(danced)));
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

    /** The top a dance can lie on, this far below here at most. Null on what undoes reiryoku, or where nothing is loaded. */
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

    /** Her ice on one body, from here, which is what a shield is asked: this harm, and coats if it did any. */
    private static void freeze(ServerLevel level, Player wielder, LivingEntity each, Vec3 from, float harm, int coats) {
        Marker ice = new Marker(EntityType.MARKER, level);
        ice.setPos(from);
        if (each.hurt(CeroBeam.sourceOf(level, wielder, ice, KIND), harm) && each.isAlive()) {
            RimeEffect.lay(each, coats, wielder);
        }
    }

    /** What she has out: a dance, or the beat after one. The wait has run since the press, so the key rests for none. */
    private interface Dance extends SpiritArt.Cast {
        @Override
        default boolean rests() {
            return false;
        }
    }

    /**
     * The pause after the first dance or the second, which landed at this game time, whomever it struck: the key gives the
     * next while the beat lasts. It stands on until the blade has rested, so that a late press is told what it missed. As it
     * is what the soul has out, all that takes the blade or its hand from him ends the order with it.
     */
    record Beat(int danced, long landedAt) implements Dance {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            if (now >= data.artReadyAt) {
                Cloud.end(data, now, 0);
            } else if (now == landedAt + SOONEST) { // Above the hotbar for about as long as the beat lasts.
                ShikaiEvents.tell(wielder, "message.bleach.dances." + NAMES.get(danced));
                SpiritSenses.play(wielder, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F, false);
            }
        }
    }

    /**
     * The first dance: a ring about this point of the ground, whose line runs round it until this game time, when all still
     * inside freeze, once. It ends unclosed, and the order with it, if he seals her, puts her away or leaves the world, and
     * if its ground, asked for down into a wall's own block, is dug out, or filled where the line runs.
     */
    record Ring(Vec3 at, long begunAt, long closesAt) implements Dance {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            double radius = BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_RING_RADIUS);
            if (!(ground(level, at.add(0.0, LIFT - 0.1, 0.0), 0.7) instanceof Vec3 under) || at.y - under.y > 0.1) {
                Cloud.end(data, now, 0);
            } else if (now >= closesAt) {
                data.cast = new Beat(1, now);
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
                freeze(level, wielder, each, each.position(), harm, 2); // From under them, so no shield is in its way.
            }
        }

        /**
         * Those with any part of them in the ring, or over it no higher than the cold goes, whom his Cero could strike and
         * whom neither a floor or a wall nor a Dankū keeps from the middle of its ground. A giant's parts count.
         */
        private List<LivingEntity> in(ServerLevel level, Player wielder, double radius) {
            AABB pillar = new AABB(at, at.add(0.0, HIGH, 0.0)).inflate(radius, 0.0, radius);
            return SpiritProjectiles.creaturesIn(level, pillar, each -> CeroBeam.mayStrike(wielder, each)
                    && (reaches(level, wielder, pillar, each) || each.isMultipartEntity()
                    && Arrays.stream(each.getParts()).anyMatch(part -> reaches(level, wielder, pillar, part))));
        }

        private boolean reaches(ServerLevel level, Player wielder, AABB pillar, Entity each) {
            AABB body = each.getBoundingBox();
            Vec3 from = at.add(0.0, LIFT, 0.0), middle = body.getCenter();
            double radius = pillar.getXsize() / 2.0;
            return body.intersects(pillar) && body.distanceToSqr(new Vec3(at.x, middle.y, at.z)) <= radius * radius
                    && clip(level, from, new Vec3(middle.x, Math.min(body.maxY, pillar.maxY), middle.z)).block().getType()
                    == HitResult.Type.MISS && !DankuWall.shelters(level, from, middle, wielder, DankuWall.Art.GETSUGA);
        }
    }

    /**
     * The second dance: four marks in the ground before where he stood, facing as he faced, and from them, at this game time,
     * a front four blocks wide that goes on without him, a block a tick, in a lane from each mark. A lane goes up or down a
     * block at a step and no more; it ends at anything taller, at a deeper drop, on what undoes reiryoku and at a Dankū that
     * holds, and the others go on. {@code lanes} is where each has come to, or null. Each body is met once, hurt or not.
     */
    record Wave(Vec3 at, Vec3 ahead, long breaksAt, Vec3[] lanes, Set<LivingEntity> met) implements Dance {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            long gone = now - breaksAt;
            if (gone >= WAVE_REACH - 1) {
                data.cast = new Beat(2, breaksAt);
            }
            if (gone == 0) {
                SpiritSenses.play(level, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.5F, false);
            }
            for (int lane = 0; lane < lanes.length; lane++) {
                Vec3 step = gone > 0 ? ahead : ahead.add(ahead.yRot(Mth.HALF_PI).scale(lane - 1.5));
                if (gone >= 0) {
                    lanes[lane] = next(level, wielder, gone == 0 ? at : lanes[lane], step);
                    strike(level, wielder, data, lanes[lane]);
                } else if (gone + MARKS >= lane * 4) { // The marks come one after the other.
                    show(level, under(level, at.add(step)), 1, 0.05);
                }
            }
        }

        private void strike(ServerLevel level, Player wielder, SoulData data, @Nullable Vec3 on) {
            if (on == null) {
                return;
            }
            show(level, on, 6, 0.4);
            Vec3 from = on.add(0.0, OVER, 0.0);
            float harm = Hyorinmaru.harmOf(wielder, data, BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_SECOND_SHARE));
            SpiritProjectiles.creaturesIn(level, new AABB(on, on.add(0.0, WAVE_HIGH, 0.0)).inflate(0.5, 0.0, 0.5),
                    each -> CeroBeam.mayStrike(wielder, each) && CeroBeam.inTheOpen(level, from, each.getBoundingBox())
                            && !DankuWall.shelters(level, from, each.getBoundingBox().getCenter(), wielder,
                            DankuWall.Art.GETSUGA) && met.add(each))
                    .forEach(each -> freeze(level, wielder, each, at, harm, 1));
        }

        /** The ground of a lane here, a block over or under the last at most. */
        @Nullable
        private static Vec3 under(ServerLevel level, Vec3 on) {
            return ground(level, on.add(0.0, 1.0, 0.0), 2.1);
        }

        /** The ground a lane comes to next, or null if it ends here or has ended. */
        @Nullable
        private static Vec3 next(ServerLevel level, Player wielder, @Nullable Vec3 on, Vec3 step) {
            if (on == null || !level.isLoaded(BlockPos.containing(on.add(step)))) {
                return null;
            }
            Vec3 from = on.add(0.0, OVER, 0.0), to = from.add(step);
            SpiritClip.Hit way = clip(level, from, to);
            if (way.negated()) {
                SpiritClip.fizzle(level, way.block().getLocation(), SoundSource.PLAYERS);
            }
            return way.block().getType() != HitResult.Type.MISS
                    || DankuWall.meet(level, from, to, wielder, DankuWall.Art.GETSUGA) != null ? null
                    : under(level, on.add(step));
        }

        private static void show(ServerLevel level, @Nullable Vec3 on, int count, double spread) {
            if (on != null) {
                SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, on.x, on.y + spread, on.z, count, spread, spread,
                        spread, 0.02);
                SpiritSenses.particles(level, FROST, on.x, on.y + spread, on.z, count, spread, spread, spread, 0.0);
            }
        }
    }

    /**
     * The third dance: ice grows on her blade, which goes with him, until this game time, and then runs out from it where he
     * looks then, into the first creature. The order is over with it.
     */
    record Thrust(long thrustAt) implements Dance {
        @Override
        public void tick(ServerLevel level, Player wielder, SoulData data, long now) {
            Vec3 from = CeroBeam.muzzleOf(wielder, 1.0F), look = wielder.getLookAngle();
            if (now < thrustAt) {
                Vec3 tip = from.add(look.scale(1.5 * (GROWS - (thrustAt - now)) / GROWS));
                SpiritSenses.particles(level, ParticleTypes.SNOWFLAKE, tip.x, tip.y, tip.z, 3, 0.1, 0.1, 0.1, 0.0);
                return;
            }
            Cloud.end(data, now, 0);
            Marker ice = new Marker(EntityType.MARKER, level); // What a shield meets: not a blow of his hand.
            ice.setPos(from);
            CeroBeam.Shot shot = CeroBeam.fire(level, wielder, ice, from, look, new CeroBeam.Spec(Hyorinmaru.harmOf(wielder,
                    data, BleachConfig.get(BleachConfig.SODE_NO_SHIRAYUKI_THIRD_SHARE)), THRUST_REACH, 0.25F, 0.0F, 0.0F, 0,
                    0.0F, 0xDDF1FA, 1, 0, false), KIND);
            CeroBeam.trace(level, wielder, shot, THRUST_DRAWN, 0xDDF1FA, GROWS);
            wielder.swing(InteractionHand.MAIN_HAND, true);
            SpiritSenses.play(wielder, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.4F, false);
            shot.struck().stream().filter(LivingEntity::isAlive).forEach(each -> RimeEffect.lay(each, 1, wielder));
        }
    }
}
