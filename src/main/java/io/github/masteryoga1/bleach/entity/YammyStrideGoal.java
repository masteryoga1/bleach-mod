package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * Ira's walk: slowly, straight at his foe and by no path, for a body 5 wide drifts off one and is long in finding it. As
 * long as he has a living foe this holds his feet and his eyes, though he stands, so of all his goals only his arts' get a
 * turn. With none he walks to his post if he is off his ground, or strolls on it, the same way; away from home he stands.
 * Public for the tests.
 */
public final class YammyStrideGoal extends Goal {
    /** His pace at a foe, with none, and at one in his last rage, as shares of his speed: 3.5 blocks a second, 2 and 5.6. */
    private static final double PACE = 0.71, STROLL = 0.54, RAGE = 0.82;
    /**
     * How far off his side he stops, so that his last step leaves over 1.3 to his foe, and that in his fist's reach; and off
     * one this far over his feet, whom no fist of his finds: there his Cero may, which asks for 6 blocks across.
     */
    private static final double SHORT = 2.0, SHORT_OF_HIGH = 5.0, HIGH = 3.0;
    /** The ticks he pushes at what he cannot step over before he stands, and how long he stands before he tries again. */
    private static final int GIVES_UP = 40, RESTS = 100;
    private final Yammy yammy;
    /** Where he walks with no foe, or null. */
    @Nullable
    private Vec3 spot;
    private Vec3 was = Vec3.ZERO;
    /** For how many ticks something has held him where he was, and the game time he walks again. */
    private int held;
    private long walksAt;

    YammyStrideGoal(Yammy yammy) {
        this.yammy = yammy;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    /** This place, or the nearest across the ground that is so far inside these columns: half his width, so his feet are. */
    public static Vec3 inside(BoundingBox ground, Vec3 place, double half) {
        return new Vec3(Mth.clamp(place.x, ground.minX() + half, ground.maxX() + 1 - half), place.y,
                Mth.clamp(place.z, ground.minZ() + half, ground.maxZ() + 1 - half));
    }

    private boolean home() {
        return yammy.level().dimension() == BleachWorlds.HUECO_MUNDO;
    }

    private boolean fights() {
        return yammy.getTarget() != null && yammy.getTarget().isAlive();
    }

    /** At home his post, if he is off his ground, else some of the time a place on it up to 8 blocks from him each way. */
    @Nullable
    private Vec3 stroll() {
        if (!home() || yammy.level().getGameTime() < walksAt) {
            return null;
        }
        if (!yammy.isWithinRestriction(yammy.blockPosition())) {
            return Yammy.ROW.ground().post();
        }
        return yammy.getRandom().nextInt(reducedTickDelay(120)) != 0 ? null : inside(Yammy.ROW.ground().box(), yammy
                .position().add(yammy.getRandom().nextInt(17) - 8.0, 0.0, yammy.getRandom().nextInt(17) - 8.0),
                yammy.getBbWidth() / 2.0);
    }

    @Override
    public boolean canUse() {
        spot = yammy.great() && !fights() ? stroll() : null;
        return canContinueToUse();
    }

    @Override
    public boolean canContinueToUse() {
        return yammy.great() && (fights() || spot != null);
    }

    @Override
    public void tick() {
        LivingEntity foe = fights() ? yammy.getTarget() : null;
        Vec3 here = yammy.position(), to = foe != null ? foe.position() : spot;
        if (to == null) {
            return;
        }
        yammy.getLookControl().setLookAt(to.x, foe != null ? foe.getEyeY() : yammy.getEyeY(), to.z);
        double half = yammy.getBbWidth() / 2.0, off = Math.max(Math.abs(to.x - here.x), Math.abs(to.z - here.z)) - half;
        boolean near = foe != null && off <= (to.y - here.y > HIGH ? SHORT_OF_HIGH : SHORT);
        if (home()) {
            to = inside(Yammy.ROW.ground().box(), to, half);
        }
        // What he only brushes past does not stop him: he slides along it.
        held = yammy.horizontalCollision && here.distanceToSqr(was) < 1.0E-3 ? held + 1 : 0;
        was = here;
        long now = yammy.level().getGameTime();
        if (held >= GIVES_UP) {
            held = 0;
            walksAt = now + RESTS;
        }
        if (near || now < walksAt || to.subtract(here).horizontalDistance() < 0.5) {
            spot = null;
        } else {
            // Told again each tick, for one is all it lasts; and at his own height, or he would jump at a foe over him.
            yammy.getMoveControl().setWantedPosition(to.x, here.y, to.z, foe == null ? STROLL : yammy.raging() ? RAGE : PACE);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
