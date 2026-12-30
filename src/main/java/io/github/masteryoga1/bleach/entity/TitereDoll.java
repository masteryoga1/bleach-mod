package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A soul's doll, which Szayelaporro's wing leaves beside him ({@link TeatroGoal}): small, of porcelain, with three gems. One
 * breaks each {@code szayelaporro_titere_gem_ticks}, and harms and hampers its soul, however far off on his ground. It hangs
 * where it was made though he moves on, and any hand but his takes it with one blow, art or use, its soul's own too. It goes
 * with its last gem, once its soul is dead, gone from the server, this world or his ground or none he may harm, and when he
 * falls or goes. A Bakudō on him leaves one that hangs already, and no Negación takes him before his fall.
 */
public class TitereDoll extends EspadaCreature {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("titere"));
    /** What each gem leaves its soul with for 6 seconds, in the order they break. */
    public static final List<Holder<MobEffect>> GEMS =
            List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN);
    private static final EntityDataAccessor<Optional<UUID>> SOUL =
            SynchedEntityData.defineId(TitereDoll.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> LEFT =
            SynchedEntityData.defineId(TitereDoll.class, EntityDataSerializers.INT);

    /** For how many ticks one in a hand stays that is not held. */
    private static final int LET_GO = 5;
    /** The player in whose hand it is, or null for his own; and when it was last held. Server side. */
    @Nullable
    private Player holder;
    private int heldAt;

    public TitereDoll(EntityType<? extends TitereDoll> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** Hangs a doll of this soul here, his. */
    public static TitereDoll of(Szayelaporro owner, ServerPlayer soul, Vec3 at) {
        TitereDoll doll = new TitereDoll(ModEntities.TITERE_DOLL.get(), owner.level());
        doll.setOwner(owner);
        doll.moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        doll.entityData.set(SOUL, Optional.of(soul.getUUID()));
        owner.level().addFreshEntity(doll);
        return doll;
    }

    /**
     * A doll in the hand of an Arrancar player that has his aspect ({@code Madness}): it does nothing by itself, goes where it
     * is held ({@link #holdAt}), and goes once nobody holds it.
     */
    public static TitereDoll inHandOf(Player holder, Vec3 at) {
        TitereDoll doll = new TitereDoll(ModEntities.TITERE_DOLL.get(), holder.level());
        doll.holder = holder;
        doll.setNoAi(true);
        doll.moveTo(at.x, at.y, at.z, holder.getYRot(), 0.0F);
        holder.level().addFreshEntity(doll);
        return doll;
    }

    /** It is held here for now. */
    public void holdAt(Vec3 at, float yaw) {
        heldAt = tickCount;
        moveTo(at.x, at.y, at.z, yaw, 0.0F);
        setYBodyRot(yaw);
    }

    /** Its next gem breaks: what that leaves its soul with. */
    public Holder<MobEffect> breaks() {
        Holder<MobEffect> gem = GEMS.get(GEMS.size() - gemsLeft());
        entityData.set(LEFT, gemsLeft() - 1);
        playSound(ModSounds.TITERE_DOLL_GEM.get(), 1.5F, 1.6F);
        return gem;
    }

    @Override
    protected boolean orphaned() {
        return holder == null ? super.orphaned() : !holder.isAlive() || tickCount - heldAt > LET_GO;
    }

    /** Who holds it does it no harm. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || holder != null && source.getEntity() == holder;
    }

    /** His dolls that hang now. */
    public static List<? extends TitereDoll> hanging(Szayelaporro his) {
        return ((ServerLevel) his.level()).getEntities(ModEntities.TITERE_DOLL.get(), doll -> doll.owner() == his);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOUL, Optional.empty());
        builder.define(LEFT, GEMS.size());
    }

    /** The soul it is of, or null when it is not in this world, or a client does not see it. Both sides. */
    @Nullable
    public Player soul() {
        return entityData.get(SOUL).map(level()::getPlayerByUUID).orElse(null);
    }

    /** How many of its gems are whole. Both sides. */
    public int gemsLeft() {
        return entityData.get(LEFT);
    }

    /** A gem hampers its soul even if something turned its harm. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(owner() instanceof Szayelaporro his) || !(soul() instanceof ServerPlayer soul)
                || !his.onHisGround(soul) || !CeroBeam.mayStrike(his, soul)) {
            vanish();
        } else if (tickCount % BleachConfig.get(BleachConfig.SZAYELAPORRO_TITERE_GEM_TICKS) == 0) {
            Holder<MobEffect> gem = breaks();
            soul.hurt(CeroBeam.sourceOf((ServerLevel) level(), his, this, new CeroBeam.Kind(DAMAGE, true, 1)),
                    (float) BleachConfig.get(BleachConfig.SZAYELAPORRO_TITERE_DAMAGE));
            soul.addEffect(new MobEffectInstance(gem, 120), his);
            if (gemsLeft() == 0 || !soul.isAlive()) {
                vanish();
            }
        }
    }

    /** Any blow that lands on it takes it, and {@link #getHurtSound} is its chime. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        vanish();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TITERE_DOLL_FREED.get();
    }

    /** A soul's hand, in a blow or a use, takes it by all a blow asks, however weak: weakness leaves a bare fist no blow. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return attacker instanceof Player soul && (level().isClientSide() || hurt(damageSources().playerAttack(soul), 1.0F));
    }

    @Override
    protected InteractionResult mobInteract(Player soul, InteractionHand hand) {
        return skipAttackInteraction(soul) ? InteractionResult.sidedSuccess(level().isClientSide()) : InteractionResult.PASS;
    }

    /** Nor is a soul's Bakudō, or any ill of its making, less than a blow: it takes the doll and leaves nothing on it. */
    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        return source instanceof Player && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                ? skipAttackInteraction(source) : super.addEffect(effect, source);
    }

    /** It hangs still: no push, blow, current or piston carries it. */
    @Override
    public void move(MoverType type, Vec3 by) {
    }
}
