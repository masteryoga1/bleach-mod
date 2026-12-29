package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shrieker: a great winged Hollow, ape-like and bat-like, and a boss that hunts from the air. It circles high over its
 * prey, out of reach of a blade swung from the ground, swoops on it when its claws are ready, and keeps its claws low a
 * while after, its mask where a blade finds it, before it climbs back to its circle (see {@link FlyingHollow}). A
 * blow to its mask that makes it reel breaks off a swoop and drops it to that low height for as long. It moves against
 * blocks as any mob does, so walls, Sekkiseki and the Shakonmaku hold it. From its circle it looses its leeches at its
 * prey a few at a time ({@link ShriekerLeech}). Its bar shows to the souls about it who see spirits. It is always a
 * sinner, as it was a killer in life. Its health, the damage of its swoop and its brood are the server's to set. It is
 * never saved, and comes one at a time, at night for a strong soul (see {@link
 * io.github.masteryoga1.bleach.soul.ShriekerComing}).
 *
 * <p>Once every leech it loosed clings, none near its head, it hangs still and rings its forked tongue; as the ring ends
 * each clinging leech bursts. A blow to its mask while it rings breaks the ring off, and one of its own leeches sent back
 * to burst by its head hurts it badly and cracks its mask.
 */
public class Shrieker extends FlyingHollow {
    /** How far apart its wingbeats are, in ticks: the model's beat and the sound of it keep this time together. */
    public static final int FLAP_TICKS = 18;
    /** Its flying speed in blocks a tick at a modifier of 1, before what slows it. */
    public static final double FLYING_SPEED = 0.35;
    /** Its own synced flag past a flyer's: ringing its tongue. */
    private static final int FLAG_RINGING = 32;
    /** How long its ring sounds before its leeches burst (a creeper's fuse, for now), and its wait after a broken one. */
    public static final int RING_TICKS = 30;
    public static final int RING_RETRY_TICKS = 40;
    /** How much further than a burst at its head reaches every clinging leech must be for it to ring. */
    private static final double RING_MARGIN = 1.0;
    /** How far past its body its wings reach, in blocks, so it is still drawn while only a wing is in view. */
    private static final double WING_REACH = 1.5;
    private static final float FLAP_VOLUME = 0.6F;
    /** It circles high, out of reach of a blade swung from the ground, and comes down to it with its claws. */
    private static final HollowFlightGoal.Style FLIGHT = new HollowFlightGoal.Style(6.0, 4.0, 1.5, 2.0, 20, 30);
    /** How long after the last of its leeches is spent before it looses more. */
    public static final int LOOSE_COOLDOWN_TICKS = 100;
    /**
     * Its leeches come from the hole in its chest, this high up its body (the hole on its model's texture), fanned out
     * this far apart in degrees, a little up, at this speed.
     */
    private static final double CHEST = 0.55;
    private static final float LOOSE_FAN = 35.0F;
    private static final float LOOSE_PITCH = -20.0F;
    private static final double LOOSE_SPEED = 0.3;

    private final BossBar bar = new BossBar(this, "bossbar.bleach.shrieker", BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);
    /**
     * Its leeches out now, loosed and not yet spent, how many it holds back (drawn from the config when first asked, so a
     * test may set it before) and when it may loose more. Server side, never shown and not saved.
     */
    private final List<ShriekerLeech> leeches = new ArrayList<>();
    private int held = -1;
    private long looseReadyAt;
    /** When its ring ends, when it may ring again after a broken one, and when a leech last burst by its head. */
    private long ringUntil;
    private long ringReadyAt;
    private long headBurstAt = Long.MIN_VALUE;

    public Shrieker(EntityType<? extends Shrieker> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(HollowKind.SHRIEKER, FLYING_SPEED);
    }

    @Override
    public HollowKind kind() {
        return HollowKind.SHRIEKER;
    }

    @Override
    HollowFlightGoal.Style flight() {
        return FLIGHT;
    }

    @Override
    public int flapTicks() {
        return FLAP_TICKS;
    }

    @Override
    protected void playFlap() {
        flap(FLAP_VOLUME, 1.0F);
    }

    @Override
    protected SoundEvent swoopSound() {
        return ModSounds.SHRIEKER_SWOOP.get();
    }

    /** No bait's waves ever bring one. */
    @Override
    protected boolean gathersToBaits() {
        return false;
    }

    /** Its ring once every leech it loosed clings, else its next leeches if their time has come. */
    @Override
    boolean actAloft() {
        return startRing() || looseLeeches() > 0;
    }

    /** It hangs where it is while it rings. */
    @Override
    boolean hangsStill() {
        return isRinging();
    }

    /** Its health and the damage of its swoop are the config's ([bosses.shrieker]). */
    @Override
    protected ConfigBases configBases() {
        return new ConfigBases(BleachConfig.get(BleachConfig.SHRIEKER_HEALTH),
                BleachConfig.get(BleachConfig.SHRIEKER_DAMAGE));
    }

    /**
     * Server side, every tick, so it runs with NoAI too: its spent leeches let go, the wait for more begun once all are;
     * the end of its ring, at which each clinging leech bursts until one by its head kills it; and its bar, last, so the
     * bar shows the health this tick left.
     */
    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        long now = level().getGameTime();
        if (!leeches.isEmpty() && leeches.removeIf(leech -> leech.isRemoved()) && leeches.isEmpty()) {
            looseReadyAt = now + LOOSE_COOLDOWN_TICKS;
        }
        if (isRinging() && now >= ringUntil) {
            setFlag(FLAG_RINGING, false);
            for (ShriekerLeech leech : List.copyOf(leeches)) {
                if (!isAlive()) {
                    break;
                }
                if (!leech.isRemoved() && leech.isClinging()) {
                    leech.burst();
                }
            }
        }
        bar.tick();
    }

    /** A soul that stops seeing it loses its bar at once. */
    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /** Its bar. */
    public BossBar bossBar() {
        return bar;
    }

    /**
     * Any blow to the mask breaks off a ring, fresh crack or not, and it waits a while to ring again; its leeches cling
     * on.
     */
    @Override
    public boolean onMaskStruck(long now) {
        boolean fresh = super.onMaskStruck(now);
        if (isRinging()) {
            setFlag(FLAG_RINGING, false);
            ringReadyAt = now + RING_RETRY_TICKS;
        }
        return fresh;
    }

    /** Whether it rings its tongue now, on both sides, for the model. */
    public boolean isRinging() {
        return getFlag(FLAG_RINGING);
    }

    /** Its leeches out now, loosed and not yet spent. Server side. */
    public List<ShriekerLeech> leeches() {
        return Collections.unmodifiableList(leeches);
    }

    /** How many leeches it holds back still, never shown to anyone; public for the tests. Server side. */
    public int leechesHeld() {
        if (held < 0) {
            held = BleachConfig.get(BleachConfig.SHRIEKER_LEECHES);
        }
        return held;
    }

    /** Sets how many leeches it holds back; for the tests, which keep a fight to its claws or ring a few. */
    public void setLeechesHeld(int count) {
        held = Math.max(0, count);
    }

    /**
     * Looses its next leeches at its prey from its chest, as many as it looses at once, if it holds any back, every one
     * it loosed before is spent and its wait after them is over, and its prey is one it may strike. Its fight calls this
     * from its circle; public so the tests and the smoke test drive a Shrieker with no will of its own by the same code.
     * Returns how many it loosed.
     */
    public int looseLeeches() {
        LivingEntity prey = getTarget();
        if (!(level() instanceof ServerLevel server) || !isAlive() || prey == null || !leeches.isEmpty() || leechesHeld() <= 0
                || server.getGameTime() < looseReadyAt || !CeroBeam.mayStrike(this, prey)) {
            return 0;
        }
        int count = Math.min(held, BleachConfig.get(BleachConfig.SHRIEKER_LEECHES_AT_ONCE));
        Vec3 chest = position().add(0.0, getBbHeight() * CHEST, 0.0);
        for (int i = 0; i < count; i++) {
            float yaw = yBodyRot + (i - (count - 1) * 0.5F) * LOOSE_FAN;
            ShriekerLeech leech = ShriekerLeech.loose(server, this, prey, chest,
                    Vec3.directionFromRotation(LOOSE_PITCH, yaw).scale(LOOSE_SPEED));
            if (leech != null) {
                leeches.add(leech);
            }
        }
        held -= count;
        playSound(ModSounds.SHRIEKER_LOOSE.get(), 1.0F, 0.9F + random.nextFloat() * 0.2F);
        return leeches.size();
    }

    /**
     * Begins to ring, if a broken ring's wait is over and every leech of its own still out clings, none within a margin
     * of a burst's reach of its head and none with less of its cling left than the ring lasts, so every one is there to
     * burst. Its fight calls this from its circle; public for the tests and the smoke test.
     */
    public boolean startRing() {
        long now = level().getGameTime();
        if (level().isClientSide || !isAlive() || isRinging() || now < ringReadyAt) {
            return false;
        }
        Vec3 mask = HollowMask.maskCenter(this);
        double safe = ShriekerLeech.HEAD_RADIUS + RING_MARGIN;
        boolean clinging = false;
        for (ShriekerLeech leech : leeches) {
            if (leech.isRemoved()) {
                continue;
            }
            if (!leech.isClinging() || leech.clingLeft() < RING_TICKS || leech.distanceToSqr(mask) < safe * safe) {
                return false;
            }
            clinging = true;
        }
        if (clinging) {
            ringUntil = now + RING_TICKS;
            setFlag(FLAG_RINGING, true);
            playSound(ModSounds.SHRIEKER_RING.get(), 1.0F, 1.0F);
        }
        return clinging;
    }

    /**
     * One of its own leeches burst by its head: it is hurt badly, by whoever sent the leech there or bore it, and its mask
     * cracks as under a blow (which breaks a ring), once a tick at most however many burst there.
     */
    void burstAtHead(ShriekerLeech leech, @Nullable LivingEntity cause) {
        long now = level().getGameTime();
        if (!(level() instanceof ServerLevel server) || !isAlive() || now == headBurstAt) {
            return;
        }
        headBurstAt = now;
        if (hurt(CeroBeam.sourceOf(server, cause, leech, ShriekerLeech.KIND),
                (float) BleachConfig.get(BleachConfig.SHRIEKER_HEAD_DAMAGE)) && isAlive()) {
            onMaskStruck(now);
        }
    }

    /** Every Shrieker was a sinner in life, whatever its data says. */
    @Override
    public boolean isSinner() {
        return true;
    }

    /** It goes when it is killed, or leaves for lack of prey, never because players are far. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(WING_REACH, 0.5, WING_REACH);
    }

    /**
     * Killed or purified by a player's blow: that player has brought a Shrieker down. A ring it died in ends here, or the
     * model would show it in death.
     */
    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        // A cancelled death leaves it alive, and a second call does nothing: only a real first death counts.
        if (!wasDead && dead) {
            setFlag(FLAG_RINGING, false);
            if (source.getEntity() instanceof ServerPlayer player) {
                Milestones.grant(player, Milestones.SHRIEKER);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SHRIEKER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SHRIEKER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SHRIEKER_DEATH.get();
    }

    /** Its own cries reach the shimmer band faintly, as every Hollow's do. */
    @Override
    protected boolean screams(SoundEvent sound) {
        return super.screams(sound) || sound == ModSounds.SHRIEKER_AMBIENT.get() || sound == ModSounds.SHRIEKER_HURT.get()
                || sound == ModSounds.SHRIEKER_DEATH.get();
    }
}
