package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.ResurreccionEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A copy of a soul, made by Szayelaporro's black rain ({@link BlackRainGoal}): in the soul's own skin, which each client
 * finds by its id, with blank eyes that tell the two apart, and with the look of what the soul then held in its main hand and
 * wore, and nothing more of it. Its health, blow and time are the config's, and its reiatsu is his
 * ({@code SoulLogic.reiatsu}). Whatever becomes of its soul, it stands out its time, unless cut down, or he goes.
 */
public class SoulCopy extends EspadaCreature {
    private static final EntityDataAccessor<Optional<UUID>> SOUL =
            SynchedEntityData.defineId(SoulCopy.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> GLOWS =
            SynchedEntityData.defineId(SoulCopy.class, EntityDataSerializers.BOOLEAN);
    /** A modifier of nothing: a stack with an empty list falls back to its item's own. */
    private static final ItemAttributeModifiers NOTHING = ItemAttributeModifiers.EMPTY.withModifierAdded(Attributes.ARMOR,
            new AttributeModifier(BleachMod.id("soul_copy"), 0.0, AttributeModifier.Operation.ADD_VALUE),
            EquipmentSlotGroup.ANY);

    public SoulCopy(EntityType<? extends SoulCopy> type, Level level) {
        super(type, level);
    }

    /** Sets a copy of this soul as it is now here, his. The soul's own stacks are only read. */
    public static SoulCopy of(Szayelaporro owner, ServerPlayer soul, Vec3 at) {
        SoulCopy copy = new SoulCopy(ModEntities.SOUL_COPY.get(), owner.level());
        copy.setUp(owner, at, BleachConfig.SZAYELAPORRO_COPY_HEALTH);
        copy.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BleachConfig.get(BleachConfig.SZAYELAPORRO_COPY_DAMAGE));
        copy.entityData.set(SOUL, Optional.of(soul.getUUID()));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = soul.getItemBySlot(slot);
            if (slot != EquipmentSlot.OFFHAND && !worn.isEmpty()) {
                copy.setItemSlot(slot, likeness(worn));
                copy.setDropChance(slot, 0.0F);
            }
        }
        owner.level().addFreshEntity(copy);
        return copy;
    }

    /** His copies that stand now. */
    static List<SoulCopy> standing(Szayelaporro his) {
        return his.level() instanceof ServerLevel level ? List.copyOf(level.getEntities(ModEntities.SOUL_COPY.get(),
                copy -> copy.isAlive() && copy.owner() == his)) : List.of();
    }

    /** The souls they are of. */
    public static List<UUID> copied(Szayelaporro his) {
        return standing(his).stream().flatMap(copy -> copy.soulId().stream()).toList();
    }

    /**
     * A new stack of the item with this one's look alone: its model, a released blade's too, its dye and trim, and whether
     * a Seele Schneider is formed. So nothing that draws by its name or its owner does, and nothing in it is copied.
     */
    private static ItemStack likeness(ItemStack worn) {
        Set<DataComponentType<?>> seen = Set.of(DataComponents.CUSTOM_MODEL_DATA, DataComponents.DYED_COLOR,
                DataComponents.TRIM, ModComponents.SEELE_FORMED.get());
        ItemStack look = new ItemStack(worn.getItemHolder(), 1, worn.getComponentsPatch().forget(any -> !seen.contains(any)));
        look.set(DataComponents.ATTRIBUTE_MODIFIERS, NOTHING);
        return look;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SOUL, Optional.empty());
        builder.define(GLOWS, false);
    }

    void glow() {
        entityData.set(GLOWS, true);
    }

    /** Whether he is in it ({@link Szayelaporro#evades}): it stands still from then until it goes, whatever its time. */
    public boolean glows() {
        return entityData.get(GLOWS);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || glows();
    }

    /** Outlined in his pink as the game's own Glowing outlines a body, so for those alone who see it. */
    @Override
    public boolean isCurrentlyGlowing() {
        return glows() || super.isCurrentlyGlowing();
    }

    @Override
    public int getTeamColor() {
        return glows() ? Szayelaporro.ROW.look().bladeColour() : super.getTeamColor();
    }

    /** The soul it is a copy of. Both sides. */
    public Optional<UUID> soulId() {
        return entityData.get(SOUL);
    }

    /** With the arm of its blow swung, which the game does for monsters and players alone. Its time over, it goes. */
    @Override
    public void tick() {
        super.tick();
        updateSwingTime();
        if (level() instanceof ServerLevel && !glows()
                && tickCount >= BleachConfig.get(BleachConfig.SZAYELAPORRO_COPY_SECONDS) * 20) {
            vanish();
        }
    }

    /** Each step leaves a few drops of the rain it was made of, which only those who see spirits see. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        if (level() instanceof ServerLevel server) {
            SpiritSenses.particles(server, ResurreccionEvents.dust(BlackRainGoal.COLOUR), getX(), getY() + 0.1, getZ(), 3,
                    0.15, 0.0, 0.15, 0.0);
        }
    }

    /** Whatever he may fight, so never him, another copy or any creature of his. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return owner() != null && owner().canAttack(target);
    }

    /** An axe in its hand is a look too. */
    @Override
    public boolean canDisableShield() {
        return false;
    }

    /** After its own soul, else the nearest of {@link Szayelaporro#souls}, else whoever he fights: one blow a second. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 == 0 && owner() instanceof Szayelaporro his) {
            List<ServerPlayer> souls = his.souls(this);
            LivingEntity next = souls.isEmpty() ? his.getTarget()
                    : souls.stream().filter(soul -> soulId().equals(Optional.of(soul.getUUID()))).findFirst()
                            .orElse(souls.getFirst());
            setTarget(next != null && canAttack(next) ? next : null);
            getNavigation().moveTo(getTarget() != null ? getTarget() : this, 1.0);
        }
        LivingEntity foe = getTarget();
        if (foe != null && canAttack(foe)) {
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
            if (tickCount % 20 == 0 && isWithinMeleeAttackRange(foe) && getSensing().hasLineOfSight(foe)) {
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(foe);
            }
        }
    }
}
