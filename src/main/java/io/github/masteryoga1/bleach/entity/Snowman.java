package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A big ball of snow, and what becomes of some of them. Whoever walks against one rolls it along, and on snow it grows; rolled against
 * another it hops on top, and with two or three it is a snowman, which stays where it is and can be dressed: a carrot, coal, sticks, a
 * carpet, something for its head and a thing to hold. Nobody loses what it wears: when it melts, or those who made it knock it over,
 * each gets back what was theirs ({@link SnowMark#owe}).
 */
public final class Snowman extends Entity {
    /** How big across a ball is as it is packed, and at most; and how small one is when it is gone. */
    public static final float FIRST = 0.5F, MOST = 1.25F, LEAST = 0.3F;
    /** Of how many balls one is made at most, and how much smaller each is than the one below. */
    public static final int BALLS = 3;
    private static final float SMALLER = 0.8F;
    /** How much one sits in the one below, as a share of the lower one. */
    private static final float SINKS = 0.1F;
    /** How much it grows for each block it is rolled over snow. */
    private static final float GROWS = 0.045F;
    /** There are no more than so many within so many blocks. */
    public static final int CROWD = 30;
    private static final double CROWDED = 48.0;
    /** How often it looks whether it is cold enough, in ticks, and what share of itself it has lost by the next time if not, and if it is in water. */
    private static final int LOOK_TICKS = 20;
    private static final float MELTS = 0.06F, WET = 0.3F;
    /** How many blows of those who made it knock it over, and in what time, in ticks. */
    private static final int BLOWS = 3, BLOWS_TICKS = 40;
    /** How long after the last push a ball is still on its way, in ticks. */
    private static final int ROLLS = 12;
    /** For how long after a word of whoever pushes it only that counts, in ticks; how far from its hands it still is in them, how far it may go at once, and how far from that one, in blocks. */
    private static final int LED_TICKS = 10;
    private static final double HOLDS = 0.12, LEAP = 1.5, ARMS = 4.0;
    /** How far a client lets it be from where the server has it. */
    private static final double ASTRAY = 2.5;

    /** What coal and sticks have made of it, in the order they do so. */
    public static final int NOSE = 1, EYES = 2, MOUTH = 4, BUTTONS = 8, RIGHT = 16, LEFT = 32;

    private static final EntityDataAccessor<Vector3f> SIZES = SynchedEntityData.defineId(Snowman.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Byte> PARTS = SynchedEntityData.defineId(Snowman.class, EntityDataSerializers.BYTE), SCARF = SynchedEntityData.defineId(Snowman.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<ItemStack> HAT = SynchedEntityData.defineId(Snowman.class, EntityDataSerializers.ITEM_STACK), HELD = SynchedEntityData.defineId(Snowman.class, EntityDataSerializers.ITEM_STACK);

    /** One thing it wears, and whose that is, or nobody's, if it cost nobody anything. */
    private record Gift(Optional<UUID> giver, ItemStack stack) {
    }

    private final List<Gift> gifts = new ArrayList<>();
    private final Set<UUID> makers = new HashSet<>();
    private int blows;
    private long struck;
    /** Who pushes it, where that one's client last saw it, and when that was told. */
    @Nullable
    private UUID leader;
    @Nullable
    private Vec3 led;
    private int ledAt = -LED_TICKS;
    /** For how long it still counts as pushed. On both sides. */
    private int pushed;

    // What only a client has: where the server says it is, how it has turned as it rolled, where its head looks, and how long ago a ball hopped up.
    private double toX, toY, toZ;
    private int toSteps;
    private final Quaternionf rolled = new Quaternionf(), rolledBefore = new Quaternionf();
    private float head, headBefore;
    private int hopped = 100, before;

    public Snowman(EntityType<? extends Snowman> type, Level level) {
        super(type, level);
    }

    // ---- How it comes about ----

    /** Packs a ball out of the snow at this place, for this player, or says why not. Public for tests. */
    @Nullable
    public static Component pack(ServerPlayer maker, Vec3 at) {
        ServerLevel level = maker.serverLevel();
        if (level.getEntitiesOfClass(Snowman.class, AABB.ofSize(at, CROWDED * 2.0, CROWDED, CROWDED * 2.0)).size() >= CROWD) {
            return Component.translatable("message.bleach.snowman.crowd");
        }
        Snowman ball = new Snowman(ModEntities.SNOWMAN.get(), level);
        ball.entityData.set(SIZES, new Vector3f(FIRST, 0.0F, 0.0F));
        // A little before the feet, so that the next step rolls it.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, maker.getYRot()), foot = new Vec3(maker.getX(), at.y, maker.getZ()).add(ahead.scale(0.85));
        for (Vec3 there : new Vec3[] {at, foot}) {
            if (level.noCollision(ball, ball.getDimensions(Pose.STANDING).makeBoundingBox(there).deflate(0.02).move(0.0, 0.05, 0.0))) {
                ball.moveTo(there.x, there.y + 0.02, there.z, maker.getYRot() + 180.0F, 0.0F);
                ball.makers.add(maker.getUUID());
                level.addFreshEntity(ball);
                ball.playSound(ModSounds.SNOW_SPLAT.get(), 1.0F, 0.7F);
                return null;
            }
        }
        return Component.translatable("message.bleach.snowman.no_room");
    }

    /** Takes another ball up: the biggest is the lowest, and each fits on the one below. Public for tests. */
    public void take(Snowman other) {
        List<Float> sizes = new ArrayList<>(sizes());
        sizes.addAll(other.sizes());
        sizes.sort(Comparator.reverseOrder());
        for (int ball = 1; ball < sizes.size(); ball++) {
            sizes.set(ball, Math.max(LEAST + 0.05F, Math.min(sizes.get(ball), sizes.get(ball - 1) * SMALLER)));
        }
        if (isBall() || !Collections.disjoint(makers, other.makers)) {
            // Who puts a head on somebody else's snowman has not made it, and can't knock it over.
            makers.addAll(other.makers);
        }
        setSizes(sizes);
        setDeltaMovement(Vec3.ZERO);
        other.discard();
        playSound(ModSounds.SNOW_SPLAT.get(), 1.2F, 0.8F);
        SnowPlay.puff((ServerLevel) level(), position().add(0.0, getBbHeight() - sizes.getLast(), 0.0), 16);
    }

    /** How big across each of its balls is, the lowest first. */
    public List<Float> sizes() {
        Vector3f sizes = entityData.get(SIZES);
        return sizes.z > 0.0F ? List.of(sizes.x, sizes.y, sizes.z) : sizes.y > 0.0F ? List.of(sizes.x, sizes.y) : List.of(sizes.x);
    }

    private void setSizes(List<Float> sizes) {
        entityData.set(SIZES, new Vector3f(sizes.get(0), sizes.size() > 1 ? sizes.get(1) : 0.0F, sizes.size() > 2 ? sizes.get(2) : 0.0F));
    }

    public boolean isBall() {
        return entityData.get(SIZES).y <= 0.0F;
    }

    /** How high the middle of each of its balls is, the lowest first. */
    public static float[] middles(List<Float> sizes) {
        float[] middles = new float[sizes.size()];
        float top = 0.0F;
        for (int ball = 0; ball < middles.length; ball++) {
            float size = sizes.get(ball);
            middles[ball] = top + size / 2.0F;
            top += size * (1.0F - SINKS);
        }
        return middles;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        List<Float> sizes = sizes();
        return EntityDimensions.scalable(sizes.getFirst() * 0.92F, middles(sizes)[sizes.size() - 1] + sizes.getLast() / 2.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZES, new Vector3f(FIRST, 0.0F, 0.0F));
        builder.define(PARTS, (byte) 0);
        builder.define(SCARF, (byte) -1);
        builder.define(HAT, ItemStack.EMPTY);
        builder.define(HELD, ItemStack.EMPTY);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (SIZES.equals(key)) {
            refreshDimensions();
            int balls = sizes().size();
            if (balls > before && tickCount > 5) {
                hopped = 0;
            }
            before = balls;
        }
    }

    // ---- Its course ----

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel here) {
            if (isBall()) {
                roll(here);
            } else {
                setDeltaMovement(0.0, getDeltaMovement().y - 0.06, 0.0);
                move(MoverType.SELF, getDeltaMovement());
            }
            if (isAlive() && tickCount % LOOK_TICKS == 0) {
                if (isInWater()) {
                    melt(here, WET);
                } else if (!isCold()) {
                    melt(here, MELTS);
                }
            }
            return;
        }
        Vec3 before = position();
        rolledBefore.set(rolled);
        headBefore = head;
        hopped++;
        boolean mine = isBall() && push(true);
        if (mine) {
            // Whoever pushes it sees it go at once, and says where it went; only if that is far from where the server has it, it is drawn back.
            move(MoverType.SELF, getDeltaMovement());
            if (position().subtract(before).horizontalDistanceSqr() > 1.0E-6) {
                BleachNetwork.sendRoll(getId(), getX(), getZ());
            }
            if (toSteps > 0 && distanceToSqr(toX, toY, toZ) > ASTRAY * ASTRAY) {
                setPos(position().lerp(new Vec3(toX, toY, toZ), 0.25));
            }
        } else {
            setDeltaMovement(Vec3.ZERO);
            if (toSteps > 0) {
                setPos(position().lerp(new Vec3(toX, toY, toZ), 1.0 / toSteps));
                toSteps--;
            }
        }
        Vec3 way = position().subtract(before);
        double far = way.horizontalDistance();
        if (isBall() && far > 1.0E-4) {
            rolled.premul(new Quaternionf().rotationAxis((float) (far * 2.0 / sizes().getFirst()), (float) (way.z / far), 0.0F, (float) (-way.x / far)));
            if (random.nextFloat() < far * 2.0) {
                level().addParticle(ParticleTypes.ITEM_SNOWBALL, getRandomX(0.5), getY() + 0.1, getRandomZ(0.5), 0.0, 0.05, 0.0);
            }
        }
        look();
    }

    /** One that has eyes looks after whoever is near. */
    private void look() {
        Player near = has(EYES) && !isBall() ? level().getNearestPlayer(getX(), getY(), getZ(), 9.0, false) : null;
        float to = near == null ? 0.0F : Mth.clamp(Mth.wrapDegrees((float) (Mth.atan2(near.getZ() - getZ(), near.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F - getYRot()), -75.0F, 75.0F);
        head += (to - head) * 0.12F;
    }

    /**
     * This player has rolled it to here, its client says. So it goes as whoever pushes it sees it go, however late the word of its steps
     * comes; walls are in its way here as well.
     */
    public void rolledBy(ServerPlayer player, double x, double z) {
        if (isBall() && isAlive() && Double.isFinite(x) && Double.isFinite(z) && !player.isSpectator() && player.isAlive() && player.distanceToSqr(this) < ARMS * ARMS && player.distanceToSqr(x, player.getY(), z) < ARMS * ARMS) {
            leader = player.getUUID();
            led = new Vec3(x, 0.0, z);
            ledAt = tickCount;
            pushed = ROLLS;
            makers.add(leader);
            setYRot(player.getYRot() + 180.0F);
        }
    }

    /** Rolls along, grows on snow, and hops on another that is in its way. */
    private void roll(ServerLevel here) {
        push(false);
        if (led != null) {
            Vec3 way = new Vec3(led.x - getX(), 0.0, led.z - getZ());
            way = way.lengthSqr() > LEAP * LEAP ? way.normalize().scale(LEAP) : way;
            setDeltaMovement(way.x, getDeltaMovement().y, way.z);
        }
        Vec3 before = position();
        move(MoverType.SELF, getDeltaMovement());
        if (led != null) {
            led = null;
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        }
        double far = position().subtract(before).horizontalDistance();
        float size = sizes().getFirst();
        if (far > 0.01 && size < MOST && SnowPlay.isSnowy(here, getOnPos())) {
            setSizes(List.of(Math.min(MOST, size + (float) far * GROWS)));
        }
        if (pushed > 0) {
            for (Snowman other : here.getEntitiesOfClass(Snowman.class, getBoundingBox().inflate(0.08, 0.0, 0.08), other -> other != this && other.isAlive() && other.sizes().size() < BALLS)) {
                other.setYRot(getYRot());
                other.take(this);
                return;
            }
        }
    }

    /** Goes the way it is pushed by those who walk against it; whether the player of this client is one of them, if so asked. */
    private boolean push(boolean own) {
        double reach = sizes().getFirst() * 0.47;
        Vec3 by = Vec3.ZERO;
        boolean mine = false;
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.35, 0.0, 0.35), player -> !player.isSpectator() && !player.isPassenger() && player.isAlive())) {
            if (own ? !player.isLocalPlayer() : player.getUUID().equals(leader) && tickCount - ledAt < LED_TICKS) {
                continue;
            }
            Vec3 apart = new Vec3(getX() - player.getX(), 0.0, getZ() - player.getZ());
            Vec3 push = pushed(player, apart, reach + player.getBbWidth() / 2.0);
            if (push != null) {
                by = by.add(push.length() > 0.6 ? push.normalize().scale(0.6) : push);
                pushed = ROLLS;
                mine = true;
                if (!own) {
                    makers.add(player.getUUID());
                    // It looks back at who rolls it.
                    setYRot(player.getYRot() + 180.0F);
                }
            }
        }
        pushed--;
        Vec3 now = getDeltaMovement();
        setDeltaMovement(mine ? by.x : now.x * 0.6, now.y - 0.06, mine ? by.z : now.z * 0.6);
        return own && (mine || pushed > 0);
    }

    /**
     * How far this player pushes it in a tick, or null if it does not touch it. Who walks towards it has it before itself from then on,
     * as with two hands on it, so that it does not slip away to a side; from who stands or walks away from it, it only makes room.
     *
     * @param apart from the player to it
     * @param wide  how far apart they are when they only just touch
     */
    @Nullable
    private static Vec3 pushed(Player player, Vec3 apart, double wide) {
        double far = apart.horizontalDistance();
        Vec3 walks = (player instanceof ServerPlayer one ? one.getKnownMovement() : player.position().subtract(player.xo, player.yo, player.zo)).multiply(1.0, 0.0, 1.0);
        boolean stands = walks.lengthSqr() < 1.0E-4;
        Vec3 ahead = stands ? Vec3.directionFromRotation(0.0F, player.getYRot()) : walks.normalize();
        double before = apart.dot(ahead);
        if (!stands && far < wide + HOLDS && before > far * 0.35) {
            Vec3 aside = apart.subtract(ahead.scale(before));
            return ahead.scale(Math.max(0.0, wide - before)).subtract(aside.scale(0.3));
        }
        return far >= wide ? null : (far < 0.01 ? ahead : apart.normalize()).scale(wide - far);
    }

    /** Whether snow does not melt here: in the town while it snows there, in a cold land, and wherever snow lies. */
    private boolean isCold() {
        SnowGround.Fall fall = SnowGround.in(level());
        BlockPos at = blockPosition();
        boolean town = fall != null && fall.out(at.getX(), at.getZ()) <= SnowCourse.REACH;
        return town && fall.age(level()) < SnowCourse.FALLS + SnowCourse.MELTS / 2 || level().getBiome(at).value().coldEnoughToSnow(at) || !town && SnowPlay.isSnowy(level(), getOnPos());
    }

    private void melt(ServerLevel here, float share) {
        List<Float> sizes = sizes().stream().map(size -> size * (1.0F - share)).toList();
        here.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + getBbHeight() * 0.6, getZ(), 4, getBbWidth() * 0.3, getBbHeight() * 0.25, getBbWidth() * 0.3, 0.0);
        if (sizes.getFirst() < LEAST + 0.1F) {
            discard();
        } else {
            setSizes(sizes);
        }
    }

    // ---- What it wears ----

    public boolean has(int part) {
        return (entityData.get(PARTS) & part) != 0;
    }

    /** The colour of its scarf, or null. */
    @Nullable
    public DyeColor scarf() {
        return entityData.get(SCARF) < 0 ? null : DyeColor.byId(entityData.get(SCARF));
    }

    public ItemStack hat() {
        return entityData.get(HAT);
    }

    public ItemStack held() {
        return entityData.get(HELD);
    }

    /** Whether it is a whole one: a face, two arms, and something to wear. */
    public boolean isWhole() {
        return !isBall() && has(NOSE) && has(EYES) && has(RIGHT) && has(LEFT) && (scarf() != null || !hat().isEmpty());
    }

    /** Which slot of a body this goes on, if it is something for a head. */
    private static boolean isHat(ItemStack stack) {
        Equipable equipable = Equipable.get(stack);
        return equipable != null && equipable.getEquipmentSlot() == EquipmentSlot.HEAD || stack.getEquipmentSlot() == EquipmentSlot.HEAD || stack.is(Items.BUCKET) || stack.is(Items.CARVED_PUMPKIN);
    }

    /** Puts this on it, if there is a place for it, and says whether there was. It changes nothing of the stack. */
    private boolean wear(ItemStack stack) {
        if (stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT)) {
            return add(NOSE);
        }
        if (stack.is(ItemTags.COALS)) {
            return add(EYES) || add(MOUTH) || add(BUTTONS);
        }
        if (stack.is(Items.STICK)) {
            return add(RIGHT) || add(LEFT);
        }
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof WoolCarpetBlock carpet) {
            if (scarf() != null) {
                return false;
            }
            entityData.set(SCARF, (byte) carpet.getColor().getId());
            return true;
        }
        if (isHat(stack)) {
            return put(HAT, stack);
        }
        return has(RIGHT) && (stack.is(ItemTags.SHOVELS) || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN)) && put(HELD, stack);
    }

    private boolean add(int part) {
        if (has(part)) {
            return false;
        }
        entityData.set(PARTS, (byte) (entityData.get(PARTS) | part));
        return true;
    }

    private boolean put(EntityDataAccessor<ItemStack> where, ItemStack stack) {
        if (!entityData.get(where).isEmpty()) {
            return false;
        }
        entityData.set(where, stack.copyWithCount(1));
        return true;
    }

    /** Puts on it, one after the other, all it has been given. */
    private void dressAnew() {
        entityData.set(PARTS, (byte) 0);
        entityData.set(SCARF, (byte) -1);
        entityData.set(HAT, ItemStack.EMPTY);
        entityData.set(HELD, ItemStack.EMPTY);
        gifts.forEach(gift -> wear(gift.stack()));
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !isAlive()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor) {
            touch(visitor);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A hand is laid on it: what is in the hand goes on it, or a hand that is bare and crouches takes its own things back. Public for tests. */
    public void touch(ServerPlayer visitor) {
        ItemStack held = visitor.getMainHandItem();
        if (isBall()) {
            tell(visitor, Component.translatable("message.bleach.snowman.ball"));
            return;
        }
        if (held.isEmpty() && visitor.isSecondaryUseActive()) {
            undress(visitor);
            return;
        }
        boolean whole = isWhole();
        if (!held.isEmpty() && wear(held)) {
            gifts.add(new Gift(visitor.hasInfiniteMaterials() ? Optional.empty() : Optional.of(visitor.getUUID()), held.copyWithCount(1)));
            held.consume(1, visitor);
            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.2F);
            SnowPlay.puff(visitor.serverLevel(), position().add(0.0, getBbHeight() * 0.7, 0.0), 6);
            if (isWhole() && !whole) {
                playSound(SoundEvents.PLAYER_LEVELUP, 0.6F, 1.5F);
                visitor.serverLevel().sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                tell(visitor, Component.translatable("message.bleach.snowman.whole"));
                for (ServerPlayer near : visitor.serverLevel().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16.0))) {
                    if (near == visitor || makers.contains(near.getUUID())) {
                        Milestones.grant(near, Milestones.SNOWMAN);
                    }
                }
                return;
            }
        }
        tell(visitor, wishes());
    }

    /** What it still has no more than a place for, in words. */
    private Component wishes() {
        List<String> wants = new ArrayList<>();
        if (!has(NOSE)) {
            wants.add("nose");
        }
        if (!has(EYES)) {
            wants.add("eyes");
        } else if (!has(MOUTH) || !has(BUTTONS)) {
            wants.add(has(MOUTH) ? "buttons" : "mouth");
        }
        if (!has(RIGHT) || !has(LEFT)) {
            wants.add("arm");
        }
        if (scarf() == null) {
            wants.add("scarf");
        }
        if (hat().isEmpty()) {
            wants.add("hat");
        }
        if (wants.isEmpty()) {
            return Component.translatable("message.bleach.snowman.hello");
        }
        MutableComponent all = Component.empty();
        for (String want : wants) {
            all.append(all.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("message.bleach.snowman.want." + want));
        }
        return Component.translatable("message.bleach.snowman.wants", all);
    }

    private static void tell(ServerPlayer visitor, Component line) {
        visitor.displayClientMessage(line.copy().withStyle(ChatFormatting.AQUA), true);
    }

    /** Gives a visitor the last of its own things back. */
    private void undress(ServerPlayer visitor) {
        for (int last = gifts.size() - 1; last >= 0; last--) {
            Gift gift = gifts.get(last);
            if (gift.giver().map(visitor.getUUID()::equals).orElse(visitor.hasInfiniteMaterials())) {
                gifts.remove(last);
                dressAnew();
                if (gift.giver().isPresent()) {
                    visitor.getInventory().placeItemBackInInventory(gift.stack());
                }
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 0.9F);
                return;
            }
        }
        tell(visitor, Component.translatable("message.bleach.snowman.not_yours"));
    }

    /** All it wears goes back to whoever gave it, wherever that one is. */
    private void giveBack() {
        if (level() instanceof ServerLevel here) {
            SnowMark mark = SnowMark.get(here.getServer().overworld());
            gifts.forEach(gift -> gift.giver().ifPresent(giver -> mark.owe(giver, gift.stack())));
        }
        gifts.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy()) {
            giveBack();
        }
        super.remove(reason);
    }

    // ---- Its body ----

    /** Only those who made it can knock it over, and a ball falls apart at once. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel here) || isRemoved()) {
            return false;
        }
        SnowPlay.puff(here, position().add(0.0, getBbHeight() * 0.6, 0.0), 10);
        playSound(ModSounds.SNOW_SPLAT.get(), 0.9F, 0.9F);
        if (source.getDirectEntity() instanceof ServerPlayer player) {
            if (!makers.contains(player.getUUID()) && !player.hasInfiniteMaterials()) {
                tell(player, Component.translatable("message.bleach.snowman.not_made"));
                return false;
            }
            long now = here.getGameTime();
            blows = now - struck < BLOWS_TICKS ? blows + 1 : 1;
            struck = now;
            if (isBall() || blows >= BLOWS) {
                SnowPlay.puff(here, position().add(0.0, getBbHeight() * 0.5, 0.0), 40);
                playSound(SoundEvents.SNOW_BREAK, 1.2F, 0.7F);
                discard();
            } else {
                tell(player, Component.translatable("message.bleach.snowman.wobbles"));
            }
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isBall() && isAlive();
    }

    /** It stays in its world. */
    @Override
    public boolean canUsePortal(boolean passengers) {
        return false;
    }

    /** Its arms reach farther than its body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.7);
    }

    @Override
    public float maxUpStep() {
        return isBall() ? 1.0F : 0.0F;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Items.SNOWBALL);
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        toX = x;
        toY = y;
        toZ = z;
        toSteps = 3;
        setRot(yRot, xRot);
    }

    @Override
    public double lerpTargetX() {
        return toSteps > 0 ? toX : getX();
    }

    @Override
    public double lerpTargetY() {
        return toSteps > 0 ? toY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return toSteps > 0 ? toZ : getZ();
    }

    /** How it has turned as it rolled. Client side. */
    public Quaternionf rolled(float partialTick) {
        return rolledBefore.slerp(rolled, partialTick, new Quaternionf());
    }

    /** How far its head is turned from where its body looks, in degrees. Client side. */
    public float head(float partialTick) {
        return Mth.lerp(partialTick, headBefore, head);
    }

    /** How high the topmost ball still is over its place as it hops up, as a share of its size. Client side. */
    public float hop(float partialTick) {
        float done = Mth.clamp((hopped + partialTick) / 9.0F, 0.0F, 1.0F);
        return done >= 1.0F ? 0.0F : Mth.sin(done * Mth.PI) * 0.7F;
    }

    // ---- What is saved ----

    private static final String SIZES_TAG = "sizes", GIFTS_TAG = "gifts", GIVER_TAG = "giver", STACK_TAG = "stack", MAKERS_TAG = "makers";

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        ListTag sizes = tag.getList(SIZES_TAG, Tag.TAG_FLOAT);
        List<Float> read = new ArrayList<>();
        for (int ball = 0; ball < Math.min(sizes.size(), BALLS); ball++) {
            read.add(Mth.clamp(sizes.getFloat(ball), LEAST, MOST));
        }
        setSizes(read.isEmpty() ? List.of(FIRST) : read);
        gifts.clear();
        for (Tag each : tag.getList(GIFTS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag gift = (CompoundTag) each;
            ItemStack stack = ItemStack.parseOptional(registryAccess(), gift.getCompound(STACK_TAG));
            if (!stack.isEmpty()) {
                gifts.add(new Gift(gift.hasUUID(GIVER_TAG) ? Optional.of(gift.getUUID(GIVER_TAG)) : Optional.empty(), stack));
            }
        }
        makers.clear();
        UUIDUtil.CODEC_SET.parse(NbtOps.INSTANCE, tag.getList(MAKERS_TAG, Tag.TAG_INT_ARRAY)).ifSuccess(makers::addAll);
        dressAnew();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag sizes = new ListTag();
        sizes().forEach(size -> sizes.add(net.minecraft.nbt.FloatTag.valueOf(size)));
        tag.put(SIZES_TAG, sizes);
        ListTag all = new ListTag();
        for (Gift gift : gifts) {
            CompoundTag one = new CompoundTag();
            gift.giver().ifPresent(giver -> one.putUUID(GIVER_TAG, giver));
            one.put(STACK_TAG, gift.stack().save(registryAccess()));
            all.add(one);
        }
        tag.put(GIFTS_TAG, all);
        UUIDUtil.CODEC_SET.encodeStart(NbtOps.INSTANCE, makers).ifSuccess(made -> tag.put(MAKERS_TAG, made));
    }
}
