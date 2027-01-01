package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.garden.KoiColour;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * A koi of a garden's pond. It comes to who holds food for it, eats out of the hand and what is thrown in, and two that have eaten have a
 * young one. It never goes away by itself. Out of the pond it goes in a bucket, with its colour, its age and its name.
 */
public final class Koi extends AbstractFish {
    /** How long a young one takes to grow up, and how much of that one meal saves it. */
    public static final int YOUNG = 24_000;
    private static final int MEAL = 2_400;
    /** How long it is full after a meal; how long it looks for another one after that; and how long it rests after a young one. */
    private static final int FULL = 200;
    private static final int LOVE = 800;
    private static final int REST = 6_000;
    /** With so many about it a pond is full, and no more are born. */
    public static final int CROWD = 16;
    private static final double POND = 12.0;
    /** How much of it is under water when it swims at the top. */
    private static final double SUNK = 0.19;
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(Koi.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IS_YOUNG = SynchedEntityData.defineId(Koi.class, EntityDataSerializers.BOOLEAN);

    /** How long until it is grown up. */
    private int young;
    private int full;
    private int love;
    private int rest;

    public Koi(EntityType<? extends Koi> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            entityData.set(COLOUR, KoiColour.any(random).ordinal());
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COLOUR, 0);
        builder.define(IS_YOUNG, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.25));
        goalSelector.addGoal(1, new MeetGoal());
        goalSelector.addGoal(2, new EatGoal());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, food -> food.is(BleachTags.KOI_FOOD), false));
        goalSelector.addGoal(4, new RoamGoal());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level) {
            @Override
            protected double getGroundY(Vec3 at) {
                double top = top(BlockPos.containing(at));
                return Double.isNaN(top) ? at.y : top;
            }
        };
    }

    /** How high it swims in this block if that is the uppermost of the water: so that its back just looks out, and its colours are seen. */
    private double top(BlockPos pos) {
        FluidState water = level().getFluidState(pos);
        return water.is(FluidTags.WATER) && level().getFluidState(pos.above()).isEmpty() ? pos.getY() + water.getHeight(level(), pos) - SUNK * getAgeScale() : Double.NaN;
    }

    /** What it has gathered on its way up ends at the top: else it leaps out there, and by the edge of a pond level with the ground it lands on the bank. */
    private void stayIn() {
        Vec3 going = getDeltaMovement();
        if (going.y <= 0.0) {
            return;
        }
        double here = top(blockPosition()), top = Double.isNaN(here) ? top(blockPosition().above()) : here;
        if (getY() + going.y > top) {
            setDeltaMovement(going.x, Math.max(0.0, top - getY()), going.z);
        }
    }

    @Override
    public void travel(Vec3 way) {
        if (isEffectiveAi() && isInWater()) {
            stayIn();
        }
        super.travel(way);
        if (!isEffectiveAi() || !isInWater()) {
            return;
        }
        // On its way down it is let go.
        BlockPos to = getNavigation().isDone() ? null : getNavigation().getTargetPos();
        double top = to != null && to.getY() < getBlockY() ? Double.NaN : top(blockPosition());
        if (!Double.isNaN(top)) {
            // What a fish sinks by is taken back, as its eyes may be out of the water here.
            addDeltaMovement(new Vec3(0.0, Mth.clamp((top - getY()) * 0.1, -0.01, 0.01) + (isEyeInFluid(FluidTags.WATER) ? 0.0 : 0.005), 0.0));
        }
    }

    public KoiColour colour() {
        return KoiColour.of(entityData.get(COLOUR));
    }

    public void setColour(KoiColour colour) {
        entityData.set(COLOUR, colour.ordinal());
        refreshDimensions();
    }

    @Override
    public boolean isBaby() {
        return entityData.get(IS_YOUNG);
    }

    @Override
    public void setBaby(boolean baby) {
        setYoung(baby ? YOUNG : 0);
    }

    private void setYoung(int left) {
        young = Math.max(0, left);
        if (isBaby() != young > 0) {
            entityData.set(IS_YOUNG, young > 0);
            refreshDimensions();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (COLOUR.equals(key) || IS_YOUNG.equals(key)) {
            refreshDimensions();
        }
    }

    /** A young one is less than half as long, and a goldfish not much longer. */
    @Override
    public float getAgeScale() {
        return (isBaby() ? 0.45F : 1.0F) * (colour() == KoiColour.GOLDFISH ? 0.6F : 1.0F);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Whether the pond has frozen about it. */
    private boolean isIced() {
        return level().getBlockState(BlockPos.containing(getX(), getEyeY(), getZ())).is(BlockTags.ICE);
    }

    /** It sleeps in the ice till that melts, and takes no harm. */
    @Override
    public boolean isInWall() {
        return super.isInWall() && !isIced();
    }

    @Override
    protected void handleAirSupply(int left) {
        if (isIced()) {
            setAirSupply(getMaxAirSupply());
        } else {
            super.handleAirSupply(left);
        }
    }

    @Override
    public void aiStep() {
        if (isIced()) {
            // Else it flops about in there.
            verticalCollision = false;
        }
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        if (young > 0) {
            setYoung(young - 1);
        }
        full = Math.max(0, full - 1);
        love = Math.max(0, love - 1);
        rest = Math.max(0, rest - 1);
        if (love > 0 && tickCount % 20 == 0) {
            hearts(1);
        }
    }

    private void hearts(int count) {
        ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.3, getZ(), count, 0.25, 0.1, 0.25, 0.0);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(BleachTags.KOI_FOOD)) {
            InteractionResult result = super.mobInteract(player, hand);
            if (result.consumesAction() && isRemoved() && player instanceof ServerPlayer keeper) {
                Garden.note(keeper, colour().noted());
            }
            return result;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (full > 0) {
            player.displayClientMessage(Component.translatable("message.bleach.koi.full"), true);
            return InteractionResult.CONSUME;
        }
        ItemStack bite = held.copyWithCount(1);
        held.consume(1, player);
        eat(bite, player instanceof ServerPlayer keeper ? keeper : null);
        return InteractionResult.SUCCESS;
    }

    /** It eats one of this, which this player gave it, and a young one grows by it; a grown one looks for another that has eaten. */
    private void eat(ItemStack food, @Nullable ServerPlayer keeper) {
        full = FULL;
        playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.4F + 0.2F * random.nextFloat());
        ((ServerLevel) level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food), getX(), getY() + getBbHeight(), getZ(), 6, 0.1, 0.05, 0.1, 0.04);
        heal(4.0F);
        if (young > 0) {
            setYoung(young - MEAL);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.3, getZ(), 4, 0.2, 0.2, 0.2, 0.0);
        } else if (rest == 0) {
            if (crowd() < CROWD) {
                love = LOVE;
                hearts(5);
            } else if (keeper != null) {
                keeper.displayClientMessage(Component.translatable("message.bleach.koi.crowd"), true);
            }
        }
        if (keeper != null) {
            Garden.note(keeper, colour().noted());
        }
    }

    private int crowd() {
        return level().getEntitiesOfClass(Koi.class, getBoundingBox().inflate(POND, POND / 2.0, POND)).size();
    }

    public boolean isLooking() {
        return love > 0 && !isBaby() && isAlive();
    }

    /** These two have a young one, and rest. */
    @Nullable
    public Koi spawnYoung(Koi other) {
        love = other.love = 0;
        rest = other.rest = REST;
        Koi child = crowd() < CROWD ? ModEntities.KOI.get().create(level()) : null;
        if (child == null) {
            return null;
        }
        child.setColour(KoiColour.young(colour(), other.colour(), random));
        child.setBaby(true);
        child.moveTo(getX(), getY(), getZ(), random.nextFloat() * 360.0F, 0.0F);
        level().addFreshEntity(child);
        hearts(7);
        return child;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Colour", colour().key());
        tag.putInt("Young", young);
        tag.putInt("Rest", rest);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Colour")) {
            setColour(KoiColour.of(tag.getString("Colour")));
        }
        setYoung(tag.getInt("Young"));
        rest = tag.getInt("Rest");
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.KOI_BUCKET.get());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putString("Colour", colour().key());
            tag.putInt("Young", young);
            tag.putInt("Rest", rest);
        });
    }

    /** A bucket that says no colour, as one just made, leaves it the one it came with. */
    @Override
    @SuppressWarnings("deprecation")
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Colour")) {
            setColour(KoiColour.of(tag.getString("Colour")));
        }
        setYoung(tag.getInt("Young"));
        rest = tag.getInt("Rest");
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.TROPICAL_FISH_FLOP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TROPICAL_FISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TROPICAL_FISH_DEATH;
    }

    /** It swims here and there, mostly at the top of the pond. */
    private final class RoamGoal extends RandomSwimmingGoal {
        private RoamGoal() {
            super(Koi.this, 0.8, 50);
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            Vec3 at = super.getPosition();
            if (at == null || random.nextInt(4) == 0) {
                return at;
            }
            BlockPos.MutableBlockPos up = BlockPos.containing(at).mutable();
            for (int i = 0; i < 8 && level().getFluidState(up.above()).is(FluidTags.WATER); i++) {
                up.move(Direction.UP);
            }
            return Vec3.atBottomCenterOf(up);
        }
    }

    /** Two that have eaten swim to each other. */
    private final class MeetGoal extends Goal {
        private static final int TOGETHER = 30;
        @Nullable
        private Koi other;
        private int near;

        private MeetGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isLooking()) {
                return false;
            }
            other = level().getEntitiesOfClass(Koi.class, getBoundingBox().inflate(8.0, 4.0, 8.0), koi -> koi != Koi.this && koi.isLooking()).stream().min(Comparator.comparingDouble(Koi.this::distanceToSqr)).orElse(null);
            return other != null;
        }

        @Override
        public boolean canContinueToUse() {
            return other != null && isLooking() && other.isLooking();
        }

        @Override
        public void start() {
            near = 0;
        }

        @Override
        public void stop() {
            other = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (distanceToSqr(other) > 1.5) {
                getNavigation().moveTo(other, 1.1);
            } else if (++near >= reducedTickDelay(TOGETHER)) {
                spawnYoung(other);
            }
        }
    }

    /** It swims to what is thrown in, and eats of it. */
    private final class EatGoal extends Goal {
        /** How long it tries to get to some, and how long it leaves all of it alone after that: it may lie in the pond next door. */
        private static final int TRIES = 160, GIVES_UP = 600;
        @Nullable
        private ItemEntity food;
        private int until, notBefore;

        private EatGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (full > 0 || tickCount < notBefore || random.nextInt(reducedTickDelay(10)) != 0) {
                return false;
            }
            List<ItemEntity> there = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8.0, 4.0, 8.0), this::isFood);
            food = there.stream().min(Comparator.comparingDouble(Koi.this::distanceToSqr)).orElse(null);
            until = tickCount + TRIES;
            return food != null;
        }

        private boolean isFood(ItemEntity item) {
            return item.isAlive() && item.isInWater() && item.getItem().is(BleachTags.KOI_FOOD);
        }

        @Override
        public boolean canContinueToUse() {
            return food != null && full == 0 && isFood(food) && distanceToSqr(food) < 144.0;
        }

        @Override
        public void stop() {
            food = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (distanceToSqr(food) > 1.2) {
                if (tickCount > until) {
                    notBefore = tickCount + GIVES_UP;
                    food = null;
                } else {
                    getNavigation().moveTo(food, 1.2);
                }
                return;
            }
            ItemStack left = food.getItem().copy();
            ServerPlayer keeper = food.getOwner() instanceof ServerPlayer player ? player : null;
            eat(left.split(1), keeper);
            if (left.isEmpty()) {
                food.discard();
            } else {
                food.setItem(left);
            }
        }
    }
}
