package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.Bala;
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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Yammy's fist: his arm goes up, and a ring of dust on the floor shows where it will fall, about where his foe stood as it
 * began. The ring follows nobody, so the way out is to step out of it. Struck or not, the fist then sticks in the floor and
 * he stands bent over it, open. At a foe out of its reach Ira draws it back as long, on the same wait, and throws a Bala from
 * it at such a ring, unless a wall or a Dankū on the way stops that; and nothing of his sticks. Public for the tests.
 */
public final class YammyFistGoal extends WindUpGoal {
    /** How near his foe must be as he begins, and the ring's radius; and both as Ira, wide as he is. */
    public static final double WITHIN = 3.5, RING = 1.8, IRA_WITHIN = 7.0, IRA_RING = 2.5;
    /** How far off it may be for Ira's Bala. */
    public static final double IRA_FAR = 24.0;
    /** How near Ira's own middle the ring's may lie: under him, within a block of it, his fist finds nobody. */
    private static final double IRA_NEAREST = 3.5;
    static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Yammy.FIST_DAMAGE, true, Integer.MAX_VALUE);
    private static final CeroBeam.Kind BALA = new CeroBeam.Kind(Bala.DAMAGE, true, Integer.MAX_VALUE);
    private final Yammy yammy;
    /** The ring's middle, on the floor: kept here, for he drops the one he shows as his wind-up ends. */
    private Vec3 place = Vec3.ZERO;
    /** Whether it is the Bala he winds up to. */
    private boolean far;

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

    /** The Bala is for a foe far off across the floor: for one in the air over him his stamp is told. */
    @Override
    protected boolean mayBegin(LivingEntity target) {
        double across = target.position().subtract(yammy.position()).horizontalDistance();
        // In his last rage his Bala alone: nearer than that his fist is ThreeFistsGoal's.
        return yammy.distanceTo(target) <= by(WITHIN, across > IRA_WITHIN ? IRA_FAR : yammy.raging() ? -1.0 : IRA_WITHIN);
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
        far = yammy.great() && near < IRA_NEAREST - IRA_WITHIN;
        if (yammy.great() && near > 0.0) {
            at = at.add(Vec3.directionFromRotation(0.0F, yammy.yBodyRot).scale(near));
        }
        place = floor(yammy, at, far ? IRA_FAR : by(4.0, 7.5));
        yammy.setAct(far ? Yammy.THROWN : Yammy.FIST, place);
        SpiritSenses.play(yammy, ModSounds.YAMMY_FIST.get(), yammy.getSoundSource(), 1.5F, 1.0F, false);
    }

    /** The floor under this place, or this far down in the air. */
    static Vec3 floor(Yammy yammy, Vec3 at, double down) {
        return SpiritClip.clip(yammy.level(), new ClipContext(at, at.subtract(0.0, down, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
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
        if (yammy.act() != Yammy.DRIVEN) {
            ring(yammy, place, by(RING, IRA_RING), (int) by(20, 28), ticks);
        }
    }

    /** Shows a ring of so many motes on the floor, each fourth tick, to those who see spirits. */
    static void ring(Yammy yammy, Vec3 place, double radius, int motes, int ticks) {
        for (int i = 0; ticks % 4 == 0 && i < motes; i++) {
            Vec3 at = place.add(Vec3.directionFromRotation(0.0F, i * 360.0F / motes).scale(radius));
            SpiritSenses.particles((ServerLevel) yammy.level(), ResurreccionEvents.dust(Yammy.ROW.look().bladeColour()),
                    at.x, at.y + 0.1, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** Strikes once whom his Cero would, its middle in the ring and in the open from it, and flings it. No block breaks. */
    static List<LivingEntity> strike(Yammy yammy, Vec3 from, Vec3 place, double radius, double high, CeroBeam.Kind kind,
                                     float damage, LivingEntity... spared) {
        ServerLevel server = (ServerLevel) yammy.level();
        // It comes from this point of his, so that a shield raised to him turns it.
        DamageSource source = CeroBeam.sourceOf(server, yammy, AaronieroArts.standIn(server, from), kind);
        // From just over the floor, about a line straight up, as Aaroniero's lash. It finds a box by its nearest point.
        List<LivingEntity> struck = CeroBeam.inCone(server, yammy, place.add(0.0, 0.5, 0.0), new Vec3(0, 1, 0), high,
                360.0F);
        struck.removeIf(each -> each.position().subtract(place).horizontalDistance() > radius
                || List.of(spared).contains(each) || !each.hurt(source, damage));
        struck.forEach(each -> AaronieroArts.fling(yammy, each));
        return struck;
    }

    /** Strikes, and his fist sticks where it fell; or throws his Bala, and he is free. */
    @Override
    protected void loose(Vec3 way) {
        ServerLevel server = (ServerLevel) yammy.level();
        if (far) {
            toss(server);
            return;
        }
        float damage = (float) by(BleachConfig.get(BleachConfig.YAMMY_FIST_DAMAGE),
                BleachConfig.get(BleachConfig.YAMMY_IRA_FIST_DAMAGE));
        double radius = by(RING, IRA_RING), dust = radius / 2.0;
        strike(yammy, AaronieroArts.chest(yammy), place, radius, radius, BLOW, damage);
        yammy.setAct(Yammy.DRIVEN, place);
        yammy.freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DRIVEN_TICKS) / (yammy.angry() ? 2 : 1);
        SpiritSenses.particles(server, ParticleTypes.POOF, place.x, place.y + 0.2, place.z, 30, dust, 0.1, dust, 0.05);
        SpiritSenses.play(yammy, SoundEvents.GENERIC_BIG_FALL, yammy.getSoundSource(), 2.0F, 0.5F, false);
    }

    /** A line from his fist to the ring, which strikes nobody on its way; past every wall and Dankū, it bursts there. */
    private void toss(ServerLevel server) {
        Vec3 fist = yammy.balaMuzzle();
        HitResult wall = SpiritClip.clip(server, new ClipContext(fist, place.add(0.0, 0.5, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).block();
        // One it outweighs shatters, as at any Bala.
        DankuWall.Meeting held = DankuWall.meet(server, fist, wall.getLocation(), yammy, DankuWall.Art.BALA);
        Vec3 end = held != null ? held.at() : wall.getLocation();
        if (held == null && wall.getType() == HitResult.Type.MISS) {
            strike(yammy, fist, place, IRA_RING, IRA_RING, BALA,
                    (float) BleachConfig.get(BleachConfig.YAMMY_THROWN_BALA_DAMAGE));
        }
        CeroBeam.trace(server, yammy, new CeroBeam.Shot(fist, end, false, false, List.of(), 0), 0.5F, Bala.COLOUR,
                Bala.TRACE_TICKS);
        SpiritSenses.particles(server, ParticleTypes.POOF, end.x, end.y, end.z, 30, 0.8, 0.2, 0.8, 0.05);
        SpiritSenses.play(server, fist.x, fist.y, fist.z, ModSounds.BALA.get(), yammy.getSoundSource(), 2.0F, 0.7F, false);
    }
}
