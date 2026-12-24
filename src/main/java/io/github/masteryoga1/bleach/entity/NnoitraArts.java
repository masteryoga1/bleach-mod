package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Nnoitra's great sweep, the boot that sends a foe back under it, and each stroke of his scythes: lengths in blocks,
 * the same whatever his size, so that a player learns them once.
 */
public final class NnoitraArts {
    /** The clear ring about his middle, how far his sweep reaches, and how far off a foe may stand as he begins it. */
    public static final double CLEAR = 2.5, REACH = 5.5, WITHIN = 6.0;
    /** How far a stroke of his scythes reaches, with no ring clear, and how far off a foe may stand as he raises them. */
    public static final double STROKE_REACH = 5.0;
    /** The sweep's arc, in degrees: all about him but the hundred at his back. */
    private static final float ARC = 260.0F;
    /** A stroke's, and how far to its own side its middle is: from straight out there to ten past his front, or his back. */
    private static final float STROKE_ARC = 100.0F, ASIDE = 40.0F, BEHIND = 180.0F - ASIDE;
    /** What his blade strikes with, thrown too. */
    static final CeroBeam.Kind SWEEP = new CeroBeam.Kind(Nnoitra.SWEEP_DAMAGE, true, Integer.MAX_VALUE);
    /** The tell of both, and how many degrees are between the lines it is traced in. */
    static final ParticleOptions MOTE = new DustParticleOptions(Vec3.fromRGB24(Nnoitra.GOLD).toVector3f(), 1.0F);
    private static final float GAP = 26.0F;
    /** How hard his boot throws, and the way that must be open for it: his blow's own 2 blocks and the 2 it adds. */
    private static final double SHOVE = 0.6, SHOVE_WAY = 4.0;
    /** How hard a stroke pushes: about a third of a block, so that one who stands still before him is under all four. */
    private static final double PUSH = 0.1;

    private NnoitraArts() {
    }

    /** How far this creature's middle is from his, across the ground. */
    static double off(Nnoitra his, Entity target) {
        return target.position().subtract(his.position()).horizontalDistance();
    }

    /**
     * His great sweep, now, about this level way: once each, it strikes whom his Cero would, in the open from his chest, but
     * those in the clear ring, and flings those it hurts back and up. Returns them, nearest first. Public for the tests.
     */
    public static List<LivingEntity> sweep(Nnoitra his, Vec3 way) {
        if (!(his.level() instanceof ServerLevel server)) {
            return List.of();
        }
        Vec3 chest = AaronieroArts.chest(his);
        DamageSource source = CeroBeam.sourceOf(server, his, AaronieroArts.standIn(server, chest), SWEEP);
        float damage = (float) BleachConfig.get(BleachConfig.NNOITRA_SWEEP_DAMAGE);
        List<LivingEntity> struck = CeroBeam.inCone(server, his, chest, way, REACH, ARC);
        struck.removeIf(target -> off(his, target) <= CLEAR || !target.hurt(source, damage));
        struck.forEach(target -> AaronieroArts.fling(his, target));
        trace(server, his, way, chest.y - his.getY(), ParticleTypes.SWEEP_ATTACK);
        his.swing(InteractionHand.MAIN_HAND);
        SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_SWEEP, his.getSoundSource(), 1.0F, 0.5F, false);
        return struck;
    }

    /**
     * One stroke of his scythes, now, about this level way: this arm cuts its own quarter circle, a hidden one's behind him,
     * no ring left clear. It strikes whom his sweep would there, once each, and pushes those it hurts a little: the
     * knockback a blow brings by itself, which would throw them out from under the next, is undone first.
     */
    static void stroke(Nnoitra his, Nnoitra.Arm arm, Vec3 way) {
        if (!(his.level() instanceof ServerLevel server)) {
            return;
        }
        Vec3 chest = AaronieroArts.chest(his);
        DamageSource source = CeroBeam.sourceOf(server, his, AaronieroArts.standIn(server, chest), SWEEP);
        float damage = (float) BleachConfig.get(BleachConfig.NNOITRA_SCYTHES_DAMAGE);
        for (LivingEntity target : CeroBeam.inCone(server, his, chest, aside(arm, way), STROKE_REACH, STROKE_ARC)) {
            Vec3 moved = target.getDeltaMovement();
            if (target.hurt(source, damage)) {
                target.setDeltaMovement(moved);
                target.knockback(PUSH, his.getX() - target.getX(), his.getZ() - target.getZ());
                target.hurtMarked = true;
            }
        }
        trace(server, his, aside(arm, way), STROKE_ARC, 1.0, STROKE_REACH, chest.y - his.getY(), ParticleTypes.SWEEP_ATTACK);
        SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_SWEEP, his.getSoundSource(), 1.0F, 0.8F - 0.2F * arm.pair, false);
    }

    /** The middle of the quarter circle this arm of his cuts, as he faces this level way. */
    private static Vec3 aside(Nnoitra.Arm arm, Vec3 way) {
        return way.yRot((arm.left ? 1.0F : -1.0F) * (arm.pair < 2 ? ASIDE : BEHIND) * Mth.DEG_TO_RAD);
    }

    /** Light where this arm of his is, raised or hanging, as it goes and as it comes: one packet to each soul who sees it. */
    static void light(ServerLevel server, Nnoitra his, Nnoitra.Arm arm) {
        Vec3 at = his.position().add(aside(arm, Vec3.directionFromRotation(0.0F, his.getYRot())).scale(his.getBbWidth()));
        SpiritSenses.particles(server, ParticleTypes.END_ROD, at.x, at.y + his.getBbHeight() * (his.windingUp() ? 1.1 : 0.6),
                at.z, 12, 0.2, 0.4, 0.2, 0.02);
    }

    /**
     * Boots this foe, whom his blow has just hurt, straight away from him, to land back under his blade. Not one past the
     * clear ring, held by a Bakudō (a Negación lets no blow land), mounted or never knocked back; nor unless all the way is
     * open, over floor and ends on his ground. Whether he did.
     */
    static boolean shove(ServerLevel server, Nnoitra his, LivingEntity foe) {
        Vec3 way = foe.position().subtract(his.position()).multiply(1.0, 0.0, 1.0).normalize().scale(SHOVE_WAY);
        // The shared check follows three steps: a third of the way each, it asks for floor along all of it.
        if (off(his, foe) > CLEAR || BakudoEffect.held(foe) || foe.isPassenger()
                || foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0
                || !his.mayLand(server, foe.position().add(way))
                || !IntStream.rangeClosed(1, 8).allMatch(i -> server.noCollision(foe, foe.getBoundingBox()
                        .move(way.scale(i / 8.0))))
                || !VisoredEvents.safeOutward(server, foe, way.scale(1.0 / 3.0))) {
            return false;
        }
        foe.knockback(SHOVE, -way.x, -way.z);
        foe.hurtMarked = true;
        SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_KNOCKBACK, his.getSoundSource(), 1.0F, 0.7F, false);
        return true;
    }

    /** Shows this over his sweep's arc about this level way, this high, from the clear ring's edge out. */
    static void trace(ServerLevel server, Nnoitra his, Vec3 way, double up, ParticleOptions mote) {
        trace(server, his, way, ARC, CLEAR, REACH, up, mote);
    }

    /** Shows his motes low over each quarter circle that an arm he still has will cut, once: none on a side cut open. */
    static void tell(ServerLevel server, Nnoitra his, Vec3 way) {
        Stream.of(Nnoitra.Arm.values()).filter(his::raises).map(arm -> aside(arm, way)).distinct()
                .forEach(middle -> trace(server, his, middle, STROKE_ARC, 1.0, STROKE_REACH, 0.3, MOTE));
    }

    /** Shows this over so wide an arc about this level way, this high, from this near him out, each line short of a wall. */
    static void trace(ServerLevel server, NamedEspada his, Vec3 way, float arc, double near, double reach, double up,
                      ParticleOptions mote) {
        Vec3 from = his.position().add(0.0, up, 0.0);
        int gaps = Math.max(1, Math.round(arc / GAP));
        for (int i = 0; i <= gaps; i++) {
            Vec3 line = way.normalize().yRot(arc * ((float) i / gaps - 0.5F) * Mth.DEG_TO_RAD);
            Vec3 end = SpiritClip.clip(server, new ClipContext(from, from.add(line.scale(reach)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
            for (double out = near; out < end.distanceTo(from) + 1.0E-3; out++) {
                Vec3 at = from.add(line.scale(out));
                SpiritSenses.particles(server, mote, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
