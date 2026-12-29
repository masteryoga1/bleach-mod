package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.phys.Vec3;

/** A Quincy mob that fights with the Cross, whoever it is loyal to: what its archery ({@link QuincyBowGoal}) and its look ask of it. */
public interface QuincyArcher extends RangedAttackMob {
    /** Whether it would shoot this creature now. */
    boolean wantsToShoot(LivingEntity target);

    /** Ticks to wait after a shot before drawing again. */
    int shotInterval();

    /** Nearer than this, the archer backs away from its target. */
    float minRange();

    /** Farther than this, the archer walks in towards its target. */
    float maxRange();

    /** Whether Blut Vene shows on it, on either side. */
    boolean veneShown();

    /**
     * Looses a Heilig Pfeil from the archer's eyes at the target: at a Hollow's mask, or the middle of anything
     * else, led by how far the target will have moved while the arrow flies. Server side.
     */
    static void loose(Mob archer, LivingEntity target, float damage, float inaccuracy) {
        if (archer.level().isClientSide) {
            return;
        }
        Vec3 eye = archer.getEyePosition();
        Vec3 aim = target instanceof Hollow hollow ? HollowMask.maskCenter(hollow) : target.getBoundingBox().getCenter();
        Vec3 motion = target.getDeltaMovement();
        if (target.onGround()) {
            // Standing on the ground, it is not falling, whatever gravity's pull on its motion says.
            motion = new Vec3(motion.x, 0.0, motion.z);
        }
        aim = aim.add(motion.scale(eye.distanceTo(aim) / QuincyNpc.ARROW_SPEED));
        HeiligPfeil.launch(archer.level(), archer, eye, aim.subtract(eye), 1.0F, damage, 0, QuincyNpc.ARROW_SPEED, inaccuracy);
        SpiritSenses.play(archer, ModSounds.HEILIG_PFEIL_FIRE.get(), archer.getSoundSource(), 1.0F,
                0.9F + archer.getRandom().nextFloat() * 0.2F, false);
    }
}
