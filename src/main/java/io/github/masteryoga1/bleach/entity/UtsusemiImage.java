package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.FlashStep;
import io.github.masteryoga1.bleach.soul.KidoSmoke;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * The image a soul leaves behind it with {@link io.github.masteryoga1.bleach.soul.Utsusemi}: drawn as the soul stood then,
 * still, in all it wore and held. It is a living entity only so that a creature can take it for its foe; it has no soul to
 * be felt or devoured, moves for nothing, and holds nobody up. The first blow, shot or art of anyone but its own soul goes
 * through it and bursts it, as its time and the end of its soul do. Whoever it had fooled loses it then, and picks the soul
 * out again half a second later, or at once if the time ran out.
 */
public class UtsusemiImage extends LivingEntity {
    /** The entity id of whose image it is, for its renderer too. */
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(UtsusemiImage.class, EntityDataSerializers.INT);
    /** Ticks after it bursts until those it fooled can pick its soul out again. */
    private static final int STARTLED_TICKS = 10;
    /** The double of its soul it is drawn as, made on its first tick on a client. Its renderer's alone. */
    @Nullable
    public Player twin;
    /** How many ticks it stands. Server side only, as the two below. */
    private int life;
    private List<Mob> fooled = List.of();
    private long fooledUntil;

    public UtsusemiImage(EntityType<? extends UtsusemiImage> type, Level level) {
        super(type, level);
    }

    /** Leaves this soul's image where it stands, as it is turned, for this many ticks. */
    public static UtsusemiImage leave(ServerPlayer soul, int ticks) {
        UtsusemiImage image = new UtsusemiImage(ModEntities.UTSUSEMI.get(), soul.level());
        image.moveTo(soul.position(), soul.getYRot(), soul.getXRot());
        image.setYHeadRot(soul.getYRot());
        image.setYBodyRot(soul.getYRot());
        image.entityData.set(DATA_OWNER, soul.getId());
        image.life = ticks;
        soul.level().addFreshEntity(image);
        return image;
    }

    /** These have taken it for its soul, and are marked lost to that until this game time. */
    public void fool(List<Mob> mobs, long until) {
        fooled = mobs;
        fooledUntil = until;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER, -1);
    }

    /** Whose image it is, while that soul lives in its world, or null. Both sides. */
    @Nullable
    public Player owner() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof Player soul && soul.isAlive() ? soul : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && !isRemoved() && (tickCount >= life || owner() == null)) {
            goOut(server);
        }
    }

    /** Any harm somebody does it bursts it, but its own soul's, a friend's, or one's that could not touch that soul either. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel server) || isRemoved()) {
            return false;
        }
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Player soul = owner();
            Entity striker = source.getEntity();
            if (soul == null || striker == null || striker == soul || Friends.spares(soul, striker)
                    || striker instanceof LivingEntity living && SpiritEvents.cannotTouch(living, soul)) {
                return false;
            }
        }
        goOut(server);
        return true;
    }

    public static void register(IEventBus bus) {
        bus.addListener(UtsusemiImage::onShot);
    }

    /** Its own soul's arrows and the like fly on through it: there is nothing there to stop them. */
    private static void onShot(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof UtsusemiImage image
                && event.getProjectile().getOwner() instanceof Player shooter && shooter == image.owner()) {
            event.setCanceled(true);
        }
    }

    private void goOut(ServerLevel server) {
        FlashStep.effects(server, owner() instanceof LivingEntity soul ? soul : this, position(), Vec3.ZERO);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.8F, 1.4F);
        discard();
    }

    /** However it goes, those it fooled let go of it. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (level().isClientSide()) {
            return;
        }
        long now = level().getGameTime();
        for (Mob mob : fooled) {
            if (mob.isRemoved()) {
                continue;
            }
            if (mob.getTarget() == this) {
                mob.setTarget(null);
            }
            if (mob.getBrain().isMemoryValue(MemoryModuleType.ATTACK_TARGET, this)) {
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            // Its own mark only: a smoke cast since has put a later one in its place.
            KidoSmoke.Lost lost = mob.getData(SoulAttachments.LOST);
            if (lost.until() == fooledUntil && fooledUntil > now + STARTLED_TICKS) {
                mob.setData(SoulAttachments.LOST, new KidoSmoke.Lost(lost.from(), now + STARTLED_TICKS));
            }
        }
        fooled = List.of();
    }

    // ---- It is not there ----

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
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

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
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
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public void kill() {
        discard();
    }

    @Override
    protected void onBelowWorld() {
        discard();
    }

    // ---- What it wears is its renderer's to know ----

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
