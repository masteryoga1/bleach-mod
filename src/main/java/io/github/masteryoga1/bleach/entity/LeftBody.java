package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.item.SoulCandyItem;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A soul's body while the soul is out of it, lying where the soul left it, or, with a Gikon in it ({@link SoulCandyItem}),
 * up and about within a few blocks of there, running from whatever would hurt it. The soul's record is the truth about it ({@link
 * BodyRecord}): this is never saved, goes with its chunk or with its soul, and is laid out again by its soul's own tick
 * ({@link #keep}) wherever the record says, in whatever world that is. What becomes of it here, a wound or a shove, is
 * written back to the record. One the record no longer names goes on its next tick.
 *
 * <p>Now and then a pill holds no Gikon but Kon, a Mod Soul, made to fight with legs like no other's ({@link #isKon}): the
 * body then leaps about further off, and goes for the small Hollows near it, whom it kicks away but never kills.
 *
 * <p>It is flesh, not a spirit: everyone sees it and can harm it who could harm its soul as a player. Its own soul uses it
 * to go back in ({@link SoulForm#goBack}); killed, it takes its soul's life with it ({@link SoulForm#bodyDied}).
 */
public class LeftBody extends PathfinderMob {
    /** How often, in a soul's own ticks, its body is looked for and laid out again. */
    public static final int KEEP_TICKS = 20;
    /** Its box, in blocks: about its middle as it lies, as long as may be without filling a corridor. */
    public static final float WIDTH = 0.9F, HEIGHT = 0.4F;
    /** How long after it is laid out or stood up its own soul can use it. */
    public static final int SETTLE_TICKS = 20;
    /** The box of one on its feet: a player's. */
    private static final EntityDimensions UPRIGHT = EntityDimensions.scalable(0.6F, 1.8F).withEyeHeight(1.62F);
    private static final int VANISH_PARTICLES = 12;
    /** How far a Gikon walks its body from where the soul left it, and from how far off it is brought back, in blocks. */
    private static final int ROAMS = 6, KON_ROAMS = 12, STRAYED = 24;
    /** Kon's kick: its harm, how hard it shoves, and up how fast; and how he jumps, a player's jump being 0.42. */
    private static final float KICK = 4.0F;
    private static final double SHOVE = 1.2, LIFT = 0.35, KON_JUMP = 0.75;
    /** About how many ticks Kon walks between two leaps for the joy of it. */
    private static final int LEAPS_EVERY = 50;
    /** From how far off it runs from a hostile creature, in blocks. */
    private static final float FLEES = 8.0F;
    /** How many things a Gikon has to say to one who speaks to its body. */
    private static final int LINES = 3;
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(LeftBody.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DRIVEN =
            SynchedEntityData.defineId(LeftBody.class, EntityDataSerializers.BOOLEAN);

    /** The body lying for each soul, by its UUID, while that body is in its world. Server thread only. */
    private static final Map<UUID, LeftBody> STANDING = new HashMap<>();

    /** Its soul's player object, which a logout or a respawn replaces. Server side only. */
    @Nullable
    private Player owner;
    /** Whether it is Kon who has it, not a Gikon. Server side only. */
    private boolean kon;
    /** When its soul was last told that it is being hurt, by the game time, or 0. */
    private long alarmedAt;

    public LeftBody(EntityType<? extends LeftBody> type, Level level) {
        super(type, level);
        for (PathType harmful : List.of(PathType.WATER, PathType.DANGER_FIRE, PathType.DANGER_OTHER,
                PathType.DANGER_POWDER_SNOW)) {
            setPathfindingMalus(harmful, -1.0F);
        }
    }

    /** What a Gikon has its body do; an empty one does none of it (see {@link #isImmobile}). */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(2, flees(Enemy.class::isInstance));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    /** Kon's way instead: he runs only from what is too big for him, or once badly hurt. */
    private void possess() {
        kon = true;
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(KON_JUMP);
        goalSelector.removeAllGoals(goal -> true);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6) {
            @Override
            protected boolean shouldPanic() {
                return healthShare() < 0.5F && super.shouldPanic();
            }
        });
        goalSelector.addGoal(2, flees(foe -> foe instanceof Enemy && !fights(foe)));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.5F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.5, true));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.3));
        goalSelector.addGoal(6, new RandomStrollGoal(this, 1.2, 40));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(this, Hollow.class, 10, true, false, this::fights));
    }

    private Goal flees(Predicate<LivingEntity> foes) {
        return new AvoidEntityGoal<>(this, LivingEntity.class, FLEES, 1.0, 1.3, foes) {
            /** It may run out of its bounds: within them it finds so few spots that it stands there for seconds. */
            @Override
            public boolean canUse() {
                BlockPos home = getRestrictCenter();
                int bounds = (int) getRestrictRadius();
                clearRestriction();
                boolean runs = super.canUse();
                restrictTo(home, bounds);
                return runs;
            }
        };
    }

    // ---- Kon ----

    /** Whether it is Kon, the Mod Soul, who has this body. Server side. */
    public boolean isKon() {
        return kon;
    }

    /** Whether Kon takes this one on now: not once his host's body has lost half its health, which is all he will risk. */
    private boolean fights(LivingEntity foe) {
        return healthShare() >= 0.5F && kicks(foe);
    }

    /** Whom Kon takes on: a Hollow no bigger than himself, wild and of no soul's pack, and neither leaving nor a student's practice one. */
    private static boolean kicks(LivingEntity foe) {
        return foe instanceof Hollow hollow && hollow.isAlive() && switch (hollow.kind()) {
            case SPIDER, HEXAPODUS, HOUND, SERPENT, FISHBONE_D -> hollow.packOf() == null && !hollow.isPractice() && !hollow.isBaitHeld()
                    && !hollow.isPurifying() && !hollow.isDeparting();
            default -> false;
        };
    }

    /** His kick sends it flying, and leaves it alive whatever makes a blow harder: at most half of what it has to spare. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity foe) || !kicks(foe)) {
            return false;
        }
        float harm = Math.min(KICK, (foe.getHealth() - 1.0F) / 2.0F);
        if (harm > 0.0F) {
            foe.hurt(damageSources().mobAttack(this), harm);
        }
        foe.knockback(SHOVE, getX() - foe.getX(), getZ() - foe.getZ());
        foe.push(0.0, LIFT, 0.0);
        playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.2F);
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (kon && getTarget() != null && !fights(getTarget())) {
            setTarget(null);
        }
        if (kon && onGround() && getNavigation().isInProgress() && getRandom().nextInt(LEAPS_EVERY) == 0) {
            getJumpControl().jump();
        }
    }


    /** A body leaving its world is no longer its soul's; a stopped server's are gone with it. */
    public static void register(IEventBus bus) {
        // Last, so whatever keeps a player from using anything keeps it from this too.
        bus.addListener(EventPriority.LOWEST, LeftBody::onUsed);
        bus.addListener(LeftBody::onHooked);
        bus.addListener(LeftBody::onLeave);
        bus.addListener(LeftBody::onServerStopped);
    }

    // ---- The record's shadow ----

    /**
     * Lays this soul's body out as its record says, or stands it up there with a Gikon in it, any of its bodies before it
     * gone. One that walks and finds its place built over stands on top of what is there.
     */
    public static void stand(ServerLevel level, Player owner, BodyRecord record) {
        LeftBody old = STANDING.remove(owner.getUUID());
        if (old != null) {
            old.discard();
        }
        LeftBody body = new LeftBody(ModEntities.LEFT_BODY.get(), level);
        body.owner = owner;
        body.entityData.set(OWNER, Optional.of(owner.getUUID()));
        body.setCustomName(record.kind() == BodyRecord.Kind.GIGAI
                ? Component.translatable("entity.bleach.left_body.gigai", owner.getName()) : owner.getName());
        body.moveTo(record.at().orElseThrow().pos(), record.yaw(), 0.0F);
        body.setDriven(record.driven());
        if (record.kon()) {
            body.possess();
        }
        body.restrictTo(body.blockPosition(), record.kon() ? KON_ROAMS : ROAMS);
        for (int up = 0; record.driven() && up < ROAMS && !level.noCollision(body); up++) {
            body.setPos(body.getX(), Math.floor(body.getY()) + 1.0, body.getZ());
        }
        body.setYHeadRot(record.yaw());
        body.setYBodyRot(record.yaw());
        body.setHealth(record.health() * body.getMaxHealth());
        // Known before it joins its world, so its first tick finds itself its soul's.
        STANDING.put(owner.getUUID(), body);
        if (!level.addFreshEntity(body)) {
            STANDING.remove(owner.getUUID());
        }
    }

    /**
     * Each {@link #KEEP_TICKS} of a living soul's ticks: the body its record names has where it lies and what is left of it
     * written back, or is laid out again where that place ticks entities and none of its own lies. One a Gikon walks about
     * keeps the place its soul left it, and is stood there again if it strays far. A record in a world that is no more is
     * let go, the soul in its body again.
     */
    public static void keep(Player owner, SoulData data) {
        BodyRecord record = data.body();
        if (!record.kind().isApart() || !(owner.level() instanceof ServerLevel here)) {
            return;
        }
        LeftBody standing = standing(owner.getUUID());
        BodyRecord.Place place = record.at().orElseThrow();
        if (standing != null && standing.named()) {
            standing.write(data);
            if (standing.isDriven() && !standing.position().closerThan(place.pos(), STRAYED)) {
                standing.teleportTo(place.pos().x, place.pos().y, place.pos().z);
            }
            return;
        }
        ServerLevel level = here.getServer().getLevel(place.world());
        if (level == null) {
            data.setBody(BodyRecord.NONE);
        } else if (level.isPositionEntityTicking(BlockPos.containing(place.pos()))) {
            stand(level, owner, record);
        }
    }

    /** The body lying for this soul, or null with none in its world. */
    @Nullable
    public static LeftBody standing(UUID owner) {
        return STANDING.get(owner);
    }

    /** Whether its soul is here and alive and this is the body its record means. */
    private boolean named() {
        return owner != null && !owner.isRemoved() && owner.isAlive() && standing(owner.getUUID()) == this
                && SoulLogic.get(owner).body().kind().isApart();
    }

    /** Whether this is a gigai, not a body its soul was born with. Server side. */
    public boolean isGigai() {
        return owner != null && SoulLogic.get(owner).body().kind() == BodyRecord.Kind.GIGAI;
    }

    /** Whether this is this soul's own body, as its record has it. */
    public boolean isOf(Player soul) {
        return owner == soul && named();
    }

    /** The share of its health it has left. */
    public float healthShare() {
        return getHealth() / getMaxHealth();
    }

    /** Writes where it lies, unless it walks about, and what is left of it to its soul's record, if either has changed. */
    private void write(SoulData data) {
        BodyRecord record = data.body().withHealth(healthShare());
        BodyRecord now = isDriven() ? record : record.movedTo(BodyRecord.Place.of(this), getYRot());
        if (!now.equals(data.body())) {
            data.setBody(now);
        }
    }

    /** On the server one no record names goes in a puff. */
    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && !isRemoved() && !isDeadOrDying() && !named()) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), VANISH_PARTICLES, 0.4, 0.1, 0.4, 0.02);
            discard();
        }
    }

    // ---- What may be done to it ----

    /** Whether its soul may use it yet: not at once, or the hand still held to its mouth would pull it straight back in. */
    public boolean isSettled() {
        return tickCount >= SETTLE_TICKS;
    }

    /**
     * Its soul goes back into it, folds it, or feeds an empty one a Soul Candy from either hand; anyone else is told whose it is, or
     * answered by its Gikon. Seen to here, before the item in hand is: a name tag would rename it, and be spent on it.
     */
    private static void onUsed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof LeftBody body)) {
            return;
        }
        boolean client = event.getLevel().isClientSide();
        if (!client && event.getHand() == InteractionHand.MAIN_HAND) {
            ItemStack other = event.getEntity().getOffhandItem();
            SoulForm.used(event.getEntity(), body, other.getItem() instanceof SoulCandyItem ? other : event.getItemStack());
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(client));
    }

    /** A fishing line passes it by: whoever may not strike it could reel it into lava. */
    private static void onHooked(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof FishingHook && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof LeftBody) {
            event.setCanceled(true);
        }
    }

    /**
     * Its own soul cannot harm it, nor can a player who could not harm its soul; with {@code [soul_form] body_can_die} off,
     * or while its soul is in a game mode that nothing hurts, nothing can but the void. It neither drowns nor stifles, and no fall or shove hurts it, for want of anyone to get it
     * out.
     */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (super.isInvulnerableTo(source)) {
            return true;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return !BleachConfig.get(BleachConfig.SOUL_FORM_BODY_CAN_DIE) || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypes.CRAMMING) || owner != null && (owner.getAbilities().invulnerable
                || source.getEntity() instanceof Player striker && (striker == owner || !striker.canHarmPlayer(owner))
                || Friends.spares(source.getEntity(), owner)
                // A duel costs its soul nothing, so nothing harms what it left behind for one.
                || Duel.isGuest(owner));
    }

    /** Hurt, its soul feels it and its record knows. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && named()) {
            write(SoulLogic.get(owner));
            alarmedAt = SoulForm.bodyHurt(owner, healthShare(), alarmedAt);
        }
        return hurt;
    }

    /** Dead by anything but a command, its soul's life in it goes too. */
    @Override
    public void die(DamageSource source) {
        boolean mine = named();
        super.die(source);
        if (dead && mine) {
            SoulForm.bodyDied(owner);
        }
    }

    /** The kill command only clears it away: its soul lays it out again. */
    @Override
    public void kill() {
        discard();
    }

    /** No potion does anything to a body with nobody in it, neither at once nor over time. */
    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    // ---- How it lies ----

    /** Whether a Gikon has it on its feet, on either side. */
    public boolean isDriven() {
        return entityData.get(DRIVEN);
    }

    /** A Gikon is in it now, or is not: it gets up, or lies down. */
    public void setDriven(boolean driven) {
        entityData.set(DRIVEN, driven);
        refreshDimensions();
    }

    /** One of the things its Gikon, or Kon, says. */
    public Component chatter() {
        return SoulForm.line((kon ? "kon." : "gikon.") + getRandom().nextInt(LINES), getName());
    }

    /** Whose body it is, on either side. */
    public Optional<UUID> ownerId() {
        return entityData.get(OWNER);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(DRIVEN, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DRIVEN.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isDriven() ? UPRIGHT : super.getDefaultDimensions(pose);
    }

    /** With nobody in it, it does nothing of itself, but falls and is carried by water as any body. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || !isDriven();
    }

    @Override
    public boolean isPushable() {
        return isDriven() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (isDriven()) {
            super.pushEntities();
        }
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (isDriven()) {
            super.knockback(strength, x, z);
        }
    }

    /** Nobody makes off with it: not on a lead, nor by boat, minecart, or portal. */
    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    private static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LeftBody body) {
            STANDING.values().remove(body);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        STANDING.clear();
    }
}
