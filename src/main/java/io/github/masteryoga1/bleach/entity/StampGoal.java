package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Ira's stamp: he rears up, and a ring of dust about his middle shows how far it will reach. It is for the soul under him,
 * where his fist does not fall, and for one in the air close about him. It is an opening too: struck often enough before it
 * lands, he goes over backwards and it never does ({@link Yammy#hurt}). His anger shortens neither its wait nor its wind-up:
 * {@link #holds} cannot tell the two apart, and who is slowed under him needs all of that one. Public for the tests.
 */
public final class StampGoal extends WindUpGoal {
    /** How near his middle his foe must be, how high over his feet; the ring's radius, and the blow's reach up out of it. */
    public static final double WITHIN = 5.0, HIGH = 10.0, RING = 6.0, REACH = 12.0;
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Yammy.STAMP_DAMAGE, true, Integer.MAX_VALUE);
    private final Yammy yammy;
    private Vec3 place = Vec3.ZERO;

    StampGoal(Yammy yammy) {
        super(yammy, BleachConfig.YAMMY_STAMP_SECONDS, () -> BleachConfig.get(BleachConfig.YAMMY_STAMP_WIND_UP_TICKS));
        this.yammy = yammy;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        Vec3 off = target.position().subtract(yammy.position());
        // One over his fist's reach, as far out as his Cero begins at: nothing else of his would answer it there.
        double within = off.y > YammyFistGoal.IRA_RING ? RING : WITHIN;
        return yammy.great() && !yammy.raging() && off.horizontalDistance() <= within && Math.abs(off.y) <= HIGH;
    }

    /** His ring lies about his own feet, so there is no offset from them to sync. */
    @Override
    protected void begins() {
        place = yammy.position();
        yammy.setAct(Yammy.STAMP, null);
        SpiritSenses.play(yammy, ModSounds.YAMMY_STAMP.get(), yammy.getSoundSource(), 2.0F, 1.0F, false);
    }

    /** His foe dead, gone or let go ends it, as his fist; one that has only run does not. */
    @Override
    public boolean canContinueToUse() {
        LivingEntity foe = yammy.getTarget();
        return super.canContinueToUse() && foe != null && foe.isAlive();
    }

    @Override
    protected void winds(int ticks) {
        YammyFistGoal.ring(yammy, place, RING, 48, ticks);
    }

    /** Throws whom it harms straight up, under 2 blocks: any push across could send it off the edge of his floor. */
    @Override
    protected void loose(Vec3 way) {
        YammyFistGoal.strike(yammy, AaronieroArts.chest(yammy), place, RING, REACH, BLOW,
                (float) BleachConfig.get(BleachConfig.YAMMY_STAMP_DAMAGE))
                .forEach(each -> each.setDeltaMovement(0.0, each.getDeltaMovement().y, 0.0));
        SpiritSenses.particles((ServerLevel) yammy.level(), ParticleTypes.POOF, place.x, place.y + 0.2, place.z, 80, 3.0, 0.1,
                3.0, 0.05);
        SpiritSenses.play(yammy, SoundEvents.GENERIC_BIG_FALL, yammy.getSoundSource(), 3.0F, 0.4F, false);
    }
}
