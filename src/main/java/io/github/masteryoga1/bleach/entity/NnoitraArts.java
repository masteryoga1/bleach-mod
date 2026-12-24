package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import io.github.masteryoga1.bleach.soul.VisoredEvents;
import java.util.List;
import java.util.stream.IntStream;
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
 * Nnoitra's great sweep, and the boot that sends a foe back under it: lengths in blocks, the same whatever his size, so that
 * a player learns them once.
 */
public final class NnoitraArts {
    /** The clear ring about his middle, how far his sweep reaches, and how far off a foe may stand as he begins it. */
    public static final double CLEAR = 2.5, REACH = 5.5, WITHIN = 6.0;
    /** The sweep's arc, in degrees: all about him but the hundred at his back. */
    private static final float ARC = 260.0F;
    /** What his blade strikes with, thrown too. */
    static final CeroBeam.Kind SWEEP = new CeroBeam.Kind(Nnoitra.SWEEP_DAMAGE, true, Integer.MAX_VALUE);
    /** The sweep's tell, and how many gaps are between the lines it is traced in. */
    static final ParticleOptions MOTE = new DustParticleOptions(Vec3.fromRGB24(Nnoitra.GOLD).toVector3f(), 1.0F);
    private static final int GAPS = 10;
    /** How hard his boot throws, and the way that must be open for it: his blow's own 2 blocks and the 2 it adds. */
    private static final double SHOVE = 0.6, SHOVE_WAY = 4.0;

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

    /** Shows this over the arc about this level way, this high, from the clear ring's edge out, each line short of a wall. */
    static void trace(ServerLevel server, Nnoitra his, Vec3 way, double up, ParticleOptions mote) {
        Vec3 from = his.position().add(0.0, up, 0.0);
        for (int i = 0; i <= GAPS; i++) {
            Vec3 line = way.normalize().yRot(ARC * ((float) i / GAPS - 0.5F) * Mth.DEG_TO_RAD);
            Vec3 end = SpiritClip.clip(server, new ClipContext(from, from.add(line.scale(REACH)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
            for (double out = CLEAR; out < end.distanceTo(from) + 1.0E-3; out++) {
                Vec3 at = from.add(line.scale(out));
                SpiritSenses.particles(server, mote, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
