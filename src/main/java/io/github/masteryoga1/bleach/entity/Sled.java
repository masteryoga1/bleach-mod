package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.mixin.LivingEntityAccessor;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.snow.SnowSlope;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A sled for two. Whoever sits in front pushes it off with its feet and steers, and from there on it goes by itself: downhill it gets
 * faster, over snow it glides far, and on anything else it is soon still. On the town's hill ({@link SnowHill}) each ride from the top
 * through the finish is timed, and with a jump key one is back on top. One that was lent there is gone when nobody wants it any more.
 */
public final class Sled extends VehicleEntity {
    private static final EntityDataAccessor<Byte> PAINT = SynchedEntityData.defineId(Sled.class, EntityDataSerializers.BYTE);
    /** What is left of its speed after a tick, over snow, through water, through the air and over anything else. */
    private static final double GLIDES = 0.991, SWIMS = 0.9, FLIES = 0.996, DRAGS = 0.84;
    /** How fast feet push it, in blocks a tick, over snow and elsewhere, by how much more each tick; and the fastest it ever goes. */
    private static final double PUSHED = 0.2, PUSHED_DRY = 0.09, PUSH = 0.022, FASTEST = 1.3;
    /** How much a slope draws it, and how much of the height it comes down by steps becomes speed. */
    private static final double DRAWN = 0.08, STEPS = 0.04, FALLS = 0.05;
    /** How much of a slide to the side its runners let pass in a tick. */
    private static final double SIDEWAYS = 0.72;
    /** How far it turns in a tick, in degrees. */
    private static final float TURN = 4.2F;
    /** The highest wall it gets over. */
    private static final double WALL = 1.0;
    private static final int SEATS = 2;
    /** No way it goes by itself in a tick is so far. */
    private static final double FAR = 8.0;
    /** How long a lent one waits for somebody, in ticks, and how long one may ride again from the top once it is through the finish. */
    private static final int WAITS = 240, AGAIN = 1200;
    /** When its rider is told how it is steered, in ticks from sitting down: by then the game's own words are gone. */
    private static final int TELLS = 50;
    /** How long a ride counts, in ticks, and what each pair of flags that was missed costs. */
    private static final int LONGEST = 1200;
    public static final int MISSED = 40;

    /** Whether the town's hill lent it, and where it stood then. No chunk saves such a one. */
    private boolean lent;
    private Vec3 stood = Vec3.ZERO;
    private int alone;
    /** The ride it is on: when it began, which flags it went through, and how long one may still ride again. */
    private int began = -1, flags, again;
    /** Who sat on it as that began: nobody gets on halfway and has a time. */
    private final Set<UUID> starters = new HashSet<>();
    /** How long somebody has steered it. */
    private int steered;
    private Vec3 was = Vec3.ZERO;

    /** Where it last had ground under it, and whether that is its hill. On the side that moves it. */
    private double ground = Double.NaN;
    private boolean onHill;
    private float turned;

    private double toX, toY, toZ;
    private float toYaw, toPitch;
    private int toSteps;

    public Sled(EntityType<? extends Sled> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    /** One of somebody's own. */
    public static Sled of(Level level, Vec3 at, float yaw, DyeColor paint) {
        Sled sled = new Sled(ModEntities.SLED.get(), level);
        sled.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        sled.paint(paint);
        return sled;
    }

    /** One the hill lends, which looks down it. */
    public static Sled lent(ServerLevel level, Vec3 at) {
        List<DyeColor> paints = List.of(DyeColor.RED, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.ORANGE);
        Sled sled = of(level, at, 180.0F, paints.get(level.random.nextInt(paints.size())));
        sled.lent = true;
        sled.stood = at;
        return sled;
    }

    public boolean isLent() {
        return lent;
    }

    public DyeColor paint() {
        return DyeColor.byId(entityData.get(PAINT));
    }

    public void paint(DyeColor paint) {
        entityData.set(PAINT, (byte) paint.getId());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PAINT, (byte) DyeColor.RED.getId());
    }

    // ---- Its course ----

    @Override
    public void tick() {
        if (getHurtTime() > 0) {
            setHurtTime(getHurtTime() - 1);
        }
        if (getDamage() > 0.0F) {
            setDamage(getDamage() - 1.0F);
        }
        super.tick();
        if (tickCount <= 1 || position().distanceToSqr(was) > FAR * FAR) {
            // Set down elsewhere, it stands still.
            setDeltaMovement(Vec3.ZERO);
            ground = Double.NaN;
            was = position();
        }
        if (isControlledByLocalInstance()) {
            toSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            slide();
        } else {
            float before = getYRot();
            setDeltaMovement(Vec3.ZERO);
            if (toSteps > 0) {
                lerpPositionAndRotationStep(toSteps--, toX, toY, toZ, toYaw, toPitch);
            }
            turned = level().isClientSide ? Mth.wrapDegrees(getYRot() - before) : 0.0F;
        }
        if (level() instanceof ServerLevel here) {
            ride(here);
        } else {
            spray();
        }
        was = position();
    }

    /** One tick of its way, on the side that moves it: its rider's client, or the server while nobody steers. */
    private void slide() {
        LivingEntity rider = getControllingPassenger();
        float steers = rider == null ? 0.0F : Mth.clamp(rider.xxa, -1.0F, 1.0F), pushes = rider == null ? 0.0F : rider.zza;
        boolean wet = isInWater(), held = onGround() || onHill;
        boolean snow = onHill || SnowPlay.isSnowy(level(), getOnPos());
        Vec3 motion = getDeltaMovement(), flat = motion.multiply(1.0, 0.0, 1.0);
        double fast = flat.length();

        turned = -steers * TURN * (held || wet ? 1.0F : 0.6F) * Mth.clamp((float) fast / 0.25F, 0.4F, 1.0F);
        setYRot(getYRot() + turned);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot());
        double along = flat.dot(ahead);
        Vec3 aside = flat.subtract(ahead.scale(along));
        if (held || wet) {
            aside = aside.scale(SIDEWAYS);
            along *= wet ? SWIMS : snow ? GLIDES : DRAGS;
            double most = snow || wet ? PUSHED : PUSHED_DRY;
            if (pushes > 0.0F && along < most) {
                along = Math.min(most, along + PUSH);
            } else if (pushes < 0.0F) {
                along = along > 0.03 ? along * 0.9 : Math.max(-PUSHED_DRY, along - PUSH);
            }
            if (onHill) {
                double front = floorAt(getX() + ahead.x * 0.4, getZ() + ahead.z * 0.4), back = floorAt(getX() - ahead.x * 0.4, getZ() - ahead.z * 0.4);
                if (!Double.isNaN(front) && !Double.isNaN(back) && Math.abs(back - front) < WALL) {
                    along += (back - front) / 0.8 * DRAWN;
                }
            } else if (held && !Double.isNaN(ground) && snow) {
                // What it has come down since it last had ground is speed now, and what it got up is none.
                double down = Mth.clamp(ground - getY(), -WALL, 4.0);
                along = Math.abs(down) < 0.01 ? along : Math.signum(along) * Math.sqrt(Math.max(0.0, along * along + 2.0 * STEPS * down));
            }
            ground = getY();
        } else {
            flat = flat.scale(FLIES);
            along = flat.dot(ahead);
            aside = flat.subtract(ahead.scale(along)).scale(0.97);
        }
        along = Mth.clamp(along, -FASTEST, FASTEST);
        double up = wet ? motion.y * 0.8 + (getFluidHeight(FluidTags.WATER) - 0.25) * 0.12 : motion.y - FALLS;
        setDeltaMovement(ahead.x * along + aside.x, up, ahead.z * along + aside.z);

        Vec3 from = position();
        move(MoverType.SELF, getDeltaMovement());
        settle(from);
        // It tilts with its way.
        double way = position().subtract(from).horizontalDistance();
        float tilt = way < 0.02 ? onHill ? tilted() : 0.0F : (float) (Mth.atan2(from.y - getY(), way) * Mth.RAD_TO_DEG);
        setXRot(getXRot() + (Mth.clamp(tilt, -40.0F, 40.0F) - getXRot()) * 0.35F);
    }

    /** How the hill is under it. */
    private float tilted() {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot()).scale(0.4);
        double front = floorAt(getX() + ahead.x, getZ() + ahead.z), back = floorAt(getX() - ahead.x, getZ() - ahead.z);
        return Double.isNaN(front) || Double.isNaN(back) ? 0.0F : (float) (Mth.atan2(back - front, 0.8) * Mth.RAD_TO_DEG);
    }

    private double floorAt(double x, double z) {
        return SnowHill.floor(level(), x, z);
    }

    /** The hill bears it by its true height and not by its parts, so that it goes down it smoothly; and a wall of it stops it. */
    private void settle(Vec3 from) {
        onHill = false;
        double floor = floorAt(getX(), getZ());
        if (Double.isNaN(floor) || getY() > floor + 0.001) {
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (floor - from.y > WALL) {
            setPos(from.x, Math.max(getY(), from.y), from.z);
            setDeltaMovement(motion.multiply(-0.3, 1.0, -0.3));
            return;
        }
        setPos(getX(), floor, getZ());
        setDeltaMovement(motion.x, Mth.clamp(floor - from.y, -1.0, 0.5), motion.z);
        setOnGround(true);
        onHill = true;
        resetFallDistance();
    }

    /** Snow flies up behind it, and it scrapes. Client side. */
    private void spray() {
        Vec3 way = position().subtract(was);
        double fast = way.horizontalDistance();
        if (fast < 0.12 || fast > 4.0 || !(SnowHill.bears(this) || onGround() && SnowPlay.isSnowy(level(), getOnPos()) || !isControlledByLocalInstance() && SnowPlay.isSnowy(level(), getOnPos()))) {
            return;
        }
        for (int flake = 0; flake < (int) (fast * 7.0) + 1; flake++) {
            Vec3 at = position().subtract(way.normalize().scale(0.6)).add(random.triangle(0.0, 0.4), 0.08, random.triangle(0.0, 0.4));
            level().addParticle(random.nextBoolean() ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, -way.x * 0.15, 0.05 + fast * 0.1, -way.z * 0.15);
        }
        if (tickCount % 4 == 0) {
            level().playLocalSound(getX(), getY(), getZ(), ModSounds.SNOW_GLIDE.get(), getSoundSource(), (float) Math.min(0.6, fast * 0.8), 0.7F + (float) fast * 0.5F, false);
        }
    }

    // ---- A ride down the hill ----

    private void ride(ServerLevel here) {
        ServerPlayer rider = getControllingPassenger() instanceof ServerPlayer player ? player : null;
        if (lent) {
            alone = isVehicle() || position().distanceToSqr(stood) < 4.0 ? 0 : alone + 1;
            if (alone > WAITS || !SnowDay.on(here)) {
                ejectPassengers();
                SnowPlay.puff(here, position().add(0.0, 0.3, 0.0), 16);
                discard();
                return;
            }
        }
        steered = rider == null ? 0 : steered + 1;
        if (steered == TELLS && began < 0) {
            rider.displayClientMessage(Component.translatable("message.bleach.sled.hint", Component.keybind("key.forward"), Component.keybind("key.left"), Component.keybind("key.right"),
                    Component.keybind("key.sneak")).withStyle(ChatFormatting.YELLOW), true);
        }
        SnowGround.Fall fall = rider == null ? null : SnowGround.in(here);
        if (fall == null) {
            began = -1;
            again = 0;
            return;
        }
        BlockPos corner = fall.corner();
        double x = getX() - corner.getX(), z = getZ() - corner.getZ(), before = was.z - corner.getZ(), beforeX = was.x - corner.getX();
        if (before > SnowSlope.TOP && z <= SnowSlope.TOP && SnowHill.bears(this)) {
            began = tickCount;
            flags = 0;
            again = 0;
            starters.clear();
            riders().forEach(one -> starters.add(one.getUUID()));
        }
        if (began >= 0) {
            for (int pair = 0; pair < SnowSlope.FLAGS.size(); pair++) {
                SnowSlope.Flags two = SnowSlope.FLAGS.get(pair);
                if (before > two.z() && z <= two.z() && Math.abs(Mth.lerp((before - two.z()) / (before - z), beforeX, x) - two.x()) <= SnowSlope.Flags.HALF) {
                    flags |= 1 << pair;
                    here.playSound(null, this, SoundEvents.NOTE_BLOCK_BELL.value(), getSoundSource(), 1.0F, 1.0F + 0.25F * Integer.bitCount(flags));
                }
            }
            int took = tickCount - began;
            if (before > SnowSlope.FINISH && z <= SnowSlope.FINISH && x > SnowSlope.FINISH_WEST && x < SnowSlope.FINISH_EAST) {
                finish(here, took);
            } else if (took > LONGEST || z > SnowSlope.TOP + 1.0) {
                began = -1;
            } else if (took % 2 == 0) {
                riders().forEach(one -> one.displayClientMessage(Component.translatable("message.bleach.sled.time", seconds(took), flown()).withStyle(ChatFormatting.AQUA), true));
            }
        } else if (again > 0) {
            again--;
            if (((LivingEntityAccessor) rider).bleach$wantsToJump() && SnowHill.in(here) != null) {
                again = 0;
                toTheTop(rider, corner);
            }
        }
    }

    private List<ServerPlayer> riders() {
        return getPassengers().stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
    }

    /** The flags it went through, and those it did not. */
    private MutableComponent flown() {
        MutableComponent all = Component.empty();
        for (int pair = 0; pair < SnowSlope.FLAGS.size(); pair++) {
            all.append(Component.literal("⚑").withStyle((flags & 1 << pair) != 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        return all;
    }

    /** These ticks as seconds, for people to read. */
    public static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20.0F);
    }

    private void finish(ServerLevel here, int took) {
        int missed = SnowSlope.FLAGS.size() - Integer.bitCount(flags), time = took + missed * MISSED;
        began = -1;
        again = AGAIN;
        SnowMark mark = SnowMark.get(here.getServer().overworld());
        for (ServerPlayer one : riders()) {
            if (!starters.contains(one.getUUID())) {
                continue;
            }
            Milestones.grant(one, Milestones.SLED);
            if (missed == 0) {
                Milestones.grant(one, Milestones.SLED_FLAGS);
            }
            int best = mark.rode(one, time);
            MutableComponent line = missed == 0 ? Component.translatable("message.bleach.sled.done", seconds(time)) : Component.translatable("message.bleach.sled.done.missed", seconds(time), missed, seconds(missed * MISSED));
            line.append(" ").append(best < 0 ? Component.translatable("message.bleach.sled.first") : time < best ? Component.translatable("message.bleach.sled.best", seconds(best))
                    : Component.translatable("message.bleach.sled.not_best", seconds(best)));
            one.sendSystemMessage(line.withStyle(ChatFormatting.AQUA));
            one.displayClientMessage(Component.translatable("message.bleach.sled.again", Component.keybind("key.jump")).withStyle(ChatFormatting.YELLOW), true);
        }
        here.playSound(null, this, SoundEvents.PLAYER_LEVELUP, getSoundSource(), 0.7F, 1.4F);
        here.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 1.0, getZ(), 20, 0.4, 0.4, 0.4, 0.1);
    }

    /** Sets it on top again, with all who sit on it. */
    private void toTheTop(ServerPlayer rider, BlockPos corner) {
        Vec3 top = Vec3.atLowerCornerOf(corner).add((SnowSlope.WEST + SnowSlope.EAST) / 2.0, SnowSlope.GRASS + SnowSlope.HIGH, SnowSlope.TOP + 1.4);
        setDeltaMovement(Vec3.ZERO);
        moveTo(top.x, top.y, top.z, 180.0F, 0.0F);
        getPassengers().forEach(this::positionRider);
        was = top;
        // Whoever steers it has to hear it, as its own client moves it.
        rider.connection.send(new ClientboundMoveVehiclePacket(this));
        playSound(SoundEvents.ENDERMAN_TELEPORT, 0.4F, 1.6F);
    }

    // ---- Who sits on it ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof DyeItem dye && !lent) {
            if (!level().isClientSide && dye.getDyeColor() != paint()) {
                paint(dye.getDyeColor());
                playSound(SoundEvents.DYE_USE, 1.0F, 1.0F);
                held.consume(1, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide && !isVehicle() && !lent) {
                player.getInventory().placeItemBackInInventory(asItem());
                playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.2F);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        // No giant fits on it.
        return passenger instanceof Player && passenger.getBbWidth() < 1.0F && getPassengers().size() < SEATS;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        double along = getPassengers().size() < 2 ? -0.12 : getPassengers().indexOf(passenger) == 0 ? 0.2 : -0.52;
        return new Vec3(0.0, 0.3, along).xRot(-getXRot() * Mth.DEG_TO_RAD).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** They turn with it, and can look about as far as one can over a shoulder. */
    @Override
    protected void positionRider(Entity passenger, MoveFunction function) {
        super.positionRider(passenger, function);
        if (passenger instanceof LivingEntity one) {
            passenger.setYRot(passenger.getYRot() + turned);
            passenger.setYHeadRot(passenger.getYHeadRot() + turned);
            onPassengerTurned(one);
        }
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        passenger.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(passenger.getYRot() - getYRot()), most = Mth.clamp(off, -105.0F, 105.0F);
        passenger.yRotO += most - off;
        passenger.setYRot(passenger.getYRot() + most - off);
        passenger.setYHeadRot(passenger.getYRot());
    }

    // ---- Its body ----

    /** The hill bears it in its own way ({@link #settle}), and a snowman stands in its way. */
    @Override
    public boolean canCollideWith(Entity other) {
        return super.canCollideWith(other) && !(other instanceof net.neoforged.neoforge.entity.PartEntity<?> part && part.getParent() instanceof SnowHill);
    }

    @Override
    public float maxUpStep() {
        return isInWater() ? 1.3F : 1.0F;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canUsePortal(boolean passengers) {
        return false;
    }

    /** It and who sits on it land softly in the snow. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        toX = x;
        toY = y;
        toZ = z;
        toYaw = yRot;
        toPitch = xRot;
        toSteps = 3;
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

    @Override
    public float lerpTargetXRot() {
        return toSteps > 0 ? toPitch : getXRot();
    }

    @Override
    public float lerpTargetYRot() {
        return toSteps > 0 ? toYaw : getYRot();
    }

    // ---- As a thing one carries ----

    private ItemStack asItem() {
        ItemStack stack = new ItemStack(ModItems.SLED.get());
        stack.set(DataComponents.BASE_COLOR, paint());
        stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        return stack;
    }

    @Override
    protected Item getDropItem() {
        return ModItems.SLED.get();
    }

    @Override
    protected void destroy(DamageSource source) {
        kill();
        if (!lent && level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            spawnAtLocation(asItem());
        }
    }

    @Override
    public ItemStack getPickResult() {
        return asItem();
    }

    @Override
    public boolean shouldBeSaved() {
        return !lent && super.shouldBeSaved();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("paint", entityData.get(PAINT));
        // Only with a player who leaves the game on it.
        tag.putBoolean("lent", lent);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(PAINT, (byte) Mth.clamp(tag.contains("paint") ? tag.getByte("paint") : DyeColor.RED.getId(), 0, 15));
        lent = tag.getBoolean("lent");
    }
}
