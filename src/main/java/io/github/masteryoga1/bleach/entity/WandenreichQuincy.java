package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.item.QuincyGarbItem;
import io.github.masteryoga1.bleach.quincy.Bloodline;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.Hirenkyaku;
import io.github.masteryoga1.bleach.soul.QuincyNpcLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulKind;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.WarDeeds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Wandenreich, the hidden empire of the Quincy at war with every Shinigami: a living body, which anyone sees
 * and can touch, with a Quincy's soul. It goes for any player who sees spirits ({@link #hunts}), but for a Quincy in the
 * whole of its own uniform, whom it takes for one of its own until that one strikes; for whoever strikes any of them; and
 * for Hollows. The unaware are beneath its notice. At half its health its Blut Vene hardens it.
 */
public abstract class WandenreichQuincy extends Monster implements QuincyArcher {
    /** How far about one that is struck the others hear of it. */
    public static final double CALL_RANGE = 32.0;
    /** The share of its health at which Blut Vene comes on, and what it leaves of a blow. */
    private static final float VENE_AT = 0.5F, VENE_LEAVES = 0.75F;
    protected static final int FLAG_VENE = 1;

    private static final EntityDataAccessor<Byte> DATA_FLAGS =
            SynchedEntityData.defineId(WandenreichQuincy.class, EntityDataSerializers.BYTE);

    /** Who has struck it or one of its own near it: fair game, whatever they are or wear. Not saved. */
    private final Set<UUID> foes = new HashSet<>();
    /** One come with an invasion or a patrol for a soul: it is never saved, and stays while that lasts. */
    private boolean visiting;
    /** The world's time its next step may come. */
    protected long stepAt;

    protected WandenreichQuincy(EntityType<? extends WandenreichQuincy> type, Level level) {
        super(type, level);
    }

    /** Makes it what it is, on the server, once in its life: its soul above all ({@link #ensoul}). */
    protected abstract void setUp();

    /** What felling one is remembered as ({@code Milestones}). */
    public abstract String milestone();

    /** Gives it a Quincy's soul of this tier, with this much reiryoku, full: what its reiatsu is weighed by. */
    protected final void ensoul(int tier, float reiryoku) {
        QuincyNpcLogic.initSoul(getData(SoulAttachments.SOUL), Bloodline.ECHT, tier, reiryoku);
    }

    protected final void setBase(Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    /** Wears or holds this, which it never drops. */
    protected final void equip(EquipmentSlot slot, ItemStack stack) {
        setItemSlot(slot, stack);
        setDropChance(slot, 0.0F);
    }

    /** This weapon for the look alone: what it adds to a blow is the bearer's own. */
    protected static ItemStack forShow(ItemStack weapon) {
        // A list with nothing in it would fall back to the item's own.
        weapon.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BleachMod.id("for_show"), 0.0,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build());
        return weapon;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    protected final boolean flag(int flag) {
        return (entityData.get(DATA_FLAGS) & flag) != 0;
    }

    protected final void setFlag(int flag, boolean on) {
        byte flags = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? flags | flag : flags & ~flag));
    }

    @Override
    public boolean veneShown() {
        return flag(FLAG_VENE);
    }

    /** One never set up, as a summons with data leaves it, is set up as it first ticks. */
    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (!SoulLogic.hasSoul(this)) {
                setUp();
            }
            setFlag(FLAG_VENE, isAlive() && getHealth() <= getMaxHealth() * VENE_AT);
        }
        super.tick();
    }

    // ---- Whom it fights ----

    /**
     * Whom it goes for: whoever struck it or its own, any player who sees spirits but one it takes for its own
     * ({@link #passes}), and the Hollows every Quincy hunts.
     */
    public boolean hunts(LivingEntity target) {
        if (target instanceof WandenreichQuincy) {
            return false;
        }
        if (foes.contains(target.getUUID())) {
            return true;
        }
        return target instanceof Player player ? SoulLogic.seesSpirits(player) && !passes(player) : QuincyNpc.isQuarry(target);
    }

    /** Whether this player passes for one of the Wandenreich: a Quincy and nothing more, in the whole uniform. */
    public static boolean passes(Player player) {
        return SoulKind.of(player) == SoulKind.QUINCY && QuincyGarbItem.isWandenreichSet(player);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return hunts(target) && super.canAttack(target);
    }

    @Override
    public boolean wantsToShoot(LivingEntity target) {
        return hunts(target) && !BakudoEffect.bound(this);
    }

    /** Whether this one struck it or one of its own near it. */
    protected final boolean isFoe(LivingEntity target) {
        return foes.contains(target.getUUID());
    }

    /** Hears that this one struck it or one of its own. */
    private void hears(LivingEntity foe) {
        foes.add(foe.getUUID());
        if (getTarget() == null && canAttack(foe)) {
            setTarget(foe);
        }
    }

    /** Hardened by its Blut Vene, but for what passes through any such thing; and all its own about hear who struck it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hardened = veneShown() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(DamageTypeTags.BYPASSES_EFFECTS);
        boolean hurt = super.hurt(source, hardened ? amount * VENE_LEAVES : amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity foe
                && !(foe instanceof WandenreichQuincy) && !(foe instanceof Player player && player.isCreative())) {
            for (WandenreichQuincy each : level().getEntitiesOfClass(WandenreichQuincy.class,
                    getBoundingBox().inflate(CALL_RANGE), WandenreichQuincy::isAlive)) {
                each.hears(foe);
            }
        }
        return hurt;
    }

    /**
     * A step of Hirenkyaku this way, if its last is long enough ago ({@code rest} ticks), it stands on the ground and
     * nothing binds it. Returns whether it stepped.
     */
    protected final boolean step(Vec3 way, double distance, double least, int rest) {
        long now = level().getGameTime();
        if (now < stepAt || !onGround() || BakudoEffect.bound(this) || !Hirenkyaku.step(this, way, distance, least)) {
            return false;
        }
        stepAt = now + rest;
        return true;
    }

    // ---- Its end ----

    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        // A cancelled death leaves it alive, and a second call does nothing: only a real first death counts.
        if (!wasDead && dead && !level().isClientSide()) {
            WarDeeds.onFelled(this, source);
        }
    }

    /** Makes it one of an invasion's, whose end is its own: never saved, and not gone because nobody is near. */
    public void setVisiting() {
        visiting = true;
    }

    /** As {@link QuincyNpc#saveAsPassenger}: a visiting one goes with its chunk, unwritten. */
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return !visiting && super.saveAsPassenger(tag);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !visiting;
    }

    /** In another world a visiting one would be a new body, no part of what it came with. */
    @Override
    public boolean canUsePortal(boolean riding) {
        return !visiting && super.canUsePortal(riding);
    }

    /** It goes back into the shadows it came by, which anyone sees. Server side. */
    public void withdraw() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            server.sendParticles(ParticleTypes.SQUID_INK, getX(), getY(0.4), getZ(), 24, 0.3, 0.5, 0.3, 0.02);
            playSound(ModSounds.WANDENREICH_SHADOW.get(), 1.0F, 1.0F);
            discard();
        }
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
