package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What Aaroniero's arts do as he looses them ({@link Aaroniero#wave}, {@link Aaroniero#lash}, {@link Aaroniero#thrust}):
 * each strikes once, as a shot, whom his Cero would, in the open from his chest. They are spray, sound and harm: no water
 * is placed. Lengths are at his size of 1. The wave and the thrust are Nejibana's, whoever holds it: a soul's come here too
 * ({@code Whirl}), with a reach and a harm of its own. Server side.
 */
public final class AaronieroArts {
    /** The reach of his wave and his lash, their foe's nearness, a step short of that, and the same for his thrust. */
    static final double REACH = 6.0, WITHIN = 5.0, THRUST_REACH = 7.0, THRUST_WITHIN = 6.0;
    /** The wave's arc, in degrees: under half a turn, so it reaches nothing beside or behind him. */
    private static final float WAVE_ARC = 140.0F;
    /** How far to each side of the thrust's line, over it and under it, a body is met. */
    private static final float THRUST_WIDTH = 0.4F;
    /**
     * His chest's height, the same released, as his foes stand on the ground; and how hard the first two throw a creature
     * away from him, twice a plain blow's, and up: over a block and a half.
     */
    private static final double CHEST = 1.1, THROW = 0.8, LIFT = 0.5;
    /** How each strikes, quiet as a Bala: all it meets, or the first alone. */
    private static final CeroBeam.Kind WAVE = new CeroBeam.Kind(Aaroniero.NEJIBANA_DAMAGE, true, Integer.MAX_VALUE),
            LASH = new CeroBeam.Kind(Aaroniero.GLOTONERIA_DAMAGE, true, Integer.MAX_VALUE),
            THRUST = new CeroBeam.Kind(Aaroniero.NEJIBANA_DAMAGE, true, 1);
    /** The degrees between the lines those two are seen as, and the bursts on each. */
    private static final float LINE_GAP = 24.0F;
    private static final int LINE_STEPS = 3;

    private AaronieroArts() {
    }

    /** Nejibana's wave, level about this way, for this harm; {@code throwing} is whether it moves whom it hurts. */
    public static List<LivingEntity> wave(LivingEntity his, Vec3 way, double reach, float damage, boolean throwing) {
        if (!(his.level() instanceof ServerLevel server) || way.x * way.x + way.z * way.z < 1.0E-6) {
            return List.of();
        }
        Vec3 axis = new Vec3(way.x, 0.0, way.z).normalize();
        List<LivingEntity> struck = hurl(server, his, axis, WAVE_ARC, reach, WAVE, damage, throwing);
        show(server, his, axis, WAVE_ARC, reach, ParticleTypes.SPLASH, 12);
        his.swing(InteractionHand.MAIN_HAND, his instanceof Player);
        SpiritSenses.play(his, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, his.getSoundSource(), 1.0F, 0.8F, false);
        return struck;
    }

    static List<LivingEntity> lash(Aaroniero his) {
        if (!(his.level() instanceof ServerLevel server)) {
            return List.of();
        }
        double reach = REACH * his.getScale();
        // About a line straight up: about a level one, a whole turn's cosine may round to lose what is straight behind him.
        List<LivingEntity> struck = hurl(server, his, new Vec3(0, 1, 0), 360.0F, reach, LASH,
                (float) BleachConfig.get(BleachConfig.AARONIERO_LASH_DAMAGE), true);
        show(server, his, new Vec3(0.0, 0.0, 1.0), 360.0F, reach, ParticleTypes.SWEEP_ATTACK, 1);
        SpiritSenses.play(his, SoundEvents.PLAYER_ATTACK_SWEEP, his.getSoundSource(), 1.0F, 0.6F, false);
        return struck;
    }

    /** Nejibana's thrust from here along this way, for this harm. */
    public static List<LivingEntity> thrust(LivingEntity his, Vec3 from, Vec3 way, double reach, float damage) {
        if (!(his.level() instanceof ServerLevel server)) {
            return List.of();
        }
        CeroBeam.Shot shot = CeroBeam.fire(server, his, standIn(server, from), from, way,
                new CeroBeam.Spec(damage, reach, THRUST_WIDTH, 0.0F, 0.0F, 0, 0.0F, 0, 1, 0, false), THRUST);
        for (int step = 1; step <= THRUST_REACH; step++) {
            Vec3 at = from.lerp(shot.to(), step / THRUST_REACH);
            SpiritSenses.particles(server, ParticleTypes.SPLASH, at.x, at.y, at.z, 8, 0.15, 0.15, 0.15, 0.1);
        }
        his.swing(InteractionHand.MAIN_HAND, his instanceof Player);
        SpiritSenses.play(his, SoundEvents.TRIDENT_HIT, his.getSoundSource(), 1.0F, 0.8F, false);
        return shot.struck();
    }

    /**
     * Strikes each creature in this arc about this axis that his Cero would, in the open from his chest
     * ({@link CeroBeam#inCone}), and flings each it hurts away from him and up, less by what the creature resists. Returns
     * those, nearest first. A soul's moves them by that alone, not by the nudge of a blow too, and a player over no edge.
     */
    private static List<LivingEntity> hurl(ServerLevel server, LivingEntity his, Vec3 axis, float arc, double reach,
                                           CeroBeam.Kind kind, float damage, boolean throwing) {
        Vec3 chest = chest(his);
        DamageSource source = CeroBeam.sourceOf(server, his, standIn(server, chest), kind);
        List<LivingEntity> struck = new ArrayList<>();
        for (LivingEntity target : CeroBeam.inCone(server, his, chest, axis, reach, arc)) {
            Vec3 moved = target.getDeltaMovement();
            if (!target.hurt(source, damage)) {
                continue;
            }
            if (his instanceof Player) {
                target.setDeltaMovement(moved);
            }
            if (throwing && his instanceof Player && target instanceof Player) {
                HarribelArts.safePush(server, target, target.position().subtract(his.position()), THROW);
            } else if (throwing) {
                fling(his, target);
            }
            struck.add(target);
        }
        return struck;
    }

    /** Throws this creature away from him and up. A knockback alone lifts only what stands on the ground, and by less. */
    static void fling(LivingEntity his, LivingEntity target) {
        target.knockback(THROW, his.getX() - target.getX(), his.getZ() - target.getZ());
        Vec3 thrown = target.getDeltaMovement();
        double lift = LIFT * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        target.setDeltaMovement(thrown.x, Math.max(thrown.y, lift), thrown.z);
        target.hurtMarked = true;
    }

    /** Shows an art over this arc about this way: lines of these bursts from his chest, each short of a wall. */
    private static void show(ServerLevel server, LivingEntity his, Vec3 way, float arc, double reach, ParticleOptions burst,
                             int count) {
        Vec3 chest = chest(his);
        int gaps = Math.round(arc / LINE_GAP);
        for (int i = 0; i <= gaps; i++) {
            Vec3 line = way.yRot(arc * ((float) i / gaps - 0.5F) * Mth.DEG_TO_RAD).scale(reach);
            Vec3 end = SpiritClip.clip(server, new ClipContext(chest, chest.add(line), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
            for (int step = 1; step <= LINE_STEPS; step++) {
                Vec3 at = chest.lerp(end, (double) step / LINE_STEPS);
                SpiritSenses.particles(server, burst, at.x, at.y, at.z, count, 0.4, 0.5, 0.4, 0.2);
            }
        }
    }

    /** Where every art of his strikes from. */
    static Vec3 chest(LivingEntity his) {
        return his.position().add(0.0, CHEST * his.getScale(), 0.0);
    }

    /** As Grimmjow's claws: the art and not his hand is what a shield meets, a marker never added. */
    public static Marker standIn(ServerLevel server, Vec3 at) {
        Marker art = new Marker(EntityType.MARKER, server);
        art.setPos(at);
        return art;
    }
}
