package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.pet.Pet;
import io.github.masteryoga1.bleach.pet.PetKind.Gait;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.Pets;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpawnSpots;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.WalkAnimationState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/**
 * The body of a little spirit ({@link Pets}): a player's, which keeps near it, or a wild one, which can be seen thinking of
 * what it would love to eat, comes to whoever holds that, and after three is that one's friend. It is no creature, so no
 * blow, blast, shot or art finds it, no Hollow hunts it and nothing senses it. Only those who see spirits see it. It goes
 * straight for where it wants to be, and is set down beside its friend where it finds no way. It is never saved.
 */
public final class SpiritPet extends Entity {
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SpiritPet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_FRIEND = SynchedEntityData.defineId(SpiritPet.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_RIBBON = SynchedEntityData.defineId(SpiritPet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(SpiritPet.class, EntityDataSerializers.BYTE);
    /** It thinks of food; it sits; it sleeps; it cowers, as there is a fight. */
    private static final int WANTS = 1, SITS = 2, SLEEPS = 4, SHY = 8;
    private static final String KIND = "Kind";
    /** The event that it does its trick, and the ticks that takes. */
    private static final byte TRICK = 70;
    public static final int TRICK_TICKS = 20;

    /** How many snacks make a friend, and the ticks it chews on each. */
    public static final int SNACKS = 3;
    public static final int CHEWS = 20;
    /** How long a wild one stays if nobody feeds it, and how near somebody who sees it must be for it to stay at all. */
    private static final int STAYS = 6000;
    private static final double KEPT_RANGE = 64.0;
    /** How far off it sees its snack in a hand, and how close somebody may run past a wild one before it shies away. */
    private static final double SMELLS = 12.0, SHY_RANGE = 5.0;
    /** How far from its friend it lets itself fall behind, how near it comes then, and where it gives up walking. */
    private static final double FOLLOWS = 4.5, NEAR = 2.2, LOST = 18.0;
    /** The ticks it may be held up on its way before it is set down beside its friend. */
    private static final int HELD_UP = 40;
    /** How near a ball it takes it, and its friend it gives it back; how far it goes for one; and the ticks after which it has it by magic. */
    private static final double TAKES = 1.0, GIVES = 2.1, FETCHES = 48.0;
    private static final int FETCH_TICKS = 160, FLIES = 12;
    /** Its speeds in blocks a tick: strolling, and the most as it catches up. */
    private static final double STROLL = 0.09, RUN = 0.42;
    private static final double GRAVITY = 0.08, LEAP = 0.42, HOP = 0.3;
    /** How high over the ground one that flies goes. */
    private static final double HOVER = 1.1;
    /** The ticks of rest after which it sits down, and falls asleep. */
    private static final int SITS_AFTER = 100, SLEEPS_AFTER = 1200;
    /** For how long after a blow there is a fight. */
    private static final int FIGHT_TICKS = 100;

    // Server side, never saved.
    private int chewing, restless, resting, heldUp, age, growledAt = -10_000;
    private boolean staying, following;
    /** The ball it was thrown, which it fetches, carries to its friend and gives back; and whether it had it a tick ago. */
    @Nullable
    private ItemEntity ball;
    private boolean carries;
    private int fetching;
    /** How many snacks a wild one has had so far, and of whom. */
    private final Map<UUID, Integer> snacks = new HashMap<>();
    @Nullable
    private Vec3 goal;
    private final Set<Integer> toldOf = new HashSet<>();

    // Client side: where the server last had it, how its legs go, where it looks and how far its trick is.
    private int lerpSteps;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYRot;
    public final WalkAnimationState walk = new WalkAnimationState();
    public float headYaw, headYawO, headPitch, headPitchO, sitting, sittingO;
    public int trick;

    public SpiritPet(EntityType<? extends SpiritPet> type, Level level) {
        super(type, level);
    }

    @Nullable
    private static SpiritPet at(ServerLevel level, PetKind kind, Vec3 spot) {
        SpiritPet pet = ModEntities.SPIRIT_PET.get().create(level);
        if (pet == null) {
            return null;
        }
        pet.entityData.set(DATA_KIND, kind.ordinal());
        pet.moveTo(spot.x, spot.y, spot.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        return pet;
    }

    /** Lets a wild one out here; null if the world refuses it. */
    @Nullable
    public static SpiritPet loose(ServerLevel level, PetKind kind, Vec3 spot) {
        SpiritPet pet = at(level, kind, spot);
        if (pet == null) {
            return null;
        }
        pet.flag(WANTS, true);
        return level.addFreshEntity(pet) ? pet : null;
    }

    /** Sets one that is this player's friend down beside it; null where there is no room for one yet. */
    @Nullable
    public static SpiritPet beside(ServerPlayer player, PetKind kind) {
        Vec3 spot = spotBeside(player, kind);
        SpiritPet pet = spot == null ? null : at(player.serverLevel(), kind, spot);
        if (pet == null) {
            return null;
        }
        pet.follow(player);
        pet.faceTo(player.position(), 360.0F);
        if (!player.level().addFreshEntity(pet)) {
            return null;
        }
        pet.puff();
        return pet;
    }

    /** The floor near this player, or, where it stands on none or there is no room, its own place for one that flies. */
    @Nullable
    private static Vec3 spotBeside(ServerPlayer player, PetKind kind) {
        Vec3 floor = SpawnSpots.floorNear(player.serverLevel(), player, ModEntities.SPIRIT_PET.get(), 1.0, 3.0, 10, 3);
        boolean free = player.onGround() || flies(kind);
        return floor != null ? floor : free && !player.isInLava() ? player.position() : null;
    }

    private static boolean flies(PetKind kind) {
        return kind.gait() == Gait.FLY || kind.gait() == Gait.FLOAT;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, PetKind.CAT.ordinal());
        builder.define(DATA_FRIEND, Optional.empty());
        builder.define(DATA_RIBBON, Pet.NO_RIBBON);
        builder.define(DATA_FLAGS, (byte) 0);
    }

    private boolean flag(int flag) {
        return (entityData.get(DATA_FLAGS) & flag) != 0;
    }

    private void flag(int flag, boolean on) {
        byte flags = entityData.get(DATA_FLAGS);
        entityData.set(DATA_FLAGS, (byte) (on ? flags | flag : flags & ~flag));
    }

    // ---- What it is, on both sides ----

    public PetKind kind() {
        return PetKind.byId(entityData.get(DATA_KIND));
    }

    public boolean isWild() {
        return entityData.get(DATA_FRIEND).isEmpty();
    }

    /** Its friend, where that one is in this world. */
    @Nullable
    public Player friend() {
        return entityData.get(DATA_FRIEND).map(level()::getPlayerByUUID).orElse(null);
    }

    public int ribbon() {
        return entityData.get(DATA_RIBBON);
    }

    /** Whether it is seen thinking of its snack. */
    public boolean wants() {
        return flag(WANTS);
    }

    public boolean isSitting() {
        return flag(SITS);
    }

    public boolean isAsleep() {
        return flag(SLEEPS);
    }

    /** Whether there is a fight about it, in which it keeps out of everybody's way. */
    public boolean isShy() {
        return flag(SHY);
    }

    /**
     * Whether this player's crosshair finds it: with an empty hand, or something for it in it, and in no fight. With a blade
     * in hand, or a foe about, it never stands between a player and what that one strikes.
     */
    public boolean mayBeTouched(Player player) {
        ItemStack held = player.getMainHandItem();
        return !isShy() && (held.isEmpty() || kind().eats(held) || held.getItem() instanceof DyeItem || held.is(Items.NAME_TAG));
    }

    // ---- What is done with it ----

    /** Makes it this player's. */
    public void follow(ServerPlayer player) {
        entityData.set(DATA_FRIEND, Optional.of(player.getUUID()));
        goal = null;
    }

    /** How it is now: its name, its ribbon and whether it is hungry. */
    public void show(Pet pet, long now) {
        if (getCustomName() == null || !getCustomName().getString().equals(pet.name())) {
            setCustomName(Component.literal(pet.name()));
        }
        entityData.set(DATA_RIBBON, pet.ribbon());
        flag(WANTS, pet.isHungry(now));
    }

    /** A wild one takes a snack out of this player's hand; with the last from the same hand, they are friends. */
    public void takes(ServerPlayer player, ItemStack held) {
        if (Pets.record(player).has(kind())) {
            Pets.say(player, Component.translatable("message.bleach.pet.have", kind().title()));
            return;
        }
        if (chewing > 0) {
            return;
        }
        eat(held);
        held.consume(1, player);
        age = 0;
        int had = snacks.merge(player.getUUID(), 1, Integer::sum);
        if (had < SNACKS) {
            Pets.say(player, Component.translatable("message.bleach.pet.likes", kind().title(), SNACKS - had));
        } else if (Pets.befriend(player, kind(), this)) {
            beGlad();
            doTrick();
            snacks.remove(player.getUUID());
            anotherFor(player);
        }
    }

    /** Whoever else fed this one before it went with its new friend finds another in its place, which knows of that: two may feed one together, and neither for nothing. */
    private void anotherFor(ServerPlayer friend) {
        List<ServerPlayer> others = souls(friend.serverLevel()).filter(soul -> snacks.containsKey(soul.getUUID()) && !Pets.record(soul).has(kind()) && soul.distanceToSqr(this) < KEPT_RANGE * KEPT_RANGE).toList();
        SpiritPet another = others.isEmpty() ? null : loose(friend.serverLevel(), kind(), position());
        if (another != null) {
            others.forEach(soul -> {
                another.snacks.put(soul.getUUID(), snacks.get(soul.getUUID()));
                soul.sendSystemMessage(Component.translatable("message.bleach.pet.another", kind().title(), friend.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            });
            another.puff();
        }
        snacks.clear();
    }

    /** It chews on this. */
    public void eat(ItemStack food) {
        chewing = CHEWS;
        wake();
        sound(SoundEvents.GENERIC_EAT, 0.5F, 1.5F);
        puffs(new ItemParticleOption(ParticleTypes.ITEM, food.copyWithCount(1)), 8, 0.05);
        puffs(ParticleTypes.HEART, 2, 0.0);
    }

    public void beGlad() {
        wake();
        sound(kind().happy(), 0.6F, kind().pitch());
        puffs(ParticleTypes.HEART, 3, 0.0);
    }

    public void doTrick() {
        level().broadcastEntityEvent(this, TRICK);
    }

    public void setStaying(boolean stays) {
        staying = stays;
        wake();
        flag(SITS, stays);
    }

    public boolean isStaying() {
        return staying;
    }

    /** Runs after this ball and brings it back; false where it has other cares. */
    public boolean fetch(ItemEntity thrown) {
        if (isShy()) {
            return false;
        }
        wake();
        if (ball != null && ball.getVehicle() == this) {
            // One mouth holds one ball.
            letGo(ball);
        }
        ball = thrown;
        carries = false;
        fetching = heldUp = 0;
        return true;
    }

    /** Takes this ball into its mouth, out of which nobody has it: it gives it to its friend itself. */
    private boolean take(ItemEntity thrown) {
        boolean rides = thrown.startRiding(this, true);
        if (rides) {
            thrown.setNeverPickUp();
        } else {
            thrown.setNoPickUpDelay();
        }
        return rides;
    }

    /** Whoever comes by may have it again. */
    private static void letGo(ItemEntity held) {
        held.stopRiding();
        held.setNoPickUpDelay();
    }

    /** Whatever takes it away, the ball in its mouth goes back into its friend's bag, or stays there where that one cannot have it now. */
    private void giveBack(boolean asleep) {
        ItemEntity held = ball;
        ball = null;
        if (held == null || held.getVehicle() != this || !(level() instanceof ServerLevel server)) {
            return;
        }
        letGo(held);
        ServerPlayer friend = entityData.get(DATA_FRIEND).map(server.getServer().getPlayerList()::getPlayer).orElse(null);
        if (friend == null || !friend.isAlive() || friend.isSpectator() || Duel.isGuest(friend) || held.isRemoved()) {
            return;
        }
        ItemStack toy = held.getItem().copy();
        if (asleep) {
            // None may leave the world while it goes through those that are to sleep: this one is empty at once, and gone after.
            held.setItem(ItemStack.EMPTY);
            server.getServer().tell(new TickTask(server.getServer().getTickCount(), held::discard));
        } else {
            held.discard();
        }
        friend.getInventory().placeItemBackInInventory(toy);
    }

    @Override
    public void remove(RemovalReason reason) {
        giveBack(false);
        super.remove(reason);
    }

    /** As its friend goes far off at once, the land about it may fall asleep before the two are together again, and with it all that is never saved. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        giveBack(true);
    }

    /** Goes home in a puff. */
    public void leave() {
        puff();
        discard();
    }

    public boolean growledWithin(int ticks) {
        return tickCount - growledAt < ticks;
    }

    public boolean hasToldOf(int id) {
        return toldOf.contains(id);
    }

    public void growlAt(Entity foe) {
        growledAt = tickCount;
        toldOf.add(foe.getId());
        wake();
        faceTo(foe.position(), 180.0F);
    }

    private void wake() {
        resting = 0;
        flag(SLEEPS, false);
        flag(SITS, staying);
    }

    private void puff() {
        puffs(ParticleTypes.POOF, 8, 0.02);
        sound(SoundEvents.CHICKEN_EGG, 0.3F, 1.6F);
    }

    private void puffs(ParticleOptions what, int many, double speed) {
        if (level() instanceof ServerLevel level) {
            SpiritSenses.particles(level, what, getX(), getY() + 0.45, getZ(), many, 0.22, 0.2, 0.22, speed);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        SpiritSenses.play(this, sound, SoundSource.NEUTRAL, volume, pitch * Mth.nextFloat(random, 0.95F, 1.05F), false);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !mayBeTouched(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer soul && SoulLogic.seesSpirits(soul)) {
            Pets.touched(soul, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TRICK) {
            trick = TRICK_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- Each tick ----

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            clientTick();
            return;
        }
        if (chewing > 0) {
            chewing--;
        }
        if (tickCount % 10 == 0) {
            flag(SHY, fightNear(server));
        }
        if (random.nextInt(500) == 0 && !isAsleep()) {
            sound(kind().voice(), 0.4F, kind().pitch());
        }
        if (isWild()) {
            runWild(server);
        } else if (friend() instanceof ServerPlayer friend && Pets.bodyOf(friend) == this) {
            keepNear(friend);
        } else if (tickCount > 1) {
            // Its friend is gone from this world, or has another body of it beside them.
            discard();
        }
    }

    /** Whether anybody near it strikes or is struck. */
    private boolean fightNear(ServerLevel server) {
        return server.players().stream().filter(player -> player.distanceToSqr(this) < 100.0).anyMatch(player ->
                player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < FIGHT_TICKS
                        || player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() < FIGHT_TICKS);
    }

    private static Stream<ServerPlayer> souls(ServerLevel level) {
        return level.players().stream().filter(player -> !player.isSpectator() && player.isAlive() && SoulLogic.seesSpirits(player));
    }

    @Nullable
    private ServerPlayer nearest(ServerLevel server, double within, Predicate<ServerPlayer> which) {
        return souls(server).filter(soul -> soul.distanceToSqr(this) <= within * within && which.test(soul)).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean holdsSnack(Player player) {
        return kind().eats(player.getMainHandItem()) || kind().eats(player.getOffhandItem());
    }

    /** A wild one comes to who holds its snack, shies away from who runs at it, and else strolls about. */
    private void runWild(ServerLevel server) {
        if (++age > STAYS || tickCount % 20 == 0 && nearest(server, KEPT_RANGE, soul -> true) == null) {
            leave();
            return;
        }
        ServerPlayer feeder = nearest(server, SMELLS, this::holdsSnack);
        if (feeder != null) {
            wake();
            go(distanceTo(feeder) > NEAR ? feeder.position() : null, STROLL * 1.8);
            faceTo(feeder.position(), 15.0F);
            return;
        }
        ServerPlayer runner = nearest(server, SHY_RANGE, Player::isSprinting);
        if (runner != null) {
            Vec3 away = position().subtract(runner.position()).multiply(1.0, 0.0, 1.0);
            goal = position().add((away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : away.normalize()).scale(5.0));
            restless = 30;
            wake();
            go(goal, RUN * 0.6);
            return;
        }
        stroll(position(), 5.0);
    }

    /** Keeps by its friend: after that one if it is far, else about it, and by and by it sits down. */
    private void keepNear(ServerPlayer friend) {
        double far = distanceTo(friend);
        if (ball != null) {
            play(friend, ball, far);
            return;
        }
        if (staying && far < LOST * 1.5) {
            go(null, 0.0);
            if (++resting > SLEEPS_AFTER) {
                flag(SLEEPS, true);
            }
            return;
        }
        if (staying) {
            setStaying(false);
        }
        if (far > LOST || heldUp > HELD_UP) {
            catchUp(friend);
            return;
        }
        // What its friend holds out for it brings it within reach.
        following = far > FOLLOWS || (following || holdsSnack(friend)) && far > NEAR;
        if (!following) {
            heldUp = 0;
            stroll(friend.position(), 3.0);
            return;
        }
        wake();
        goal = null;
        Vec3 before = position();
        go(friend.position(), Mth.clamp((far - NEAR) * 0.09, STROLL, RUN));
        heldUp = far > FOLLOWS && position().distanceToSqr(before) < 1.0E-3 ? heldUp + 1 : Math.max(0, heldUp - 1);
    }

    /** After the ball, and back with it: it is never lost, whatever lies between. Who touches it before it is in its mouth has it. */
    private void play(ServerPlayer friend, ItemEntity thrown, double far) {
        flag(SITS, false);
        boolean has = thrown.getVehicle() == this;
        if (thrown.isRemoved() || !friend.isAlive() || isShy() || !has && (thrown.isPassenger() || distanceToSqr(thrown) > FETCHES * FETCHES)) {
            if (thrown.isRemoved() && carries && far < FOLLOWS) {
                Pets.played(friend, this);
            }
            if (has) {
                letGo(thrown);
            }
            playsNoMore();
        } else if (!has) {
            // Not out of the air before its friend's nose.
            boolean near = thrown.tickCount >= FLIES && new Vec3(thrown.getX() - getX(), 0.0, thrown.getZ() - getZ()).lengthSqr() < TAKES * TAKES && Math.abs(thrown.getY() - getY()) < 1.5;
            if (near || ++fetching > FETCH_TICKS) {
                fetching = 0;
                carries = take(thrown);
                sound(kind().happy(), 0.5F, kind().pitch());
            } else {
                go(thrown.position(), RUN);
            }
        } else if (far <= GIVES) {
            letGo(thrown);
            playsNoMore();
            if (friend.getMainHandItem().isEmpty()) {
                // Back into the hand, for the next throw.
                friend.take(thrown, 1);
                friend.setItemInHand(InteractionHand.MAIN_HAND, thrown.getItem().copy());
                thrown.discard();
            } else {
                thrown.playerTouch(friend);
            }
            Pets.played(friend, this);
        } else if (far > LOST || ++fetching > FETCH_TICKS) {
            catchUp(friend);
        } else {
            go(friend.position(), RUN);
        }
    }

    private void playsNoMore() {
        ball = null;
        carries = false;
        wake();
    }

    /** What it carries it has before it, in its mouth. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, 0.05, 0.5).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Is beside its friend at once, as soon as there is a floor for it there. */
    private void catchUp(ServerPlayer friend) {
        Vec3 spot = tickCount % 10 == 0 ? spotBeside(friend, kind()) : null;
        if (spot == null) {
            go(null, 0.0);
            return;
        }
        heldUp = 0;
        goal = null;
        setDeltaMovement(Vec3.ZERO);
        teleportTo(spot.x, spot.y, spot.z);
        puff();
    }

    /** Goes to some place about here now and then, and rests between. */
    private void stroll(Vec3 about, double within) {
        if (goal != null && --restless > 0 && goal.subtract(position()).horizontalDistance() > 0.4) {
            go(goal, STROLL);
            return;
        }
        goal = null;
        go(null, 0.0);
        resting++;
        if (isWild() ? resting > 60 && random.nextInt(60) == 0 : resting > 40 && resting < SITS_AFTER && random.nextInt(50) == 0) {
            goal = about.add((random.nextDouble() * 2.0 - 1.0) * within, 0.0, (random.nextDouble() * 2.0 - 1.0) * within);
            restless = 60;
            int rested = resting;
            wake();
            // It is tired all the same: a friend that stands still has it sit down in the end.
            resting = rested;
        } else if (resting == SITS_AFTER) {
            flag(SITS, true);
        } else if (resting > SLEEPS_AFTER && !wants()) {
            flag(SLEEPS, true);
        }
    }

    /** One tick's way to this place, or to a halt: on its feet, in hops or through the air, up steps and over what it bumps into. */
    private void go(@Nullable Vec3 place, double speed) {
        Vec3 motion = getDeltaMovement(), to = place == null ? Vec3.ZERO : place.subtract(position());
        double flat = to.horizontalDistance(), pace = Math.min(speed, flat);
        Vec3 way = flat < 1.0E-3 ? Vec3.ZERO : new Vec3(to.x / flat * pace, 0.0, to.z / flat * pace);
        boolean wet = isInWater() || isInLava();
        double rise;
        if (kind().gait() == Gait.FLOAT || kind().gait() == Gait.FLY && place != null) {
            double ground = place == null ? floorUnder() : Math.max(place.y, floorUnder());
            rise = Mth.lerp(0.2, motion.y, Mth.clamp((ground + HOVER - getY()) * 0.15, -0.25, 0.25)) + (horizontalCollision ? 0.08 : 0.0);
            motion = new Vec3(Mth.lerp(0.2, motion.x, way.x), rise, Mth.lerp(0.2, motion.z, way.z));
        } else {
            boolean hops = kind().gait() == Gait.HOP && place != null;
            double grip = onGround() ? hops ? 0.0 : 0.5 : 0.15;
            rise = wet ? Math.min(motion.y + 0.06, 0.15) : motion.y - (kind().gait() == Gait.FLY ? GRAVITY * 0.3 : GRAVITY);
            if (onGround() && place != null && (horizontalCollision || hops)) {
                rise = horizontalCollision ? LEAP : HOP;
                grip = 1.0;
            }
            motion = new Vec3(Mth.lerp(grip, motion.x, way.x * (hops ? 1.5 : 1.0)), rise * 0.98, Mth.lerp(grip, motion.z, way.z * (hops ? 1.5 : 1.0)));
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        resetFallDistance();
        if (place != null && flat > 0.3) {
            faceTo(place, 25.0F);
        }
    }

    /** The top of the floor under it, three blocks down at most. */
    private double floorUnder() {
        for (int down = 0; down <= 3; down++) {
            BlockPos below = BlockPos.containing(getX(), getY() - down - 0.01, getZ());
            if (!level().getBlockState(below).getCollisionShape(level(), below).isEmpty() || !level().getFluidState(below).isEmpty()) {
                return below.getY() + 1.0;
            }
        }
        return getY() - 3.0;
    }

    private void faceTo(Vec3 place, float most) {
        Vec3 to = place.subtract(position());
        if (to.horizontalDistanceSqr() > 1.0E-3) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, most));
        }
    }

    /** A client takes it smoothly to where the server last had it, and has it look at whoever is near. */
    private void clientTick() {
        double x = getX(), z = getZ();
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpTo.x, lerpTo.y, lerpTo.z, lerpYRot, 0.0);
            lerpSteps--;
        }
        walk.update(Math.min((float) Math.hypot(getX() - x, getZ() - z) * 6.0F, 1.0F), 0.4F);
        trick = Math.max(0, trick - 1);
        sittingO = sitting;
        sitting = Mth.approach(sitting, isSitting() || isAsleep() ? 1.0F : 0.0F, 0.15F);
        headYawO = headYaw;
        headPitchO = headPitch;
        Player near = isAsleep() ? null : level().getNearestPlayer(this, 8.0);
        float yaw = 0.0F, pitch = 0.0F;
        if (near != null) {
            Vec3 to = near.getEyePosition().subtract(getX(), getY() + 0.5, getZ());
            yaw = Mth.clamp(Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F - getYRot()), -60.0F, 60.0F);
            pitch = Mth.clamp((float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG), -45.0F, 30.0F);
        }
        headYaw = Mth.lerp(0.2F, headYaw, yaw);
        headPitch = Mth.lerp(0.2F, headPitch, pitch);
    }

    /** One that is in no world, for a page to show; only a client's. */
    public static SpiritPet picture(Level level, PetKind kind, int ribbon) {
        SpiritPet pet = new SpiritPet(ModEntities.SPIRIT_PET.get(), level);
        pet.entityData.set(DATA_KIND, kind.ordinal());
        pet.entityData.set(DATA_RIBBON, ribbon);
        return pet;
    }

    /** A picture's tick: it breathes, blinks and does its trick. */
    public void tickPicture() {
        tickCount++;
        trick = Math.max(0, trick - 1);
    }

    /** Turns a picture this way, and its head so from there. */
    public void lookAs(float yaw, float headTurn, float headTilt) {
        setYRot(yaw);
        yRotO = yaw;
        headYaw = headYawO = headTurn;
        headPitch = headPitchO = headTilt;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYRot = yRot;
        // A long way is a leap to its friend's side: it is not seen flying there.
        lerpSteps = lerpTo.distanceToSqr(position()) > 64.0 ? 1 : steps;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpTo.x : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpTo.y : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpTo.z : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? lerpYRot : getYRot();
    }

    // ---- Nothing touches it but a hand ----

    /** Only a client's crosshair looks for it, and only {@link #mayBeTouched}; no shot and no art of the server's does. */
    @Override
    public boolean isPickable() {
        return level().isClientSide;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    /** No steps, sounds or vibrations as it moves, which the unaware would hear or feel. */
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void doWaterSplashEffect() {
    }

    @Override
    public boolean dampensVibrations() {
        return true;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    /** Its friend goes through, and it is beside that one there. */
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    /** Never saved (see the type's noSave); only what {@code /summon} says of it is read. */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        PetKind kind = PetKind.named(tag.getString(KIND));
        if (kind != null) {
            entityData.set(DATA_KIND, kind.ordinal());
        }
        flag(WANTS, isWild());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString(KIND, kind().getSerializedName());
    }
}
