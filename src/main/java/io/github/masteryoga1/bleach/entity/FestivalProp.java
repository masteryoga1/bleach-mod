package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalGame;
import io.github.masteryoga1.bleach.festival.FestivalRound;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One of the things a festival is made of ({@link FestivalThing}): a stall, the drum, a string of lanterns, the gate. It stands
 * while the festival is on and is gone with it, never saved, so that no town, however old, is changed by it. A stall is solid, and
 * a hand laid on it anywhere is a word with whoever keeps it.
 */
public final class FestivalProp extends Entity {
    private static final EntityDataAccessor<Byte> THING = SynchedEntityData.defineId(FestivalProp.class, EntityDataSerializers.BYTE);
    /** The round that is played at a stall with a game: the world's time it begins at, or 0 if nobody plays, its number, and what of it is hit already. */
    private static final EntityDataAccessor<Long> BEGINS = SynchedEntityData.defineId(FestivalProp.class, EntityDataSerializers.LONG), GONE = SynchedEntityData.defineId(FestivalProp.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(FestivalProp.class, EntityDataSerializers.INT);
    /** What the server tells of a drum that was beaten. */
    private static final byte BEATEN = 64;
    /** And what it tells somebody who begins to play at this stall, and who no longer does, that one alone. Public for tests. */
    public static final byte PLAYED = 65, LEFT = 66;
    /** How far off it is still drawn. */
    private static final double SEEN = 160.0;
    /** How far about a look a stall is looked for: half of the widest, and more. */
    private static final double NEAR = 4.0;

    /** When the drum was last beaten, by this thing's own age. Client side. */
    private int beaten = -100;
    /** Whether this side's own player is in the round that is on. Client side. */
    private boolean played;
    /** Server side. */
    @Nullable
    private FestivalRound round;

    public FestivalProp(EntityType<? extends FestivalProp> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static FestivalProp of(EntityType<FestivalProp> type, Level level, FestivalThing thing, double x, double y, double z, float yaw) {
        FestivalProp prop = new FestivalProp(type, level);
        prop.entityData.set(THING, (byte) thing.ordinal());
        prop.moveTo(x, y, z, yaw, 0.0F);
        return prop;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(THING, (byte) FestivalThing.RIVER.ordinal());
        builder.define(BEGINS, 0L);
        builder.define(GONE, 0L);
        builder.define(SEED, 1);
    }

    public FestivalThing thing() {
        return FestivalThing.of(entityData.get(THING));
    }

    /** How long ago the drum was beaten, in ticks. */
    public float sinceBeaten(float partialTick) {
        return tickCount - beaten + partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel here)) {
            return;
        }
        if (round != null) {
            round.tick();
        }
        if (tickCount % 20 == 0 && !Festival.on(here)) {
            // Who is in the middle of a game gets what it has brought so far.
            if (round != null) {
                round.finish();
            }
            discard();
        }
        if (round != null && round.over()) {
            round = null;
        }
    }

    // ---- Its game ----

    /** A hand on a stall with a game: it begins one, or is one try in the round that is on. */
    public void play(ServerPlayer player, FestivalGame game) {
        boolean held = FestivalRound.holds(player);
        if (round == null || round.over()) {
            // Else one held down would play and be paid all night, with nobody there.
            if (!held) {
                round = FestivalRound.begin(player, this, game);
            }
        } else {
            round.click(player);
        }
    }

    /** Whatever takes it out of the world, be it its land falling asleep, no round goes on without it. */
    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (round != null) {
            round.cancel();
            round = null;
        }
    }

    @Nullable
    public FestivalRound round() {
        return round;
    }

    /** Has everybody see the round of this number, with nothing hit yet. */
    public void show(long begins, int seed) {
        entityData.set(SEED, seed);
        entityData.set(GONE, 0L);
        entityData.set(BEGINS, begins);
    }

    public void showGone(long gone) {
        entityData.set(GONE, gone);
    }

    /** When the round that is played begins, or 0 if nobody plays. */
    public long begins() {
        return entityData.get(BEGINS);
    }

    /** Lets this one's client know that it plays here, or no longer does. */
    public void tellPlayed(ServerPlayer player, boolean plays) {
        player.connection.send(new ClientboundEntityEventPacket(this, plays ? PLAYED : LEFT));
    }

    /**
     * The stall that this player's look meets within its reach, whoever stands in between, and only one that this client's own player
     * plays at if so asked; or null. Where four play side by side, and the town looks on, somebody always stands in between, and would
     * take the click.
     */
    @Nullable
    public static FestivalProp behindOthers(Player player, boolean played) {
        Vec3 eye = player.getEyePosition(), to = eye.add(player.getLookAngle().scale(player.entityInteractionRange()));
        for (FestivalProp stall : player.level().getEntitiesOfClass(FestivalProp.class, new AABB(eye, to).inflate(NEAR), prop -> prop.thing().solid() && (prop.played || !played))) {
            if (stall.getBoundingBox().contains(eye) || stall.getBoundingBox().clip(eye, to).isPresent()) {
                return stall;
            }
        }
        return null;
    }

    public long gone() {
        return entityData.get(GONE);
    }

    public int seed() {
        return entityData.get(SEED);
    }

    /** A place of the world in this thing's own terms: x to its left, y up from its foot, z the way it looks. */
    public Vec3 inside(Vec3 at) {
        return inward(at.subtract(position()));
    }

    /** A direction in them. */
    public Vec3 inward(Vec3 way) {
        return way.yRot((float) Math.toRadians(getYRot()));
    }

    /** And back: where in the world this place of it is. */
    public Vec3 outside(Vec3 at) {
        return at.yRot((float) Math.toRadians(-getYRot())).add(position());
    }

    // ---- The room it takes ----

    @Override
    protected AABB makeBoundingBox() {
        FestivalThing thing = thing();
        return thing.solid() ? thing.room(getX(), getY(), getZ(), getYRot()) : super.makeBoundingBox();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (THING.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    @Override
    public void setYRot(float yaw) {
        super.setYRot(yaw);
        setBoundingBox(makeBoundingBox());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return thing().room(getX(), getY(), getZ(), getYRot()).inflate(1.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < SEEN * SEEN;
    }

    @Override
    public boolean canBeCollidedWith() {
        return thing().solid();
    }

    @Override
    public boolean isPickable() {
        return thing().solid();
    }

    // ---- A hand on it ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!thing().solid() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer visitor && !visitor.isSpectator()) {
            FestivalStalls.use(visitor, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A blow does nothing to it, but the drum is there to be hit, and a game is played with either hand. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer visitor && (thing() == FestivalThing.DRUM || FestivalGame.at(thing()) != null)) {
            FestivalStalls.use(visitor, this);
        }
        return true;
    }

    /** Has all who see it see it shake. */
    public void beat() {
        level().broadcastEntityEvent(this, BEATEN);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == BEATEN) {
            beaten = tickCount;
        } else if (event == PLAYED || event == LEFT) {
            played = event == PLAYED;
        } else {
            super.handleEntityEvent(event);
        }
    }

    // ---- Nothing moves or harms it ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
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
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
