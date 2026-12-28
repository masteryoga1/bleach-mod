package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * A soul's body while the soul is out of it, lying where the soul left it. The soul's record is the truth about it ({@link
 * BodyRecord}): this is never saved, goes with its chunk or with its soul, and is laid out again by its soul's own tick
 * ({@link #keep}) wherever the record says, in whatever world that is. What becomes of it here, a wound or a shove, is
 * written back to the record. One the record no longer names goes on its next tick.
 *
 * <p>It is flesh, not a spirit: everyone sees it and can harm it who could harm its soul as a player. Its own soul uses it
 * to go back in ({@link SoulForm#goBack}); killed, it takes its soul's life with it ({@link SoulForm#bodyDied}).
 */
public class LeftBody extends PathfinderMob {
    /** How often, in a soul's own ticks, its body is looked for and laid out again. */
    public static final int KEEP_TICKS = 20;
    /** Its box, in blocks: about its middle as it lies, as long as may be without filling a corridor. */
    public static final float WIDTH = 0.9F, HEIGHT = 0.4F;
    private static final int VANISH_PARTICLES = 12;
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(LeftBody.class, EntityDataSerializers.OPTIONAL_UUID);

    /** The body lying for each soul, by its UUID, while that body is in its world. Server thread only. */
    private static final Map<UUID, LeftBody> STANDING = new HashMap<>();

    /** Its soul's player object, which a logout or a respawn replaces. Server side only. */
    @Nullable
    private Player owner;

    public LeftBody(EntityType<? extends LeftBody> type, Level level) {
        super(type, level);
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

    /** Lays this soul's body out as its record says, any of its bodies before it gone. */
    public static void stand(ServerLevel level, Player owner, BodyRecord record) {
        LeftBody old = STANDING.remove(owner.getUUID());
        if (old != null) {
            old.discard();
        }
        LeftBody body = new LeftBody(ModEntities.LEFT_BODY.get(), level);
        body.owner = owner;
        body.entityData.set(OWNER, Optional.of(owner.getUUID()));
        body.setCustomName(owner.getName());
        body.moveTo(record.at().orElseThrow().pos(), record.yaw(), 0.0F);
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
     * written back, or is laid out again where that place ticks entities and none of its own lies. A record in a world that
     * is no more is let go, the soul in its body again.
     */
    public static void keep(Player owner, SoulData data) {
        BodyRecord record = data.body();
        if (!record.kind().isApart() || !(owner.level() instanceof ServerLevel here)) {
            return;
        }
        LeftBody standing = standing(owner.getUUID());
        if (standing != null && standing.named()) {
            standing.write(data);
            return;
        }
        BodyRecord.Place place = record.at().orElseThrow();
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
                && SoulLogic.get(owner).body().kind() == BodyRecord.Kind.LEFT;
    }

    /** Whether this is this soul's own body, as its record has it. */
    public boolean isOf(Player soul) {
        return owner == soul && named();
    }

    /** The share of its health it has left. */
    public float healthShare() {
        return getHealth() / getMaxHealth();
    }

    /** Writes where it lies and what is left of it to its soul's record, if either has changed. */
    private void write(SoulData data) {
        BodyRecord now = data.body().movedTo(BodyRecord.Place.of(this), getYRot()).withHealth(healthShare());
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

    /**
     * Its soul goes back into it; anyone else is told whose it is. Answered here, before the item in hand is: a name tag
     * would rename it, and be spent on it.
     */
    private static void onUsed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof LeftBody body)) {
            return;
        }
        boolean client = event.getLevel().isClientSide();
        if (!client && event.getHand() == InteractionHand.MAIN_HAND) {
            SoulForm.used(event.getEntity(), body);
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
                || source.getEntity() instanceof Player striker && (striker == owner || !striker.canHarmPlayer(owner)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && named()) {
            write(SoulLogic.get(owner));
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

    /** Whose body it is, on either side. */
    public Optional<UUID> ownerId() {
        return entityData.get(OWNER);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
    }

    /** With nobody in it, it does nothing of itself, but falls and is carried by water as any body. */
    @Override
    protected boolean isImmobile() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public void knockback(double strength, double x, double z) {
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
