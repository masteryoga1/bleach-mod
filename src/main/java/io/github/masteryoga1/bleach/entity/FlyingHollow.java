package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Hollow that hunts from the air: it circles over its prey, swoops on it, and keeps its claws low a while after, its
 * mask where a blade finds it (see {@link HollowFlightGoal}, which flies by the kind's own {@link #flight}). A blow to its
 * mask that makes it reel breaks off a swoop and drops it to that low height for as long. It moves against blocks as any
 * mob does, so walls, Sekkiseki and the Shakonmaku hold it.
 *
 * <p>As with every Hollow, what its goals and navigation are made from may only return constants.
 */
public abstract class FlyingHollow extends Hollow {
    /**
     * Its synced flag for diving at its prey. Bit 16 is each kind's own past Hollow's four (a Menos keeps its Cero's charge
     * there), so 32 is still free for each kind that flies.
     */
    private static final int FLAG_SWOOPING = 16;

    /** The game time until which a blow to its mask holds it low and keeps it from swooping. Not saved. */
    private long stalledUntil;

    /** Its own move control, which reads none of its fields, so it may be made here (see {@link Hollow}). */
    protected FlyingHollow(EntityType<? extends FlyingHollow> type, Level level) {
        super(type, level);
        moveControl = new ShriekerMoveControl(this);
        setNoGravity(true);
    }

    /** The attributes of a kind that flies at this speed, in blocks a tick at a modifier of 1, before what slows it. */
    protected static AttributeSupplier.Builder attributes(HollowKind kind, double flyingSpeed) {
        return kind.attributes().add(Attributes.FLYING_SPEED, flyingSpeed);
    }

    /** How it circles and swoops. */
    abstract HollowFlightGoal.Style flight();

    /** How far apart its wingbeats are, in ticks: the model's beat and the sound of it keep this time together. */
    public abstract int flapTicks();

    /** Its wingbeat, once each {@link #flapTicks} while it flies and does not dive. */
    protected abstract void playFlap();

    /** What is heard as it dives. */
    protected abstract SoundEvent swoopSound();

    /** Whether it wanders back to a bait that holds it. Not for one no bait's waves ever bring. */
    protected boolean gathersToBaits() {
        return true;
    }

    /** What it does from its circle before any swoop, once a tick with its prey near and in sight; whether it did. */
    boolean actAloft() {
        return false;
    }

    /** Whether it is busy where it hangs, and neither circles nor swoops. */
    boolean hangsStill() {
        return false;
    }

    /** It finds its way through the air. Made in the mob's constructor, so from constants only. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    /**
     * Its own goals in place of a Hollow's: the fight in the air for the bite on foot and the leap, and a flyer's wander
     * for the walk. Its prey is sought as far up and down as across.
     */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new HollowFlightGoal(this, flight()));
        goalSelector.addGoal(3, new PackFollowGoal(this));
        if (gathersToBaits()) {
            goalSelector.addGoal(4, new HollowGatherGoal(this));
        }
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, hurtByTargetGoal());
        targetSelector.addGoal(2, new HollowHuntGoal(this, true));
    }

    /**
     * Server side, every tick, so it runs with NoAI too: first the air holding it up or letting it fall, before it
     * moves; then its wingbeat while it flies. Hollow's tick has set a boss's strength for one that skipped spawning.
     */
    @Override
    public void tick() {
        if (!level().isClientSide) {
            boolean aloft = holdsAloft();
            setNoGravity(aloft);
            if (aloft && (!isAlive() || isSeized() || isDeparting())) {
                // Held up in death it stays where the blow found it, and in a Hollow player's jaws where it was caught:
                // neither its dive nor a push carries it on, with nothing on its wings to slow it.
                setDeltaMovement(Vec3.ZERO);
                if (isAlive()) {
                    setSwooping(false);
                }
            }
        }
        super.tick();
        if (!level().isClientSide && isAlive() && !onGround() && !isSwooping()
                && (level().getGameTime() + getId() * 3L) % flapTicks() == 0) {
            playFlap();
        }
    }

    /**
     * Where its wings are in their beat, in radians, for its model at this age: read from the world's time as the server
     * reads it for the sound of the beat, so the two keep time, the wings at the top of the stroke as the beat sounds. Two
     * side by side, by their ids, do not beat together.
     */
    public float wingPhase(float ageInTicks) {
        long beat = Math.floorMod(level().getGameTime() + getId() * 3L, (long) flapTicks());
        return (beat + ageInTicks - tickCount) / flapTicks() * Mth.TWO_PI;
    }

    /** The sound of a wingbeat at this volume and about this pitch. */
    protected final void flap(float volume, float pitch) {
        playSound(ModSounds.SHRIEKER_FLAP.get(), volume, pitch * (0.9F + random.nextFloat() * 0.2F));
    }

    /**
     * Whether the air holds it up: while it lives, while it dissolves, purified, so it hangs where the blade found it and
     * its soul rises there, and while its Gate of Hell holds it, hellbound, until the Gate takes it; one slain falls.
     */
    protected boolean holdsAloft() {
        return isAlive() || isPurifying() || isHellbound();
    }

    /** A blow to the mask that makes it reel also holds it low while it reels, and ends a swoop. */
    @Override
    public boolean onMaskStruck(long now) {
        boolean fresh = super.onMaskStruck(now);
        if (lastReelAt == now) {
            stalledUntil = now + REEL_TICKS;
        }
        return fresh;
    }

    /** Whether a blow to its mask holds it now, low and with no swoop. Known on the server only. */
    public boolean isStalled() {
        return level().getGameTime() < stalledUntil;
    }

    /** Whether it is diving at its prey, on both sides, for the model. */
    public boolean isSwooping() {
        return getFlag(FLAG_SWOOPING);
    }

    /** Set by its fight as a dive begins and ends; public for the tests. */
    public void setSwooping(boolean swooping) {
        setFlag(FLAG_SWOOPING, swooping);
    }

    /** It flies past ladders and vines; it never climbs them. */
    @Override
    public boolean onClimbable() {
        return false;
    }

    /** Its goals stop with its life, so its fight never ends a dive it died in: the flag goes here, or it would show. */
    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        // A cancelled death leaves it alive, and a second call does nothing: only a real first death counts.
        if (!wasDead && dead) {
            setSwooping(false);
        }
    }
}
