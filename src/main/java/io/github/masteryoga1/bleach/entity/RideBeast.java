package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.soul.SpawnSpots;
import io.github.masteryoga1.bleach.world.NelCompany;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The body of a beast to ride ({@link Rides}): a player's, which stays about where it was left and comes as it is whistled
 * for, or a wild one, which comes to whoever holds what it loves, lets that one climb on after three bites, and is its friend
 * once it has sat out the wild ride that follows. It is a beast of flesh, which everyone sees, those without an eye for
 * spirits too. No player's blow harms it; hurt too much by others, it runs home and rests. It is never saved.
 */
public class RideBeast extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> DATA_FRIEND = SynchedEntityData.defineId(RideBeast.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_HEARTS = SynchedEntityData.defineId(RideBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CLOTH = SynchedEntityData.defineId(RideBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(RideBeast.class, EntityDataSerializers.BYTE);
    /** It thinks of food; it throws itself about under its first rider. */
    private static final int WANTS = 1, BUCKS = 2;
    /** For one that flies: that it keeps low. */
    protected static final int FLIES_LOW = 4;

    /** What it does to those it runs down. */
    public static final ResourceKey<DamageType> RAM = ResourceKey.create(Registries.DAMAGE_TYPE, BleachMod.id("ride_ram"));
    private static final float RAM_HARM = 5.0F;
    /** The share of its full speed from which it runs others down, and how hard they fly. */
    private static final double RAMS_FROM = 0.6, RAM_PUSH = 1.3;

    /** How many snacks it takes to be let on, and the ticks of its first, wild ride. */
    public static final int SNACKS = 3, WILD_TICKS = 120;
    /** How long a wild one stays if nobody feeds it, and how near somebody must be for it to stay at all. */
    private static final int STAYS = 6000;
    private static final double KEPT_RANGE = 80.0;
    /** How far from where it was left it strolls. */
    private static final int ROAMS = 5;
    /** How near its friend it stops when it was called, and the ticks it may take to get there before it is set down beside that one. */
    private static final double COMES_TO = 3.0;
    private static final int COMES_WITHIN = 160;

    /** The blocks a second of a ridden creature for each point of its speed over common ground. */
    protected static final double PACE = 43.17;
    /** The share of its full speed at which it goes until it is spurred on. */
    private static final float TROT = 0.68F;
    /** The most it turns in a tick, in degrees. */
    private static final float TURN = 16.0F;
    /** How far each seat is behind the one before it. */
    private static final double NEXT_SEAT = 0.72;
    /** How long after a friend climbed on it is told how to steer, once the game has said how to get off. */
    private static final int GREETS_AFTER = 5;
    private static final double HEALTH = 40.0;
    private static final float HEALTH_PER_HEART = 5.0F;
    private static final ResourceLocation HEARTY = BleachMod.id("ride_hearts");

    private final RideKind kind;

    // Server side, never saved.
    private int age, calling, bucking, hurtAt = -1000, greets;
    private double ridden;
    private Vec3 before = Vec3.ZERO;
    /** How many snacks a wild one has had, and of whom. */
    private final Map<UUID, Integer> snacks = new HashMap<>();

    public RideBeast(EntityType<? extends RideBeast> type, Level level, RideKind kind) {
        super(type, level);
        this.kind = kind;
        setPersistenceRequired();
        if (!level.isClientSide) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(kind.speed() * BleachConfig.get(BleachConfig.RIDE_SPEED) / PACE);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(NeoForgeMod.SWIM_SPEED, 3.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WildRide());
        goalSelector.addGoal(2, new Come());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> kind().eats(stack), false) {
            @Override
            public boolean canUse() {
                return !isVehicle() && super.canUse();
            }
        });
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FRIEND, Optional.empty());
        builder.define(DATA_HEARTS, 1);
        builder.define(DATA_CLOTH, Ride.AS_IT_COMES);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    protected boolean flag(int flag) {
        return (entityData.get(DATA_FLAGS) & flag) != 0;
    }

    protected void flag(int flag, boolean on) {
        byte flags = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? flags | flag : flags & ~flag));
    }

    // ---- What it is, on both sides ----

    public RideKind kind() {
        return kind;
    }

    public boolean isWild() {
        return entityData.get(DATA_FRIEND).isEmpty();
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return entityData.get(DATA_FRIEND).orElse(null);
    }

    public boolean isFriend(@Nullable Entity one) {
        return one != null && one.getUUID().equals(getOwnerUUID());
    }

    /** Whether it is somebody else's and stands about with nobody on it: a hand on it does nothing for this one. */
    public boolean isNothingTo(Player one) {
        return !isWild() && !isVehicle() && !isFriend(one);
    }

    public int hearts() {
        return entityData.get(DATA_HEARTS);
    }

    /** The colour of the cloth it wears, which a wild one has none of. */
    public int cloth() {
        int cloth = entityData.get(DATA_CLOTH);
        return cloth == Ride.AS_IT_COMES ? kind.cloth() : cloth;
    }

    /** Whether it is seen thinking of its snack. */
    public boolean wants() {
        return flag(WANTS);
    }

    /** Whether it throws itself about under its first rider. */
    public boolean bucks() {
        return flag(BUCKS);
    }

    // ---- How it is set down, and goes ----

    /** Lets a wild one out here; null if the world refuses it. */
    @Nullable
    public static RideBeast loose(ServerLevel level, RideKind kind, Vec3 spot) {
        RideBeast beast = at(level, kind, spot, level.getRandom().nextFloat() * 360.0F);
        beast.flag(WANTS, true);
        beast.restrictTo(BlockPos.containing(spot), 12);
        return level.addFreshEntity(beast) ? beast : null;
    }

    /** Sets one that is this player's friend down here; null if the world refuses it. */
    @Nullable
    public static RideBeast of(ServerPlayer friend, RideKind kind, Vec3 spot, float yaw) {
        RideBeast beast = at(friend.serverLevel(), kind, spot, yaw);
        beast.befriend(friend);
        return friend.level().addFreshEntity(beast) ? beast : null;
    }

    /** One for a page to draw, that is somebody's and in no world. */
    public static RideBeast picture(Level level, RideKind kind) {
        RideBeast beast = Rides.type(kind).create(level);
        beast.entityData.set(DATA_FRIEND, Optional.of(Util.NIL_UUID));
        beast.setOnGround(kind != RideKind.RAY);
        beast.pose();
        return beast;
    }

    /** How a picture of it lies, if it is not simply there. */
    protected void pose() {
    }

    /** How far to the side a picture of it is drawn, so that its middle is in the middle. */
    public double pictureOffset() {
        return 0.0;
    }

    /** Gives a picture a cloth of this colour. */
    public void wear(int cloth) {
        entityData.set(DATA_CLOTH, cloth);
    }

    /** A picture's tick: it breathes, and runs on the spot if it is to. */
    public void tickPicture(boolean runs) {
        tickCount++;
        walkAnimation.update(runs ? 0.7F : 0.0F, 0.2F);
    }

    private static RideBeast at(ServerLevel level, RideKind kind, Vec3 spot, float yaw) {
        RideBeast beast = Rides.type(kind).create(level);
        beast.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
        beast.setYHeadRot(yaw);
        beast.setYBodyRot(yaw);
        beast.before = spot;
        return beast;
    }

    /** Makes it this player's. */
    public void befriend(ServerPlayer friend) {
        entityData.set(DATA_FRIEND, Optional.of(friend.getUUID()));
        flag(WANTS, false);
        flag(BUCKS, false);
        stays();
    }

    /** How it is now: its name, its cloth and how fond it is of its friend. */
    public void show(Ride ride) {
        if (getCustomName() == null || !getCustomName().getString().equals(ride.name())) {
            setCustomName(Component.literal(ride.name()));
        }
        entityData.set(DATA_CLOTH, ride.cloth());
        if (hearts() != ride.hearts() || !getAttribute(Attributes.MAX_HEALTH).hasModifier(HEARTY)) {
            entityData.set(DATA_HEARTS, ride.hearts());
            float whole = getHealth() / getMaxHealth();
            getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(HEARTY, HEALTH_PER_HEART * (ride.hearts() - 1), AttributeModifier.Operation.ADD_VALUE));
            setHealth(getMaxHealth() * whole);
        }
    }

    /** It is called, and runs to its friend. */
    public void comes() {
        calling = COMES_WITHIN;
        clearRestriction();
    }

    /** From now on it keeps about where it is. */
    private void stays() {
        calling = 0;
        restrictTo(blockPosition(), ROAMS);
    }

    /** Lets whoever sits on it down, and is gone in a puff. */
    public void leave() {
        ejectPassengers();
        puffs(ParticleTypes.POOF, 24, 0.03);
        playSound(SoundEvents.CHICKEN_EGG, 0.5F, 0.8F);
        discard();
    }

    public void beGlad() {
        playSound(kind.glad(), 1.0F, getVoicePitch());
        puffs(ParticleTypes.HEART, 5, 0.0);
    }

    /** It chews on this, which does it good. */
    public void eat(ItemStack food) {
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F);
        puffs(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), 12, 0.06);
        heal(8.0F);
    }

    private void puffs(ParticleOptions what, int many, double speed) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(what, getX(), getY(0.7), getZ(), many, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, speed);
        }
    }

    // ---- What is done with it ----

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer soul) {
            if (isWild()) {
                touchedWild(soul);
            } else {
                Rides.touched(soul, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A wild one takes a snack out of this player's hand, and after the third of them lets that one climb on. */
    private void touchedWild(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        int had = snacks.getOrDefault(player.getUUID(), 0);
        if (isVehicle()) {
            return;
        }
        if (!Rides.enabled()) {
            Rides.say(player, Rides.words("off"));
        } else if (Rides.record(player).has(kind)) {
            Rides.say(player, Rides.words("have", kind.title()));
        } else if (had >= SNACKS) {
            if (player.startRiding(this)) {
                bucking = WILD_TICKS;
                flag(BUCKS, true);
                flag(WANTS, false);
                playSound(kind.glad(), 1.2F, getVoicePitch());
            }
        } else if (!kind.eats(held)) {
            Rides.say(player, Rides.words("wants", kind.title(), kind.snack().getDescription()));
        } else {
            eat(held);
            puffs(ParticleTypes.HEART, 2, 0.0);
            held.consume(1, player);
            age = 0;
            snacks.put(player.getUUID(), had + 1);
            int more = SNACKS - had - 1;
            Rides.say(player, more > 0 ? Rides.words("likes", kind.title(), more) : Rides.words("climb_on", kind.title()).withStyle(ChatFormatting.GREEN));
        }
    }

    // ---- Who rides it ----

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        // A wild one bears one alone.
        return passenger instanceof Player && getPassengers().size() < (isWild() ? 1 : kind.seats());
    }

    /** Its friend steers it. While it is wild nobody does. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player rider && isFriend(rider) ? rider : null;
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return true;
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(Mth.approachDegrees(getYRot(), rider.getYRot(), TURN), 0.0F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (isControlledByLocalInstance()) {
            steer(rider, ((LivingEntityAccessor) rider).bleach$wantsToJump());
        }
    }

    /** What its rider's own game has it do beside running: it swims, and jumps. */
    protected void steer(Player rider, boolean jumps) {
        Vec3 going = getDeltaMovement();
        if (isInWater()) {
            // It swims with its back out of the water, whoever sits on it, and hops ashore where it meets one.
            if (horizontalCollision && rider.zza > 0.0F) {
                setDeltaMovement(going.x, Math.max(going.y, 0.32), going.z);
            } else if (getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.45 || jumps) {
                setDeltaMovement(going.x, Math.min(0.3, going.y + 0.06), going.z);
            }
        } else if (jumps && onGround()) {
            setDeltaMovement(going.x, kind.leap() * getBlockJumpFactor(), going.z);
            hasImpulse = true;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa * 0.4F, 0.0, rider.zza > 0.0F ? rider.zza : rider.zza * 0.3F);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * Ride.quickness(hearts()) * ground()) * (rider.isSprinting() ? 1.0F : TROT);
    }

    /** The share of its speed it has on the ground it is on. */
    protected float ground() {
        return 1.0F;
    }

    /** Whether it knocks aside whom it runs into at a gallop. */
    protected boolean rams() {
        return true;
    }

    /** How hard it leaps, again and again, under its first rider. */
    protected double hop() {
        return 0.34;
    }

    /** How it is steered, in words, for whoever has just climbed on. */
    protected MutableComponent steering() {
        return Rides.words("steer", Component.keybind("key.sprint"), Component.keybind("key.jump"), Component.keybind("key.sneak"));
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        greets = GREETS_AFTER;
    }

    /** The blocks a second it makes under this rider, here and now. */
    public double paceOf(Player rider) {
        return getRiddenSpeed(rider) * PACE;
    }

    /** The blocks a second it makes at the most, as things are. */
    public double fullSpeed() {
        return getAttributeValue(Attributes.MOVEMENT_SPEED) * PACE * Ride.quickness(hearts());
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float partialTick) {
        int seat = Math.max(0, getPassengers().indexOf(rider));
        return new Vec3(0.0, kind.seatHigh(), kind.seatAhead() - NEXT_SEAT * seat).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Beside it, if there is room, on either side, before or behind it; else where it is. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        double off = (getBbWidth() + rider.getBbWidth()) * 0.5 + 0.3;
        for (float turn : new float[] {90.0F, -90.0F, 180.0F, 0.0F}) {
            Vec3 at = new Vec3(rider.getX(), getY(), rider.getZ()).add(Vec3.directionFromRotation(0.0F, getYRot() + turn).scale(off));
            for (double up = 1.0; up >= -2.0; up--) {
                Vec3 place = DismountHelper.findSafeDismountLocation(rider.getType(), level(), BlockPos.containing(at.x, getY() + up, at.z), false);
                if (place != null) {
                    return place;
                }
            }
        }
        return position();
    }

    // ---- Each tick ----

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            serverTick(server);
        } else if (onGround() && rams() && walkAnimation.speed() > 0.8F && isVehicle()) {
            dust();
        }
    }

    /** What its feet throw up at a gallop. */
    private void dust() {
        BlockState ground = getBlockStateOn();
        if (!ground.isAir()) {
            Vec3 back = Vec3.directionFromRotation(0.0F, getYRot()).scale(-0.1);
            for (int i = 0; i < 2; i++) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), getRandomX(0.5), getY() + 0.1, getRandomZ(0.5), back.x * 15.0, 1.5, back.z * 15.0);
            }
        }
    }

    private void serverTick(ServerLevel server) {
        Vec3 moved = position().subtract(before).multiply(1.0, 0.0, 1.0);
        before = position();
        if (isWild()) {
            runWild(server);
            return;
        }
        ServerPlayer friend = server.getPlayerByUUID(getOwnerUUID()) instanceof ServerPlayer one ? one : null;
        if (friend == null || Rides.bodyOf(friend) != this) {
            // Its friend is gone from this world, or has another body of it there.
            if (tickCount > 1) {
                leave();
            }
            return;
        }
        if (tickCount % 20 == 0 && tickCount - hurtAt > 100) {
            heal(1.0F);
        }
        if (getControllingPassenger() != friend) {
            // Whoever came along goes no further without its friend.
            ejectPassengers();
            ridden = 0.0;
            return;
        }
        calling = 0;
        restrictTo(blockPosition(), ROAMS);
        if (greets > 0 && --greets == 0) {
            Rides.say(friend, steering());
        }
        if (getY() < server.getMinBuildHeight()) {
            // It has run off the edge of the world: who falls by itself is caught, where anybody is.
            Rides.goesHome(this, false);
            return;
        }
        double speed = moved.length();
        if (speed < 3.0) {
            ridden += speed;
        }
        if (rams() && friend.isSprinting() && speed * 20.0 > RAMS_FROM * fullSpeed()) {
            runDown(server, friend, moved);
        }
    }

    /** The blocks its friend has ridden it since this was last asked. */
    public int takeRidden() {
        int blocks = (int) ridden;
        ridden -= blocks;
        return blocks;
    }

    /** Knocks aside what its friend may strike and it runs into. */
    private void runDown(ServerLevel server, ServerPlayer friend, Vec3 moved) {
        AABB ahead = getBoundingBox().inflate(0.35, 0.1, 0.35).move(moved);
        DamageSource blow = new DamageSource(server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(RAM), this, friend);
        for (LivingEntity foe : server.getEntitiesOfClass(LivingEntity.class, ahead, one -> NelCompany.fair(friend, one))) {
            if (foe.hurt(blow, RAM_HARM)) {
                foe.knockback(RAM_PUSH, -moved.x, -moved.z);
                playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.7F);
            }
        }
    }

    private void runWild(ServerLevel server) {
        if (++age > STAYS || tickCount % 20 == 0 && server.getNearestPlayer(getX(), getY(), getZ(), KEPT_RANGE, one -> !one.isSpectator()) == null) {
            leave();
            return;
        }
        if (!bucks()) {
            return;
        }
        if (!(getFirstPassenger() instanceof ServerPlayer rider)) {
            flag(BUCKS, false);
            flag(WANTS, true);
            return;
        }
        age = 0;
        if (bucking % 20 == 0) {
            Rides.say(rider, Rides.words("hold_on", bucking / 20).withStyle(ChatFormatting.YELLOW));
        }
        if (onGround() && bucking % 9 == 0) {
            setDeltaMovement(getDeltaMovement().add(0.0, hop(), 0.0));
            hasImpulse = true;
        }
        if (--bucking <= 0) {
            flag(BUCKS, false);
            getNavigation().stop();
            if (Rides.befriend(rider, kind, this)) {
                beGlad();
            }
        }
    }

    /** Under its first rider it runs this way and that, where there is ground to run on. */
    private final class WildRide extends Goal {
        WildRide() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return bucks() && isVehicle();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getNavigation().isDone() || random.nextInt(25) == 0) {
                Vec3 to = DefaultRandomPos.getPos(RideBeast.this, 9, 3);
                if (to != null) {
                    getNavigation().moveTo(to.x, to.y, to.z, 1.6);
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Whistled for, it runs to its friend; one that finds no way there is set down beside that one. */
    private final class Come extends Goal {
        Come() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return calling > 0 && !isVehicle() && getOwner() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity friend = getOwner();
            if (friend == null) {
                return;
            }
            getLookControl().setLookAt(friend, 30.0F, 30.0F);
            if (distanceToSqr(friend) < COMES_TO * COMES_TO) {
                stays();
                return;
            }
            if (--calling <= 0) {
                Vec3 beside = SpawnSpots.floorNear((ServerLevel) level(), friend, getType(), 2.0, 4.0, 16, 3);
                if (beside != null) {
                    puffs(ParticleTypes.POOF, 16, 0.03);
                    teleportTo(beside.x, beside.y, beside.z);
                }
                stays();
            } else if (calling % 10 == 9) {
                getNavigation().moveTo(friend, 1.75);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    // ---- What is done to it ----

    /** Only what strikes or burns it harms it, no fall, no wall and no thorn; and no player's blow, arrow or art does. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // The void, or a command.
            if (isWild()) {
                leave();
            } else {
                Rides.goesHome(this, false);
            }
            return true;
        }
        Entity foe = source.getEntity();
        boolean ours = foe instanceof Player || foe instanceof OwnableEntity pet && pet.getOwner() instanceof Player;
        if (isWild() || ours || foe == null && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_EXPLOSION) || !super.hurt(source, amount)) {
            return false;
        }
        hurtAt = tickCount;
        return true;
    }

    /** It never dies: hurt as much as that, it runs home. */
    @Override
    public void die(DamageSource source) {
        if (!isRemoved() && !level().isClientSide) {
            Rides.goesHome(this, true);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** It looks where it treads: no garden is trampled by it, however it jumps. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof ServerPlayer player) {
            Rides.gotOff(player, this);
        }
    }

    /** It gets into no boat and no cart. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** Its friend goes through, and whistles for it there. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** So its rider, whom it holds back from a portal too, is told once a second to get off, as at the mod's own gates. */
    @Override
    protected void onInsideBlock(BlockState state) {
        super.onInsideBlock(state);
        if (state.getBlock() instanceof Portal && tickCount % 20 == 0 && getControllingPassenger() instanceof ServerPlayer rider) {
            Rides.say(rider, Rides.words("portal"));
        }
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    protected int getBaseExperienceReward() {
        return 0;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    // ---- How it sounds ----

    @Override
    protected SoundEvent getAmbientSound() {
        return kind.voice();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind.glad();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        super.playStepSound(pos, block);
        if (isVehicle()) {
            playSound(SoundEvents.HOGLIN_STEP, 0.35F, 1.1F);
        }
    }
}
