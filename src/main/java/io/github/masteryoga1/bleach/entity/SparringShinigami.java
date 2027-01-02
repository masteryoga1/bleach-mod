package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.Bout;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.SafeLanding;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One of the {@link KeptShinigami} that can be set to fight one soul ({@link #takeUp}, {@link #fight}, {@link #standDown}) in
 * a {@link Bout}. What holds him lets go for that one alone: he goes after it with his blows, and yields at his floor rather
 * than die.
 */
public abstract class SparringShinigami extends KeptShinigami implements BossFloor.Floored {
    /** Whether an art of his is on its way, for his arm to be up. */
    private static final EntityDataAccessor<Boolean> TELLING = SynchedEntityData.defineId(SparringShinigami.class, EntityDataSerializers.BOOLEAN);
    private static final float BLOW = 2.0F;
    /** In a fight: the share of his health no blow takes him below, and that of a blow's push he withstands. */
    private static final float FLOOR = 0.1F, STEADINESS = 0.2F;
    /** How long the soul he fights may be out of his reach before he steps to it, and how far from it he then lands. */
    private static final int OUT_OF_REACH_TICKS = 60;
    private static final double BESIDE = 1.2;

    /** The soul he is set to fight, or null, whether he fights it yet, and whether it has beaten him. Server side. */
    @Nullable
    private Player foe;
    private boolean fighting, beaten;
    /** When he last had it in reach, or was held; and where he stood before. */
    private long reachedAt;
    private Vec3 home = Vec3.ZERO;
    private float homeYaw;
    private final BossBar bar;

    protected SparringShinigami(EntityType<? extends SparringShinigami> type, Level level, String barKey) {
        super(type, level);
        bar = new BossBar(this, barKey, BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS).onlyFor(this::barShownTo);
    }

    /** Whether this one sees his bar: the soul he is set to fight. */
    protected boolean barShownTo(Player viewer) {
        return viewer == foe;
    }

    /** He can strike too: with no attack damage a mob's blow throws. */
    public static AttributeSupplier.Builder createAttributes() {
        return KeptShinigami.createAttributes().add(Attributes.ATTACK_DAMAGE, BLOW).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TELLING, false);
    }

    /** Whether an art of his is on its way. Both sides. */
    public boolean telling() {
        return entityData.get(TELLING);
    }

    void setTelling(boolean telling) {
        entityData.set(TELLING, telling);
    }

    /** An art of his has just landed, whether it struck or not. */
    void artLanded() {
    }

    /** His health while he fights nobody. */
    protected abstract double healthAtRest();

    /** Set to fight, he talks to nobody. A client knows it once he has a target, and leaves the right click to a shield. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return foe != null || isAggressive() ? InteractionResult.PASS : super.mobInteract(player, hand);
    }

    /** Whether he is at something now that he would not break off to step to a soul out of his reach: an art. */
    protected boolean busy() {
        return telling();
    }

    /**
     * Sets him to fight this soul, though not yet: he waits, held as ever, for {@link #fight}. He is whole, with a zanpakutō
     * spirit's health and blow for the soul's strength, and as strong a soul as it is, so that neither's blows are cut.
     */
    public void takeUp(Player soul) {
        takeUp(soul, 1.0, 1.0);
    }

    /** The same, with this many times that health and that blow. */
    public void takeUp(Player soul, double health, double blow) {
        foe = soul;
        fighting = beaten = false;
        home = position();
        homeYaw = getYRot();
        SoulData theirs = SoulLogic.get(soul);
        float reiryoku = theirs.maxReiryoku();
        measure(reiryoku, MaterialisedSpirit.health(reiryoku) * BleachConfig.get(BleachConfig.BOUT_HEALTH) * health,
                MaterialisedSpirit.blow(reiryoku, SoulLogic.zanjutsuMultiplier(theirs))
                        * BleachConfig.get(BleachConfig.BOUT_BLOW) * blow, STEADINESS);
        bar.refresh();
    }

    public void fight() {
        fighting = true;
        reachedAt = level().getGameTime();
    }

    /**
     * It is over: he is back where he stood, whole, himself again and held as before, with nothing of the fight on him.
     * Without one to end it does nothing.
     */
    public void standDown() {
        if (foe == null) {
            return;
        }
        foe = null;
        fighting = false;
        bar.clear();
        if (!isAlive()) {
            return;
        }
        removeAllEffects();
        clearFire();
        setTicksFrozen(0);
        setTarget(null);
        measure(soulReiryoku(), healthAtRest(), BLOW, 1.0);
        getNavigation().stop();
        moveTo(home.x, home.y, home.z, homeYaw, 0.0F);
        // Here, or the last step he had in mind would still turn him from the way he faces.
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
    }

    private void measure(float reiryoku, double health, double blow, double steadiness) {
        ensoul(reiryoku);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(blow);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(steadiness);
        setHealth(getMaxHealth());
    }

    /** The soul he is set to fight, from the first, or null. A client's officer is never told of it. */
    @Nullable
    public Player foe() {
        return foe;
    }

    @Override
    public boolean fights(@Nullable Entity other) {
        return fighting && other == foe;
    }

    public BossBar bar() {
        return bar;
    }

    /** What his bar calls him. */
    public Component barName() {
        return getDisplayName();
    }

    @Override
    public float floor() {
        return foe == null ? 0.0F : getMaxHealth() * FLOOR;
    }

    /** Beaten, he strikes no more. But he fights on here, unhurt, while his {@link Bout} has him wait for something. */
    @Override
    public void atFloor(DamageSource source) {
        Bout bout = Bout.of(this);
        if (bout == null || bout.yields()) {
            beaten = true;
            setTarget(null);
        }
    }

    public boolean beaten() {
        return beaten;
    }

    @Override
    public void tick() {
        super.tick();
        if (foe != null) {
            bar.tick();
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.forget(player);
    }

    /**
     * One who has stayed out of his reach three seconds, on a pillar or on air, he comes to by a flash step, and strikes; a
     * Bakudō holds him from it, and the smoke of Sekienton hides the soul from him.
     */
    private void pursue(ServerLevel level) {
        if (getTarget() == null && !beaten) {
            setTarget(foe);
        }
        long now = level.getGameTime();
        // One sent to another world has left, which its own next tick will say.
        if (busy() || foe.level() != level || getTarget() != foe || hasEffect(ModEffects.BAKUDO_HELD) || hasEffect(ModEffects.GRITZ)
                || isWithinMeleeAttackRange(foe) && hasLineOfSight(foe)) {
            reachedAt = now;
        } else if (now - reachedAt >= OUT_OF_REACH_TICKS) {
            reachedAt = now;
            Vec3 from = position(), to = beside(level, foe);
            FlashStep.heard(level, this, null, from);
            FlashStep.effects(level, this, from, to.subtract(from));
            FlashStep.effects(level, this, to, to.subtract(from));
            teleportTo(to.x, to.y, to.z);
            getNavigation().stop();
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(foe);
        }
    }

    /**
     * Where that step ends: of eight points about the soul, from his side round, with room for him, in the open from it and
     * with nothing there that hurts, the first with ground at most a block down, else the first, at the soul's own height,
     * for one that stands on air. With none, as in a cell, on the soul's own spot.
     */
    private Vec3 beside(ServerLevel level, Player soul) {
        Vec3 centre = soul.position(), out = position().subtract(centre).multiply(1.0, 0.0, 1.0), air = null;
        out = out.lengthSqr() < 1.0E-6 ? new Vec3(BESIDE, 0.0, 0.0) : out.normalize().scale(BESIDE);
        for (int eighth = 0; eighth < 8; eighth++) {
            Vec3 at = centre.add(out.yRot(eighth * Mth.PI / 4.0F));
            AABB body = getDimensions(Pose.STANDING).makeBoundingBox(at);
            if (level.noCollision(this, body) && CeroBeam.inTheOpen(level, soul.getEyePosition(), body)
                    && !SafeLanding.isHarmful(level, this, body)) {
                Vec3 ground = SafeLanding.landingSpot(this, level, at);
                if (ground != null && at.y - ground.y <= 1.0) {
                    return ground;
                }
                air = air == null ? at : air;
            }
        }
        return air == null ? centre : air;
    }

    @Override
    protected void customServerAiStep() {
        if (fighting && level() instanceof ServerLevel server) {
            pursue(server);
        } else {
            super.customServerAiStep();
        }
    }

    /** In a fight he moves as any other does. */
    @Override
    protected boolean loose() {
        return fighting;
    }
}
