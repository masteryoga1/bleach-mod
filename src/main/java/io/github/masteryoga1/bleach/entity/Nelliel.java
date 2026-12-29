package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Nelliel Tu Odelschwanck as she was, the Tercera: little Nel grown up for a while, for a friend in dire need. She fights its
 * foe with the blade and Sonído, and before long releases Gamuza, "Utae", and is a centaur with a double lance. She swallows
 * a Cero fired at her friend and gives it back with one of her own, the Cero Doble; released, she throws the lance, the
 * Lanzador Verde. Moved by her friend's company ({@link io.github.masteryoga1.bleach.world.NelCompany}); nothing harms her.
 */
public class Nelliel extends NelFriend {
    /** What she is about beside her blade: throwing the lance, or a Cero swallowed and given back. */
    public enum Act { NONE, THROWS, SWALLOWS }

    /** How long she fights sealed; how long the lance is told, and is away once thrown; how long she holds a Cero. */
    public static final int SEALED_TICKS = 100, TELL_TICKS = 24, AWAY_TICKS = 14, HOLD_TICKS = 16;
    private static final int THROW_REST = 160, SWALLOW_REST = 120, SONIDO_REST = 40, BLOW_REST = 14;
    private static final float BLOW = 7.0F, RELEASED_BLOW = 11.0F, LANCE = 34.0F, DOBLE = 20.0F, MOST_SWALLOWED = 60.0F;
    private static final double REACH = 26.0, SWALLOW_RANGE = 24.0, SONIDO_FROM = 7.0;
    private static final int GREEN = 0x58D68A, ROSE = 0xF27FB5;
    /** Her lance is no Cero for the ear, though it strikes as one. */
    private static final CeroBeam.Kind LANZADOR = new CeroBeam.Kind(CeroBeam.DAMAGE, true, Integer.MAX_VALUE);
    private static final EntityDimensions RELEASED = EntityDimensions.scalable(1.2F, 2.5F).withEyeHeight(2.2F);

    private static final EntityDataAccessor<Boolean> DATA_RELEASED = SynchedEntityData.defineId(Nelliel.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(Nelliel.class, EntityDataSerializers.BYTE);

    private int fought, blowRest, throwRest = 40, swallowRest, sonidoRest, actLeft;
    /** When her act began, by her own ticks; on both sides. */
    private int actAt;

    public Nelliel(EntityType<? extends Nelliel> type, Level level) {
        super(type, level);
    }

    @Override
    public Who who() {
        return Who.NELLIEL;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RELEASED, false);
        builder.define(DATA_ACT, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_RELEASED.equals(key)) {
            refreshDimensions();
        } else if (DATA_ACT.equals(key)) {
            actAt = tickCount;
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isReleased() ? RELEASED : super.getDefaultDimensions(pose);
    }

    public boolean isReleased() {
        return entityData.get(DATA_RELEASED);
    }

    public Act act() {
        return Act.values()[entityData.get(DATA_ACT)];
    }

    /** How many ticks ago her act began. */
    public float actAge(float partialTick) {
        return tickCount - actAt + partialTick;
    }

    private void act(Act act, int ticks) {
        entityData.set(DATA_ACT, (byte) act.ordinal());
        actLeft = ticks;
    }

    /** "Utae, Gamuza." */
    public void release(ServerPlayer beside) {
        if (isReleased() || !(level() instanceof ServerLevel server)) {
            return;
        }
        entityData.set(DATA_RELEASED, true);
        say(List.of(beside), "releases");
        SpiritSenses.play(this, ModSounds.ZANPAKUTO_RELEASE.get(), getSoundSource(), 1.0F, 1.2F, false);
        cloud(server, this, new Vector3f(0.45F, 0.9F, 0.62F), 60);
    }

    /** A cloud about this one: rosy as Nel grows and shrinks, green as she releases. */
    public static void cloud(ServerLevel level, NelFriend about, Vector3f colour, int count) {
        SpiritSenses.particles(level, new DustParticleOptions(colour, 2.0F), about.getX(), about.getY(0.5), about.getZ(), count,
                0.6, 0.8, 0.6, 0.05);
    }

    // ---- How she fights ----

    /** One tick of what she is about, foe or none: her own act may have felled it. */
    public void goOn() {
        if (act() != Act.NONE && --actLeft <= 0) {
            act(Act.NONE, 0);
        }
    }

    /** One tick against this foe, beside this soul, each blow so many times its harm. */
    public void battle(LivingEntity against, ServerPlayer beside, float harm) {
        if (++fought >= SEALED_TICKS && act() == Act.NONE) {
            release(beside);
        }
        blowRest--;
        throwRest--;
        swallowRest--;
        sonidoRest--;
        getLookControl().setLookAt(against, 60.0F, 60.0F);
        if (act() != Act.NONE) {
            getNavigation().stop();
            yBodyRot = yHeadRot;
            return;
        }
        double off = distanceTo(against), near = (getBbWidth() + against.getBbWidth()) * 0.5 + 1.8;
        if (isReleased() && throwRest <= 0 && off < REACH - 2.0 && hasLineOfSight(against)) {
            throwRest = THROW_REST;
            act(Act.THROWS, TELL_TICKS + AWAY_TICKS);
            say(List.of(beside), "throws");
            CeroBeam.charge((ServerLevel) level(), this, new CeroBeam.Spec(LANCE * harm, REACH, 0.45F, 0.0F, 0.0F, 0, 0.9F, GREEN,
                    TELL_TICKS, 5, false), LANZADOR);
        } else if (off > near) {
            if (off > SONIDO_FROM && sonidoRest <= 0 && sonido(against, near - 0.4)) {
                sonidoRest = SONIDO_REST;
            } else if (tickCount % 5 == 0) {
                getNavigation().moveTo(against, 1.2);
            }
        } else {
            getNavigation().stop();
            if (blowRest <= 0) {
                blowRest = BLOW_REST;
                swing(InteractionHand.MAIN_HAND);
                against.hurt(damageSources().mobAttack(this), (isReleased() ? RELEASED_BLOW : BLOW) * harm);
            }
        }
    }

    /** She is beside this one, this near, from one tick to the next, if there is room for her. */
    private boolean sonido(LivingEntity against, double near) {
        Vec3 way = position().subtract(against.position()).multiply(1.0, 0.0, 1.0);
        Vec3 to = against.position().add(way.normalize().scale(near));
        for (double up : new double[] {0.0, 1.0, -1.0, 2.0}) {
            if (level().noCollision(this, getDimensions(getPose()).makeBoundingBox(to.add(0.0, up, 0.0)).deflate(1.0E-3))) {
                cloud((ServerLevel) level(), this, new Vector3f(0.9F, 0.95F, 0.92F), 8);
                teleportTo(to.x, to.y + up, to.z);
                SpiritSenses.play(this, ModSounds.SONIDO.get(), getSoundSource(), 0.8F, 1.1F, false);
                return true;
            }
        }
        return false;
    }

    /**
     * Swallows a Cero of this harm which this one fires now, if she can: she must be near both and about nothing else. Held a
     * moment, it goes back at whoever fired it with her own.
     */
    public boolean swallows(LivingEntity caster, float cero, ServerPlayer beside, float harm) {
        if (act() != Act.NONE || swallowRest > 0 || mood() != Mood.WELL || distanceTo(caster) > SWALLOW_RANGE) {
            return false;
        }
        swallowRest = SWALLOW_REST;
        fight(caster, beside);
        getLookControl().setLookAt(caster, 180.0F, 90.0F);
        act(Act.SWALLOWS, HOLD_TICKS + 8);
        say(List.of(beside), "swallows");
        CeroBeam.charge((ServerLevel) level(), this, new CeroBeam.Spec(Mth.clamp(cero, 0.0F, MOST_SWALLOWED) + DOBLE * harm, REACH + 6.0,
                0.8F, 0.0F, 0.0F, 0, 1.0F, ROSE, HOLD_TICKS, 3, false));
        return true;
    }
}
