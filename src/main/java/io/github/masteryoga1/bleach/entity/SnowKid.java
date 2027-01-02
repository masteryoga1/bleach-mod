package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.snow.SnowBattle;
import io.github.masteryoga1.bleach.snow.SnowPitch;
import io.github.masteryoga1.bleach.snow.SnowSide;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * A pupil of Karakura Town who is in a snowball fight where no player is ({@link SnowBattle}). It runs from wall to wall, makes snowballs
 * behind one, gets up, throws a few, and is down again. Nothing harms it, it is never saved, and it is gone with its fight.
 */
public final class SnowKid extends PathfinderMob implements TownLook.Wearer {
    private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(SnowKid.class, EntityDataSerializers.BYTE), LOOK = SynchedEntityData.defineId(SnowKid.class, EntityDataSerializers.BYTE);
    private static final List<TownLook> LOOKS = List.of(TownLook.BOY, TownLook.LASS, TownLook.LAD, TownLook.GIRL);
    private static final EntityDimensions CROUCHED = EntityDimensions.scalable(0.6F, 1.35F).withEyeHeight(1.15F);
    /** How fast its snowballs fly and how fast they fall, in blocks a tick. */
    private static final double THROWS = 1.35, FALLS = 0.03;
    private static final int STRAY_TICKS = 20;
    /** How long it is between two throws at least, by its skill, in ticks: a child of skill 1 hits some ten times in a fight, one of skill 3 some twenty times. */
    private static final int[] PAUSES = {50, 22, 10};

    private enum Doing {
        GOES, HIDES, THROWS
    }

    private BlockPos corner = BlockPos.ZERO;
    private int skill = 1;
    private Doing doing = Doing.THROWS;
    private List<Vec2> way = List.of();
    /** Where it was a tick ago on its way. */
    private Vec3 was = Vec3.ZERO;
    private int spot = -1;
    /** How long it is at that, how many balls it has left, and how long it has been on its way without getting on. */
    private int time = 20, balls = 1, stuck;

    public SnowKid(EntityType<? extends SnowKid> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SNOWBALL));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIDE, (byte) 0);
        builder.define(LOOK, (byte) 0);
    }

    /**
     * From now on it is of this side.
     *
     * @param skill how well it throws, from 1 to 3
     * @param spot  where it stands
     */
    public void plays(SnowSide side, int look, int skill, int spot, BlockPos corner) {
        this.spot = spot;
        entityData.set(SIDE, (byte) side.ordinal());
        entityData.set(LOOK, (byte) look);
        getAttribute(Attributes.SCALE).setBaseValue(look().size());
        this.skill = skill;
        this.corner = corner;
        time = 10 + random.nextInt(30);
    }

    /** Where it stands, or runs to. */
    public int spot() {
        return spot;
    }

    public SnowSide side() {
        return SnowSide.values()[entityData.get(SIDE) & 1];
    }

    @Override
    public TownLook look() {
        return LOOKS.get(entityData.get(LOOK) & 3);
    }

    // ---- What it does ----

    private double inX() {
        return getX() - corner.getX();
    }

    private double inZ() {
        return getZ() - corner.getZ();
    }

    @Override
    protected void customServerAiStep() {
        if (!SnowBattle.fights() || SnowBattle.of(this) == null) {
            return;
        }
        LivingEntity foe = foe();
        if (foe != null && doing != Doing.GOES) {
            getLookControl().setLookAt(foe, 30.0F, 30.0F);
        }
        if (SnowBattle.isWhite(this)) {
            // It wipes the snow out of its face first.
            return;
        }
        time--;
        if (doing != Doing.GOES && tickCount % 10 == 0 && !level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.9), one -> SnowBattle.side(one) == side()).isEmpty()) {
            // It makes room for whoever is no child of the computer's.
            go();
        }
        switch (doing) {
            case GOES -> walk();
            case HIDES -> {
                if (time <= 0) {
                    throwSome();
                }
            }
            case THROWS -> {
                if (skill > 1 && hidden() && random.nextInt(4) < skill && comes()) {
                    hide(15);
                } else if (time <= 0) {
                    if (foe != null && balls > 0) {
                        hurl(foe);
                        balls--;
                        time = PAUSES[skill - 1] + random.nextInt(10);
                    } else if (foe == null || random.nextInt(5) < 2) {
                        // Nobody is to be seen from here, or it has been here long enough.
                        go();
                    } else if (hidden()) {
                        hide(50 - skill * 10 + random.nextInt(20));
                    } else {
                        throwSome();
                    }
                }
            }
        }
    }

    private boolean hidden() {
        return spot >= 0 && SnowPitch.SPOTS.get(spot).hidden();
    }

    private void hide(int ticks) {
        doing = Doing.HIDES;
        time = ticks;
        crouches(true);
    }

    private void throwSome() {
        doing = Doing.THROWS;
        balls = 1 + random.nextInt(3);
        time = 16 - skill * 3;
        crouches(false);
    }

    /** To some other spot of its half, one behind a wall more often than not. */
    private void go() {
        List<Integer> spots = SnowBattle.free(side(), this);
        int to = spots.get(random.nextInt(spots.size()));
        if (!SnowPitch.SPOTS.get(to).hidden() && random.nextBoolean()) {
            to = spots.get(random.nextInt(Math.min(3, spots.size())));
        }
        way = to == spot ? List.of() : SnowPitch.way(inX(), inZ(), to);
        if (way.isEmpty()) {
            throwSome();
            return;
        }
        spot = to;
        doing = Doing.GOES;
        time = 200;
        stuck = 0;
        crouches(false);
    }

    private void walk() {
        Vec2 next = way.isEmpty() ? null : way.getFirst();
        if (next != null && Math.hypot(next.x - inX(), next.y - inZ()) < 0.4) {
            way = way.subList(1, way.size());
            next = way.isEmpty() ? null : way.getFirst();
        }
        stuck = position().subtract(was).horizontalDistance() < 0.02 ? stuck + 1 : 0;
        was = position();
        if (next == null || time <= 0 || stuck > 20) {
            // Something may stand there that is not the town's.
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
            setZza(0.0F);
            if (next != null) {
                spot = -1;
            }
            throwSome();
            return;
        }
        getMoveControl().setWantedPosition(corner.getX() + next.x, getY(), corner.getZ() + next.y, 1.0);
    }

    private void crouches(boolean crouches) {
        if (crouches != isShiftKeyDown()) {
            setShiftKeyDown(crouches);
            setPose(crouches ? Pose.CROUCHING : Pose.STANDING);
        }
    }

    /** The nearest of the others whom it sees past the walls. */
    @Nullable
    private LivingEntity foe() {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(36.0, 8.0, 36.0), one -> SnowBattle.side(one) == side().other() && one.isAlive() && !SnowBattle.isWhite(one) && sees(one)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean sees(LivingEntity one) {
        Vec3 off = Vec3.atLowerCornerOf(corner), from = getEyePosition().subtract(off), to = new Vec3(one.getX(), one.getY() + one.getBbHeight() * 0.9, one.getZ()).subtract(off);
        return SnowPitch.WALLS.stream().noneMatch(wall -> wall.clip(from, to).isPresent());
    }

    /** Whether a snowball is about to hit it. */
    private boolean comes() {
        return !level().getEntitiesOfClass(Snowball.class, getBoundingBox().inflate(4.0), ball -> ball.getOwner() != this && ball.getDeltaMovement().dot(position().subtract(ball.position())) > 0.0).isEmpty();
    }

    private void hurl(LivingEntity foe) {
        swing(InteractionHand.MAIN_HAND);
        Snowball ball = new Snowball(level(), this);
        double far = foe.position().subtract(position()).horizontalDistance(), flies = Math.max(1.0, far / THROWS);
        // It reckons with where the other goes, the better it is the more.
        Vec3 to = new Vec3(foe.getX(), foe.getY() + foe.getBbHeight() * 0.8, foe.getZ()).add(foe.getKnownMovement().multiply(1.0, 0.0, 1.0).scale(flies * 0.25 * skill)).subtract(ball.position());
        ball.shoot(to.x / flies, to.y / flies + FALLS * 0.5 * flies, to.z / flies, (float) THROWS, 8.0F - 2.0F * skill);
        playSound(SoundEvents.SNOWBALL_THROW, 0.6F, 0.5F + random.nextFloat() * 0.3F);
        level().addFreshEntity(ball);
    }

    /** Its side has won. */
    public void cheers() {
        crouches(false);
        swing(random.nextBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (onGround()) {
            getJumpControl().jump();
        }
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? CROUCHED : super.getDefaultDimensions(pose);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > STRAY_TICKS && SnowBattle.of(this) == null) {
            discard();
        }
    }

    // ---- It stays as it is ----

    /** Only {@code /kill} and the void reach it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return Bystander.spared(this, source);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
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
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }
}
