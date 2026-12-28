package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Ashisogi;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Konjiki Ashisogi Jizō, Mayuri's Bankai: a great golden caterpillar with a baby's head, a silver halo and a red cape. It is
 * out for as long as its wielder holds the Bankai ({@link Ashisogi#has}), crawls after him, and goes for whom he strikes, or
 * who strikes him, with the blades that spring from its chest, which numb the legs. The poison he breathes comes from its
 * mouth then, and much more of it. It is no creature: no blow finds it, nothing hunts it, bodies pass through it, and it is
 * never saved. At his word it charges ({@link #charge}), or is great for a while ({@link #bear}). It climbs two blocks, and
 * whatever keeps it further from him than that comes to nothing, as it goes into the ground and comes up again beside him.
 * Where there is no ground about him, as he flies, it stays below or away.
 */
public final class Konjiki extends Entity {
    /** Blocks it crawls in a tick, how fast it falls faster, how high it climbs, and degrees it turns in one. */
    private static final double PACE = 0.34, FALLS = 0.08;
    private static final float CLIMBS = 2.1F, TURNS = 12.0F;
    /** How far from him it stays, how far it may be from him or its prey from him, and how far off it comes up. */
    private static final double KEEPS = 4.5, TETHER = 20.0, BESIDE = 4.0;
    /** How much further than that he must be for it to set off after him again. */
    private static final double SETS_OFF = 1.5;
    /** Ticks it goes for whom he struck last, from one stab of its blades to the next, and it lets a wall stop it. */
    private static final int HUNTS = 200, STABS = 30, STUCK = 30;
    /** How far before its chest its blades reach, and where its mouth is: so far ahead of its middle, and so high. */
    private static final double REACH = 2.5, MOUTH_AHEAD = 2.2, MOUTH_HIGH = 2.0;
    /** What tells a client that the blades are out, and the ticks they show. */
    private static final byte STAB = 60;
    /** Blocks it charges in a tick, for how many, and how near its chest it gores whoever is there. */
    private static final double CHARGES = 0.9, GORES = 2.4;
    public static final int CHARGING = 18;
    /** How long it is great for, the first of it in being born; how great; and its poison's reach then, each so many ticks. */
    public static final int GREAT_TICKS = 240, BORN = 30, WELLS = 10;
    private static final float GREAT = 1.8F;
    private static final double POISONS = 5.0;
    private static final EntityDataAccessor<Boolean> DATA_GREAT =
            SynchedEntityData.defineId(Konjiki.class, EntityDataSerializers.BOOLEAN);
    public static final int BLADES_SHOW = 8;

    // Server side: whose Bankai it is, whether it is on its way, ticks a wall has stopped it for, and until it stabs again.
    @Nullable
    private Player wielder;
    private boolean crawls;
    private int stopped;
    private int rests;
    /** Which way it charges, for so many ticks more, whom it has met; and the ticks it is great for yet. Server side too. */
    private Vec3 charge = Vec3.ZERO;
    private int charging;
    private final Set<LivingEntity> met = new HashSet<>();
    private int great;
    // Client side: where the server last had it, in how many ticks it will be there, how far it has crawled, and its blades.
    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYRot;
    private float crawled, crawledBefore;
    private int blades;
    private float size = 1.0F, sizeBefore = 1.0F;

    public Konjiki(EntityType<? extends Konjiki> type, Level level) {
        super(type, level);
    }

    /** One come up beside this wielder, or null where there is no ground for it. */
    @Nullable
    public static Konjiki out(ServerLevel level, Player wielder) {
        Konjiki konjiki = new Konjiki(ModEntities.KONJIKI.get(), level);
        konjiki.wielder = wielder;
        if (!konjiki.comeUp(level, wielder)) {
            return null;
        }
        level.addFreshEntity(konjiki);
        SpiritSenses.play(konjiki, SoundEvents.GHAST_WARN, SoundSource.PLAYERS, 1.0F, 1.7F, false);
        return konjiki;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GREAT, false);
    }

    /** Whether he has left it so far behind, in this world or for another, that it may not even tick any more. */
    public boolean lost(Player wielder) {
        return wielder.level() != level() || distanceTo(wielder) > 2.0 * TETHER;
    }

    /** Whether it is near enough to him to hear him. */
    public boolean minds(Player wielder) {
        return wielder.level() == level() && distanceTo(wielder) <= TETHER;
    }

    /** Whether it is being born again, and does nothing else. */
    public boolean isBeingBorn() {
        return great > GREAT_TICKS - BORN;
    }

    /** Where its breath comes from. */
    public Vec3 mouth() {
        return ahead(MOUTH_AHEAD * size(), MOUTH_HIGH);
    }

    /** Within its body, however great it is, so that a wall it stands against is before it. */
    private Vec3 chest() {
        return ahead(getBbWidth() / 2.0 - 0.1, 1.0);
    }

    /** So far before its middle and so high, higher if it is great. */
    private Vec3 ahead(double far, double high) {
        return position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(far)).add(0.0, high * size(), 0.0);
    }

    /** How great it is: its body stands no wider, or it would be shut out of every wood. */
    private float size() {
        return entityData.get(DATA_GREAT) ? GREAT : 1.0F;
    }

    /** Has it charge this way, along the ground, through whoever is there, until stone stops it. */
    public void charge(Vec3 way) {
        charge = way;
        charging = CHARGING;
        met.clear();
    }

    /** Has it be born again out of itself, great, for {@link #GREAT_TICKS}. */
    public void bear() {
        great = GREAT_TICKS;
        entityData.set(DATA_GREAT, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            follow();
            return;
        }
        if (wielder == null || !wielder.isAlive() || wielder.level() != level || !Ashisogi.has(wielder, this)) {
            dust(level);
            discard();
            return;
        }
        if (charging == 0 && !minds(wielder) || stopped >= STUCK) {
            comeUp(level, wielder);
        }
        if (great > 0) {
            great--;
            entityData.set(DATA_GREAT, great > 0);
            if (great % WELLS == 0) {
                Ashisogi.well(level, wielder, position().add(0.0, 1.5, 0.0), POISONS);
            }
        }
        rests = Math.max(0, rests - 1);
        if (isBeingBorn()) {
            crawl(Vec3.ZERO);
            return;
        }
        if (charging > 0) {
            run(level, wielder);
            return;
        }
        LivingEntity prey = prey(wielder);
        Vec3 to = (prey == null ? wielder : prey).position().subtract(position());
        double left = to.horizontalDistance() - (prey == null ? KEEPS : getBbWidth() / 2.0 * size() + prey.getBbWidth() / 2.0 + 0.5);
        crawls = left > (crawls || prey != null ? 0.0 : SETS_OFF);
        turn(crawls || prey != null ? (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F : wielder.getYRot());
        crawl(crawls ? new Vec3(to.x, 0.0, to.z).normalize().scale(Math.min(PACE, left)) : Vec3.ZERO);
        stopped = crawls && horizontalCollision ? stopped + 1 : 0;
        if (prey != null && rests == 0 && prey.getBoundingBox().distanceToSqr(chest()) <= REACH * size() * REACH * size()
                && CeroBeam.inTheOpen(level, chest(), prey.getBoundingBox())) {
            rests = STABS;
            level.broadcastEntityEvent(this, STAB);
            Ashisogi.stab(level, wielder, prey, chest(), BleachConfig.get(great > 0
                    ? BleachConfig.BANKAI_MAKAI_FUKUIN_SHOTAI_SHARE : BleachConfig.ASHISOGI_JIZO_KONJIKI_SHARE));
        }
    }

    /** One tick this way over the ground, falling if there is none. */
    private void crawl(Vec3 way) {
        double falls = onGround() ? 0.0 : Math.max(getDeltaMovement().y, -2.0);
        move(MoverType.SELF, new Vec3(way.x, falls - FALLS, way.z));
        setDeltaMovement(way.x, onGround() ? 0.0 : falls - FALLS, way.z);
    }

    /** One tick of its charge: whoever its blades come to is thrown the way it goes, once. */
    private void run(ServerLevel level, Player wielder) {
        setYRot((float) (Mth.atan2(charge.z, charge.x) * Mth.RAD_TO_DEG) - 90.0F);
        if (charging % BLADES_SHOW == 0 || charging == CHARGING) {
            level.broadcastEntityEvent(this, STAB);
        }
        crawl(charge.scale(CHARGES));
        Ashisogi.gore(level, wielder, chest(), GORES * size(), BleachConfig.get(BleachConfig.BANKAI_TOTSUGEKI_SHARE), met)
                .forEach(each -> each.knockback(1.0, -charge.x, -charge.z));
        charging = horizontalCollision ? 0 : charging - 1;
    }

    private void turn(float yaw) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, TURNS));
    }

    /** Whom he struck last, or else who struck him, near him and one his Cero could strike; or null. */
    @Nullable
    private static LivingEntity prey(Player wielder) {
        LivingEntity struck = wielder.tickCount - wielder.getLastHurtMobTimestamp() < HUNTS ? wielder.getLastHurtMob() : null;
        return isPrey(wielder, struck) ? struck : isPrey(wielder, wielder.getLastHurtByMob()) ? wielder.getLastHurtByMob() : null;
    }

    private static boolean isPrey(Player wielder, @Nullable LivingEntity body) {
        return body != null && body.isAlive() && body.level() == wielder.level() && body.distanceTo(wielder) <= TETHER - KEEPS
                && CeroBeam.mayStrike(wielder, body);
    }

    /**
     * Up out of the ground beside him, behind him if there is room, or where he stands if there is none anywhere. False, and
     * nothing done, if he stands on none.
     */
    private boolean comeUp(ServerLevel level, Player wielder) {
        stopped = 0;
        charging = 0;
        Vec3 at = wielder.onGround() ? wielder.position() : null;
        search:
        for (int turn = 0; turn < 8; turn++) {
            // Behind him, then to either side of that by turns, and before him last.
            float yaw = wielder.getYRot() + 180.0F + (turn % 2 == 0 ? 45.0F : -45.0F) * ((turn + 1) / 2);
            Vec3 over = wielder.position().add(Vec3.directionFromRotation(0.0F, yaw).scale(BESIDE));
            for (int up = 2; up >= -4; up--) {
                AABB box = getDimensions(getPose()).makeBoundingBox(over.add(0.0, up + 0.01, 0.0));
                if (level.isLoaded(BlockPos.containing(over)) && level.noCollision(this, box)
                        && !level.noCollision(this, box.move(0.0, -1.0, 0.0)) && open(level, wielder, box.getCenter())) {
                    at = over.add(0.0, up, 0.0);
                    break search;
                }
            }
        }
        if (at == null) {
            return false;
        }
        setDeltaMovement(Vec3.ZERO);
        moveTo(at.x, at.y, at.z, wielder.getYRot(), 0.0F);
        dust(level);
        return true;
    }

    /** Whether no stone is between his eyes and here. */
    private static boolean open(ServerLevel level, Player wielder, Vec3 to) {
        return SpiritClip.clip(level, new ClipContext(wielder.getEyePosition(), to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, wielder)).block().getType() == HitResult.Type.MISS;
    }

    /** Whether its mouth is where he could be heard, and not in the stone of a low roof. */
    public boolean breathesFor(Player wielder) {
        return level() instanceof ServerLevel level && open(level, wielder, mouth());
    }

    private void dust(ServerLevel level) {
        SpiritSenses.particles(level, ParticleTypes.POOF, getX(), getY() + 1.0, getZ(), 40, 1.2, 0.8, 1.2, 0.02);
    }

    // ---- What a client sees ----

    private void follow() {
        crawledBefore = crawled;
        if (lerpSteps > 0) {
            double x = getX(), z = getZ();
            lerpPositionAndRotationStep(lerpSteps, lerpTo.x, lerpTo.y, lerpTo.z, lerpYRot, 0.0);
            lerpSteps--;
            crawled += (float) Math.min(1.0, Math.hypot(getX() - x, getZ() - z));
        }
        blades = Math.max(0, blades - 1);
        sizeBefore = size;
        size = Mth.approach(size, size(), (GREAT - 1.0F) / BORN);
    }

    /** How great it looks: it swells as it is born, and shrinks as it is over. */
    public float size(float partialTick) {
        return Mth.lerp(partialTick, sizeBefore, size);
    }

    /** How far it has crawled, in blocks. */
    public float crawled(float partialTick) {
        return Mth.lerp(partialTick, crawledBefore, crawled);
    }

    /** Whether its blades are out of its chest. */
    public boolean bladesOut() {
        return blades > 0;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STAB) {
            blades = BLADES_SHOW;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYRot = yRot;
        lerpSteps = steps;
    }

    /** Its tail and its halo reach further than its box. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0 * size() + 1.0);
    }

    // ---- No creature ----

    @Override
    public float maxUpStep() {
        return CLIMBS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** No steps, sounds or splashes, which the unaware would hear or see. */
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void doWaterSplashEffect() {
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    /** Redstone ore does not light up under it, nor does it wear out turtle eggs. */
    @Override
    public boolean isSteppingCarefully() {
        return true;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
