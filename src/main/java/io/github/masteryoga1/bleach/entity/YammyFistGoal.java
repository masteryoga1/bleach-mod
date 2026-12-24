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
    /** How near his foe must be as he begins; and the ring's radius, the same whatever his size, so it is learnt once. */
    public static final double WITHIN = 3.5, RING = 1.8;
    private static final CeroBeam.Kind BLOW = new CeroBeam.Kind(Yammy.FIST_DAMAGE, true, Integer.MAX_VALUE);
    private final Yammy yammy;
    /** The ring's middle, on the floor: kept here, for he drops the one he shows as his wind-up ends. */
    private Vec3 place = Vec3.ZERO;

    YammyFistGoal(Yammy yammy) {
        super(yammy, BleachConfig.YAMMY_FIST_SECONDS, BleachConfig.YAMMY_FIST_WIND_UP_TICKS);
        this.yammy = yammy;
    }

    @Override
    protected boolean mayBegin(LivingEntity target) {
        return yammy.distanceTo(target) <= WITHIN;
    }

    /** Angry, he waits and winds up a quarter less. */
    @Override
    protected int holds(int ticks) {
        return yammy.angry() ? ticks - ticks / 4 : ticks;
    }

    /** Lays the ring on the floor under his foe, up to 4 blocks down if it is in the air. */
    @Override
    protected void begins() {
        Vec3 at = (yammy.getTarget() != null ? yammy.getTarget() : yammy).position();
        place = SpiritClip.clip(yammy.level(), new ClipContext(at, at.subtract(0.0, 4.0, 0.0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty())).block().getLocation();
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
        int motes = yammy.act() == Yammy.FIST && ticks % 4 == 0 ? 20 : 0;
        for (int i = 0; i < motes; i++) {
            Vec3 at = place.add(Vec3.directionFromRotation(0.0F, i * 360.0F / motes).scale(RING));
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
        float damage = (float) BleachConfig.get(BleachConfig.YAMMY_FIST_DAMAGE);
        // From just over the floor, about a line straight up, as Aaroniero's lash. It finds a box by its nearest point.
        List<LivingEntity> struck = CeroBeam.inCone(server, yammy, place.add(0.0, 0.5, 0.0), new Vec3(0, 1, 0), RING, 360.0F);
        struck.removeIf(each -> each.position().subtract(place).horizontalDistance() > RING || !each.hurt(source, damage));
        struck.forEach(each -> AaronieroArts.fling(yammy, each));
        yammy.setAct(Yammy.DRIVEN, place);
        yammy.freeAt = server.getGameTime() + BleachConfig.get(BleachConfig.YAMMY_DRIVEN_TICKS) / (yammy.angry() ? 2 : 1);
        SpiritSenses.particles(server, ParticleTypes.POOF, place.x, place.y + 0.2, place.z, 30, 0.9, 0.1, 0.9, 0.05);
        SpiritSenses.play(yammy, SoundEvents.GENERIC_BIG_FALL, yammy.getSoundSource(), 2.0F, 0.5F, false);
    }
}
