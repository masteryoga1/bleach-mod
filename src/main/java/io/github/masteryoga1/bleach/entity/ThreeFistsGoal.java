package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy's fist in his last rage: three blows in one run, each ring laid where the soul he marked stands then. So one that
 * keeps running is never struck, and one that stands is, once, however many find it. The third leaves him bent, both hands
 * in the floor, where a blow does him more harm ({@link Yammy#hurt}). His anger shortens none of it. Public for the tests.
 */
public final class ThreeFistsGoal extends WindUpGoal {
    /** The ticks the first ring lies before its fist falls, and each after it, laid as the one before falls. */
    private static final int FIRST = 18, NEXT = 14;
    /** How far over his feet or under them his foe may be, and each blow's reach up out of its ring: he has no stamp now. */
    private static final double HIGH = 10.0;
    private final Yammy yammy;
    /** Whom the run has harmed, whom he marked as it began, how many fists are to fall, and where the next one's ring is. */
    private final List<LivingEntity> struck = new ArrayList<>();
    private LivingEntity marked;
    private int left;
    private Vec3 place = Vec3.ZERO;

    ThreeFistsGoal(Yammy yammy) {
        super(yammy, BleachConfig.YAMMY_LAST_FIST_SECONDS, () -> FIRST);
        this.yammy = yammy;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        Vec3 off = target.position().subtract(yammy.position());
        return yammy.raging() && off.horizontalDistance() <= YammyFistGoal.IRA_WITHIN && Math.abs(off.y) <= HIGH;
    }

    @Override
    protected void begins() {
        marked = yammy.getTarget() != null ? yammy.getTarget() : yammy;
        struck.clear();
        left = 3;
        lay();
    }

    /** Turns to the soul he marked and lays a ring under it, at his own feet too; or, if it has run past his reach, there. */
    private void lay() {
        Vec3 here = yammy.position(), off = marked.position().subtract(here);
        double share = Math.min(1.0, YammyFistGoal.IRA_WITHIN / Math.max(1.0E-3, off.horizontalDistance()));
        relock(off);
        place = YammyFistGoal.floor(yammy, here.add(off.multiply(share, 1.0, share)), HIGH + 2.0);
        yammy.setAct(Yammy.FIST, place);
        SpiritSenses.play(yammy, ModSounds.YAMMY_FIST.get(), yammy.getSoundSource(), 1.5F, 1.0F, false);
    }

    /** The soul he marked dead or gone, or no foe left him, ends the run too; bent, he stays so whatever they do. */
    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && (yammy.act() == Yammy.BENT || yammy.getTarget() != null && marked.isAlive()
                && marked.level() == yammy.level());
    }

    @Override
    protected boolean goesOn(int ticks) {
        return true;
    }

    @Override
    protected void winds(int ticks) {
        yammy.setAct(yammy.act(), place);
        if (yammy.act() == Yammy.FIST) {
            YammyFistGoal.ring(yammy, place, YammyFistGoal.IRA_RING, 28, ticks < FIRST ? ticks : (ticks - FIRST) % NEXT);
        }
    }

    @Override
    protected void follows(int ticks, Vec3 way) {
        if (yammy.act() == Yammy.FIST && ticks % NEXT == 0) {
            loose(way);
        }
    }

    /** One fist falls, and the next is told; or, it being the last, he is bent as long as his fist sticks, angry or not. */
    @Override
    protected void loose(Vec3 way) {
        ServerLevel server = (ServerLevel) yammy.level();
        struck.addAll(YammyFistGoal.strike(yammy, AaronieroArts.chest(yammy), place, YammyFistGoal.IRA_RING, HIGH,
                YammyFistGoal.BLOW, (float) BleachConfig.get(BleachConfig.YAMMY_LAST_FIST_DAMAGE),
                struck.toArray(new LivingEntity[0])));
        SpiritSenses.particles(server, ParticleTypes.POOF, place.x, place.y + 0.2, place.z, 30, 1.25, 0.1, 1.25, 0.05);
        SpiritSenses.play(yammy, SoundEvents.GENERIC_BIG_FALL, yammy.getSoundSource(), 2.0F, 0.5F, false);
        if (--left > 0) {
            lay();
            return;
        }
        yammy.setAct(Yammy.BENT, place);
        yammy.freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DRIVEN_TICKS);
    }
}
