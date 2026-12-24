package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Yammy's fist: his arm goes up, and a ring of dust on the floor shows where it will fall, about where his foe stood as it
 * began. The ring follows nobody, so the way out is to step out of it. Struck or not, the fist then sticks in the floor and
 * he stands bent over it, open. Public for the tests.
 */
public final class YammyFistGoal extends WindUpGoal {
    /** How near his foe must be as he begins, and the ring's radius; and both as Ira, wide as he is. */
    public static final double WITHIN = 3.5, RING = 1.8, IRA_WITHIN = 7.0, IRA_RING = 2.5;
    /** How near Ira's own middle the ring's may lie: under him, within a block of it, his fist finds nobody. */
    private static final double IRA_NEAREST = 3.5;
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Yammy.FIST_DAMAGE, true, Integer.MAX_VALUE);
    private final Yammy yammy;
    /** The ring's middle, on the floor: kept here, for he drops the one he shows as his wind-up ends. */
    private Vec3 place = Vec3.ZERO;

    YammyFistGoal(Yammy yammy) {
        super(yammy, BleachConfig.YAMMY_FIST_SECONDS, () -> windUp(yammy));
        this.yammy = yammy;
    }

    /** The config's, and a fifth longer as Ira: 24 by default. */
    private static int windUp(Yammy yammy) {
        int ticks = BleachConfig.get(BleachConfig.YAMMY_FIST_WIND_UP_TICKS);
        return yammy.great() ? ticks + ticks / 5 : ticks;
    }

    /** The man's of these, or Ira's. */
    private double by(double man, double ira) {
        return yammy.great() ? ira : man;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return yammy.distanceTo(target) <= by(WITHIN, IRA_WITHIN);
    }

    /** Angry, he waits and winds up a quarter less. */
    @Override
    protected int holds(int ticks) {
        return yammy.angry() ? ticks - ticks / 4 : ticks;
    }

    /**
     * Lays the ring on the floor under his foe, as far down as he reaches if it is in the air. As Ira, about one nearer than
     * he may strike, it lies that far out on the line to it, or before him if it is at his very middle: he faces that way.
     */
    @Override
    protected void begins() {
        Vec3 at = (yammy.getTarget() != null ? yammy.getTarget() : yammy).position();
        double near = IRA_NEAREST - at.subtract(yammy.position()).horizontalDistance();
        if (yammy.great() && near > 0.0) {
            at = at.add(Vec3.directionFromRotation(0.0F, yammy.yBodyRot).scale(near));
        }
        place = SpiritClip.clip(yammy.level(), new ClipContext(at, at.subtract(0.0, by(4.0, 7.5), 0.0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
        yammy.setAct(Yammy.FIST, place);
        SpiritSenses.play(yammy, ModSounds.YAMMY_FIST.get(), yammy.getSoundSource(), 1.5F, 1.0F, false);
    }

    /** Until it falls, his foe dead, gone or let go ends it too. Once it is down it sticks, whomever it met. */
    @Override
    public boolean canContinueToUse() {
        LivingEntity foe = yammy.getTarget();
        return super.canContinueToUse() && (yammy.act() == Yammy.DRIVEN || foe != null && foe.isAlive());
    }

    @Override
    protected boolean goesOn(int ticks) {
        return yammy.act() == Yammy.DRIVEN;
    }

    /** Tells the ring again from where he is now, for a shove moves him and never it; and shows it until the fist falls. */
    @Override
    protected void winds(int ticks) {
        yammy.setAct(yammy.act(), place);
        int motes = yammy.act() == Yammy.FIST && ticks % 4 == 0 ? (int) by(20, 28) : 0;
        for (int i = 0; i < motes; i++) {
            Vec3 at = place.add(Vec3.directionFromRotation(0.0F, i * 360.0F / motes).scale(by(RING, IRA_RING)));
            SpiritSenses.particles((ServerLevel) yammy.level(), ResurreccionEvents.dust(Yammy.ROW.look().bladeColour()),
                    at.x, at.y + 0.1, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Strikes once whom his Cero would, its middle in the ring and in the open from it, and flings it. No block breaks. */
    @Override
    protected void loose(Vec3 way) {
        ServerLevel server = (ServerLevel) yammy.level();
        // It comes from his chest, so that a shield raised to him turns it.
        Vec3 chest = AaronieroArts.chest(yammy);
        DamageSource source = CeroBeam.sourceOf(server, yammy, AaronieroArts.standIn(server, chest), BLOW);
        float damage = (float) by(BleachConfig.get(BleachConfig.YAMMY_FIST_DAMAGE),
                BleachConfig.get(BleachConfig.YAMMY_IRA_FIST_DAMAGE));
        double radius = by(RING, IRA_RING), dust = radius / 2.0;
        // From just over the floor, about a line straight up, as Aaroniero's lash. It finds a box by its nearest point.
        List<LivingEntity> struck = CeroBeam.inCone(server, yammy, place.add(0.0, 0.5, 0.0), new Vec3(0, 1, 0), radius,
                360.0F);
        struck.removeIf(each -> each.position().subtract(place).horizontalDistance() > radius || !each.hurt(source, damage));
        struck.forEach(each -> AaronieroArts.fling(yammy, each));
        yammy.setAct(Yammy.DRIVEN, place);
        yammy.freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DRIVEN_TICKS) / (yammy.angry() ? 2 : 1);
        SpiritSenses.particles(server, ParticleTypes.POOF, place.x, place.y + 0.2, place.z, 30, dust, 0.1, dust, 0.05);
        SpiritSenses.play(yammy, SoundEvents.GENERIC_BIG_FALL, yammy.getSoundSource(), 2.0F, 0.5F, false);
    }
}
