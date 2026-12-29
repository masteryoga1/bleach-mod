package io.github.masteryoga1.bleach.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import io.github.masteryoga1.bleach.config.BleachConfig;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One who held a seat among the Espada and lost it: a Privaron Espada of Tres Cifras, or who stood in for another. Kept at
 * a post, fought in two phases and beaten as a named Espada is, but holding no seat a soul could win, leading no one, and
 * no row of {@link #rows}.
 *
 * <p>What it fights with is a table of arts of its own ({@link #arts}), each told, then struck: {@link #tells} and
 * {@link #strikes} are called on each tick of it. The art and whether it strikes are synced, so that a client can pose it.
 */
public abstract class FormerEspada extends NamedEspada {
    /** How many ticks before an art strikes its aim no longer follows the foe, so that a step aside is worth it. */
    public static final int LOCK_TICKS = 8;
    /** An art numbered in {@link #arts} from 1: that while it is told, its negative while it strikes, 0 for none. */
    private static final EntityDataAccessor<Byte> DATA_ART =
            SynchedEntityData.defineId(FormerEspada.class, EntityDataSerializers.BYTE);
    /** How far from its middle the blow of the art shown reached, in blocks: a client draws it no farther. */
    private static final EntityDataAccessor<Float> DATA_SPAN =
            SynchedEntityData.defineId(FormerEspada.class, EntityDataSerializers.FLOAT);

    /**
     * One art: the forms it is of, how many ticks it is told and how many it then strikes on, the seconds from one to the
     * next, how near and how far the foe may be for it, and its harm, before {@code former_art_damage}.
     */
    public record Art(String name, boolean sealed, boolean released, int tell, int lasts, int seconds, double near,
                      double far, float harm) {
        /** Whether it is an art of this form. */
        boolean of(boolean release) {
            return release ? released : sealed;
        }
    }

    /** What has become of its body, as its class counts it, 0 at first. */
    private static final EntityDataAccessor<Byte> DATA_STATE =
            SynchedEntityData.defineId(FormerEspada.class, EntityDataSerializers.BYTE);

    /** When the art shown now, or this part of it, began, by this body's own ticks. Both sides. */
    private int artSince;
    /** Where it aims: from its chest at the foe, until shortly before it strikes. Server side. */
    private Vec3 aim = Vec3.ZERO;
    /** Whom the art going on has harmed, or whose shield took it. Server side. */
    private final List<LivingEntity> harmed = new ArrayList<>();

    protected FormerEspada(EntityType<? extends FormerEspada> type, Level level) {
        super(type, level);
    }

    /** Its arts, a constant of its class, the first that may begin coming first. */
    public abstract List<Art> arts();

    /** What is seen of this art on a tick of its telling, from 0. Server side. */
    protected abstract void tells(ServerLevel server, Art art, int ticks);

    /** What this art does on a tick of its striking, from 0 to its last, that way. Server side. */
    protected abstract void strikes(ServerLevel server, Art art, int ticks, Vec3 way);

    /** Whether it would begin this art at this foe, in its reach and in sight. */
    protected boolean wants(Art art, LivingEntity foe) {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ART, (byte) 0);
        builder.define(DATA_SPAN, 0.0F);
        builder.define(DATA_STATE, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ART.equals(key)) {
            artSince = tickCount;
        }
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        arts().forEach(art -> goalSelector.addGoal(1, new ArtGoal(this, art)));
    }

    /** It leads no Números and holds back for none, though its number is a Privaron Espada's. */
    @Override
    public boolean isLeader() {
        return false;
    }

    /** It has no seat to give: its own is lost, or another's. */
    @Override
    protected boolean givesSeat() {
        return false;
    }

    /** The art shown now, told or striking, or null. Both sides. */
    @Nullable
    public Art art() {
        int number = Math.abs(entityData.get(DATA_ART));
        return number == 0 || number > arts().size() ? null : arts().get(number - 1);
    }

    /** Whether that art is past its telling. Both sides. */
    public boolean striking() {
        return entityData.get(DATA_ART) < 0;
    }

    /** How many ticks it has been told, or has struck. Both sides. */
    public float artAge(float partialTick) {
        return tickCount - artSince + partialTick;
    }

    /** How far the blow of that art reached. Both sides. */
    public float span() {
        return entityData.get(DATA_SPAN);
    }

    /** Sets how far it is drawn to reach. Server side; public for pictures. */
    public void setSpan(double span) {
        entityData.set(DATA_SPAN, (float) span);
    }

    /** What has become of its body, as its class counts it: 0 at first. Both sides. */
    public byte state() {
        return entityData.get(DATA_STATE);
    }

    /** Sets that. Server side; public for the tests and for pictures. */
    public void setState(int state) {
        entityData.set(DATA_STATE, (byte) state);
    }

    /** Shows this art, told or striking, or none. Server side; public for the tests and for pictures. */
    public void show(@Nullable Art art, boolean strikes) {
        int number = art == null ? 0 : arts().indexOf(art) + 1;
        entityData.set(DATA_ART, (byte) (strikes ? -number : number));
    }

    @Override
    public boolean windingUp() {
        return entityData.get(DATA_ART) != 0;
    }

    @Override
    protected void endWindUp() {
        show(null, false);
    }

    /** Its arts are posed by its own model, not by raised hands. */
    @Override
    public boolean raisesArm(boolean main) {
        return false;
    }

    /** Its middle, where its blows come from. */
    protected Vec3 chest() {
        return position().add(0.0, getBbHeight() * 0.6, 0.0);
    }

    /** Whom the art going on has harmed so far. For the tests. */
    public List<LivingEntity> harmed() {
        return harmed;
    }

    /**
     * Strikes a straight line of this art: from here that way, as far and as wide as this, whom it has not harmed yet and
     * whom this lets through, each with its harm. A shield, a wall or a Dankū ends it. Returns where it ended.
     */
    protected Vec3 line(ServerLevel server, Art art, ResourceKey<DamageType> kind, Vec3 from, Vec3 way, double range,
                        double radius, float push, Predicate<LivingEntity> spares) {
        CeroBeam.Shot shot = CeroBeam.fire(server, this, stand(server, from), from, way,
                new CeroBeam.Spec(harm(art), range, (float) radius, 0.0F, 0.0F, 0, push, look().bladeColour(), 1, 0, false),
                new CeroBeam.Kind(kind, true, Integer.MAX_VALUE), foe -> harmed.contains(foe) || spares.test(foe));
        harmed.addAll(shot.struck());
        return shot.to();
    }

    /** Strikes all in this arc before it, as far as this, whom the art has not harmed yet. Returns those it harmed now. */
    protected List<LivingEntity> sweep(ServerLevel server, Art art, ResourceKey<DamageType> kind, Vec3 way, double range,
                                       float angle, float push) {
        return sweep(server, art, kind, chest(), way, range, angle, push);
    }

    /** The same from this point in place of its middle. */
    protected List<LivingEntity> sweep(ServerLevel server, Art art, ResourceKey<DamageType> kind, Vec3 from, Vec3 way,
                                       double range, float angle, float push) {
        return sweep(server, art, kind, from, way, range, angle, push, foe -> false);
    }

    /** The same, letting these be. */
    protected List<LivingEntity> sweep(ServerLevel server, Art art, ResourceKey<DamageType> kind, Vec3 from, Vec3 way,
                                       double range, float angle, float push, Predicate<LivingEntity> spares) {
        DamageSource source = CeroBeam.sourceOf(server, this, stand(server, from),
                new CeroBeam.Kind(kind, true, Integer.MAX_VALUE));
        List<LivingEntity> struck = new ArrayList<>();
        for (LivingEntity foe : CeroBeam.inCone(server, this, from, way, range, angle)) {
            if (harmed.contains(foe) || spares.test(foe)) {
                continue;
            }
            if (foe.hurt(source, harm(art))) {
                foe.knockback(push, getX() - foe.getX(), getZ() - foe.getZ());
                struck.add(foe);
            } else if (foe.isDamageSourceBlocked(source)) {
                harmed.add(foe); // Its shield took this blow, so no later tick of the art wears it again.
            }
        }
        harmed.addAll(struck);
        return struck;
    }

    /** Has the art going on aim that way from now on: its body and its gaze turn there. Server side. */
    protected void reaim(Vec3 way) {
        aim = way.normalize();
    }

    /** What an art throws is drawn before its body, so on a client that turns with its head at once while one goes on. */
    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        if (level().isClientSide() && art() != null) {
            yBodyRot = yHeadRot;
            return animStep;
        }
        return super.tickHeadTurn(yRot, animStep);
    }

    /** Throws itself that way along the ground, this fast, and up a little. */
    protected void dash(Vec3 way, double speed, double up) {
        setDeltaMovement(new Vec3(way.x, 0.0, way.z).normalize().scale(speed).add(0.0, up, 0.0));
        hasImpulse = true;
        setOnGround(false);
    }

    /** A stand-in there, never added, for a shield to face in place of its hand. */
    private static Marker stand(ServerLevel server, Vec3 at) {
        Marker stand = new Marker(EntityType.MARKER, server);
        stand.setPos(at);
        return stand;
    }

    /** The harm of an art of its. */
    protected float harm(Art art) {
        return (float) (art.harm * BleachConfig.get(BleachConfig.FORMER_ART_DAMAGE));
    }

    /** An art of its reaches farther than its body, so it is still drawn when only that is in view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        Art art = art();
        return super.getBoundingBoxForCulling().inflate(art == null ? 2.0 : art.far + 2.0);
    }

    /** One of its arts as a goal: told where it stands, its aim following the foe until shortly before it strikes. */
    public static final class ArtGoal extends WindUpGoal {
        private final FormerEspada body;
        private final Art art;

        ArtGoal(FormerEspada body, Art art) {
            super(body, art::seconds, art::tell);
            this.body = body;
            this.art = art;
        }

        /** The art it is. */
        public Art art() {
            return art;
        }

        @Override
        protected boolean mayBegin(LivingEntity target) {
            double off = body.distanceTo(target);
            return art.of(body.isReleased()) && off >= art.near && off <= art.far && body.wants(art, target);
        }

        @Override
        protected void begins() {
            body.harmed.clear();
            body.show(art, false);
            aim();
        }

        /** The foe's middle, if it still has one: its body turns that way, and its gaze up or down to it. */
        private void aim() {
            LivingEntity foe = body.getTarget();
            Vec3 to = foe == null ? body.getViewVector(1.0F) : foe.getBoundingBox().getCenter().subtract(body.chest());
            if (to.horizontalDistanceSqr() > 1.0E-4) {
                body.aim = to.normalize();
                relock(to);
            } else if (body.aim.horizontalDistanceSqr() < 1.0E-4) {
                body.aim = Vec3.directionFromRotation(0.0F, body.yBodyRot);
            }
        }

        @Override
        protected void winds(int ticks) {
            if (ticks < art.tell - LOCK_TICKS) {
                aim();
            }
            relock(body.aim);
            // Told to its look too, which would else level its gaze again before a client hears of it.
            Vec3 at = body.getEyePosition().add(body.aim.scale(16.0));
            body.getLookControl().setLookAt(at.x, at.y, at.z, 180.0F, 180.0F);
            body.setXRot((float) (-Mth.atan2(body.aim.y, body.aim.horizontalDistance()) * Mth.RAD_TO_DEG));
            if (ticks < art.tell && body.level() instanceof ServerLevel server) {
                body.tells(server, art, ticks);
            }
        }

        @Override
        protected void loose(Vec3 way) {
            if (art.lasts > 1) {
                body.show(art, true);
            }
            follows(0, way);
        }

        @Override
        protected boolean goesOn(int ticks) {
            return ticks < art.lasts - 1;
        }

        @Override
        protected void follows(int ticks, Vec3 way) {
            if (body.level() instanceof ServerLevel server) {
                body.strikes(server, art, ticks, body.aim);
            }
        }
    }
}
