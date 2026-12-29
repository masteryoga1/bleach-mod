package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.item.ChainOfHellItem;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.ShakonmakuEvents;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.SpiritEvents;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * The hook of a Chain of Hell, thrown out of a soul's hand: it bites into the first ground or foe it meets. A light foe is
 * dragged to whoever threw it; ground, or a foe too heavy for that, drags the thrower to itself instead. Then it flies home
 * to the hand. It is no creature, is never saved, and goes with its thrower or their chain.
 */
public class HellHook extends Entity {
    /** What it does now. */
    public enum State { OUT, HOLDS, DRAGS, HOME }

    public static final double SPEED = 2.0;
    /** Ticks it flies out, so 24 blocks, and the longest it holds or drags. */
    public static final int OUT_TICKS = 12, HOLD_TICKS = 60, DRAG_TICKS = 40;
    static final float HARM = 6.0F;
    /** The fewest ticks it goes home for, so that its thrower's client learns it let go and hops them over the edge. */
    private static final int HOME_TICKS = 4;
    private static final double RENDER_DISTANCE = 128.0;
    /** How near a soul is drawn to ground it holds, or to a foe's side, and a foe to the soul. */
    private static final double NEAR = 1.7, BESIDE = 1.2;
    /** A foe larger than this, or that a blow moves less than this share of, is too heavy to drag. */
    private static final double LARGEST = 2.6, LEAST_MOVED = 0.25;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(HellHook.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(HellHook.class, EntityDataSerializers.BYTE);

    private Vec3 step = Vec3.ZERO;
    /** Whom it bit into, and where on them, from their feet. */
    @Nullable
    private LivingEntity foe;
    private Vec3 grip = Vec3.ZERO;
    /** Ticks in its state; and how near the soul was when it last came nearer, and how long ago that was. */
    private int since, stalled;
    private double nearest;
    /** Client side: where the server last put it, or null before it moved, whether it drew the player last tick, and whether it has them there. */
    @Nullable
    private Vec3 sent;
    private boolean drew, arrived;

    /** Never culled by its own box, as its chain is drawn back to the hand. */
    public HellHook(EntityType<? extends HellHook> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    /** Throws it from this soul's eyes, where they look. */
    public static HellHook launch(ServerLevel level, Player owner) {
        HellHook hook = new HellHook(ModEntities.HELL_HOOK.get(), level);
        hook.step = owner.getLookAngle().scale(SPEED);
        hook.setPos(owner.getEyePosition().subtract(0.0, 0.25, 0.0));
        hook.entityData.set(DATA_OWNER, owner.getId());
        level.addFreshEntity(hook);
        return hook;
    }

    /** The one this soul has out, or null. */
    @Nullable
    public static HellHook of(Player owner) {
        return owner.level().getEntitiesOfClass(HellHook.class, owner.getBoundingBox().inflate(SPEED * OUT_TICKS + 24.0),
                hook -> hook.entityData.get(DATA_OWNER) == owner.getId()).stream().findFirst().orElse(null);
    }

    /** Whoever threw it, or null, as on a client that does not know them. */
    @Nullable
    public Player owner() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof Player owner ? owner : null;
    }

    public State state() {
        return State.values()[Mth.clamp(entityData.get(DATA_STATE), 0, State.values().length - 1)];
    }

    private void become(State state) {
        entityData.set(DATA_STATE, (byte) state.ordinal());
        since = 0;
        stalled = 0;
        nearest = Double.MAX_VALUE;
    }

    /** Lets go of whatever it holds and flies home. */
    public void letGo() {
        foe = null;
        if (state() != State.HOME) {
            become(State.HOME);
            if (owner() instanceof Player owner) {
                owner.getCooldowns().addCooldown(ModItems.CHAIN_OF_HELL.get(), ChainOfHellItem.REST_TICKS);
            }
        }
    }

    @Override
    public void tick() {
        Player owner = owner();
        if (!(level() instanceof ServerLevel server)) {
            setPos(sent != null ? sent : position());
            draw(owner);
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isSpectator() || distanceTo(owner) > 64.0F
                || !owner.isHolding(ModItems.CHAIN_OF_HELL.get())) {
            letGo();
            discard();
            return;
        }
        since++;
        switch (state()) {
            case OUT -> fly(server, owner);
            case HOLDS -> hold(owner);
            case DRAGS -> drag(owner);
            case HOME -> {
                Vec3 to = owner.getEyePosition().subtract(0.0, 0.4, 0.0).subtract(position());
                boolean near = to.length() <= SPEED * 1.5;
                if (near && since >= HOME_TICKS || since > 40) {
                    discard();
                } else if (!near) {
                    setPos(position().add(to.normalize().scale(SPEED * 1.5)));
                }
            }
        }
    }

    /** A tick of its way out: into the first ground or foe there, or home from what no spirit passes, or its end. */
    private void fly(ServerLevel server, Player owner) {
        Vec3 from = position(), to = from.add(step);
        SpiritClip.Hit ground = SpiritClip.clip(server, new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, CollisionContext.empty()));
        boolean met = ground.block().getType() != HitResult.Type.MISS;
        Vec3 end = met ? ground.block().getLocation() : to;
        LivingEntity struck = SpiritProjectiles.creaturesIn(server, getBoundingBox().expandTowards(end.subtract(from)).inflate(0.3),
                        other -> SpiritProjectiles.mayStrike(owner, other) && !SpiritEvents.cannotTouch(owner, other)).stream()
                .min(Comparator.comparingDouble(other -> other.distanceToSqr(from))).orElse(null);
        if (DankuWall.meet(server, from, end, owner, DankuWall.Art.PROJECTILE) != null
                || ShakonmakuEvents.stops(server, owner, from, end)) {
            letGo();
        } else if (struck != null) {
            bite(owner, struck, from);
        } else if (met) {
            setPos(end);
            if (ground.negated()) {
                letGo();
                return;
            }
            become(State.HOLDS);
            SpiritSenses.play(this, ModSounds.CHAIN_OF_HELL_BITES.get(), getSoundSource(), 1.0F, 1.0F, false);
        } else {
            setPos(end);
            if (since >= OUT_TICKS) {
                letGo();
            }
        }
    }

    /** Into this foe: it is struck, then dragged if it is light enough, and else drags. One it does not harm it lets be. */
    private void bite(Player owner, LivingEntity struck, Vec3 from) {
        // On its skin on the way to it, so that a giant is held where it was struck.
        Vec3 at = struck.getBoundingBox().inflate(0.1).clip(from, from.add(step)).orElse(from.add(step.scale(0.5)));
        setPos(at);
        boolean hurt = struck.hurt(damageSources().thrown(this, owner), HARM);
        if (!hurt || !struck.isAlive()) {
            letGo();
            return;
        }
        foe = struck;
        grip = at.subtract(struck.position());
        become(heavy(struck) ? State.HOLDS : State.DRAGS);
        SpiritSenses.play(this, ModSounds.CHAIN_OF_HELL_BITES.get(), getSoundSource(), 1.0F, 1.0F, false);
    }

    /** Whether it cannot be dragged: a boss, or too large, or too firm on its feet, or held where it is. */
    public static boolean heavy(LivingEntity foe) {
        return foe instanceof BossFloor.Floored || foe.getBbHeight() > LARGEST || foe.getBbWidth() > LARGEST || foe.isPassenger() || BakudoEffect.bound(foe)
                || Negacion.held(foe) || 1.0 - foe.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < LEAST_MOVED;
    }

    /**
     * Holds fast and draws its thrower in, which their own client does ({@link #draw}), until they are there, sneak, are bound,
     * come no nearer for half a second, or have hung on it for {@link #HOLD_TICKS}.
     */
    private void hold(Player owner) {
        if (foe != null) {
            if (!foe.isAlive() || foe.level() != level()) {
                letGo();
                return;
            }
            setPos(foe.position().add(grip));
        }
        double far = pull(owner).length();
        if (far < nearest - 0.2) {
            nearest = far;
            stalled = 0;
        } else {
            stalled++;
        }
        owner.resetFallDistance();
        if (far <= NEAR || since > HOLD_TICKS || stalled > 10 && since > 15 || owner.isShiftKeyDown() || owner.isPassenger()
                || BakudoEffect.bound(owner) || Negacion.held(owner)) {
            letGo();
        }
    }

    /** From the middle of its thrower to it. */
    private Vec3 pull(Player owner) {
        return position().subtract(owner.getBoundingBox().getCenter());
    }

    /** Drags its foe along the ground to its thrower's side. */
    private void drag(Player owner) {
        if (foe == null || !foe.isAlive() || foe.level() != level() || since > DRAG_TICKS || owner.isShiftKeyDown() || heavy(foe)) {
            letGo();
            return;
        }
        Vec3 to = owner.position().subtract(foe.position());
        double far = to.length();
        if (far <= BESIDE + (owner.getBbWidth() + foe.getBbWidth()) * 0.5) {
            foe.setDeltaMovement(Vec3.ZERO);
            foe.hurtMarked = true;
            letGo();
            return;
        }
        double speed = Math.min(1.1, 0.25 + far * 0.12);
        Vec3 way = to.scale(speed / far);
        // Lifted a little, so that a step does not stop it.
        foe.setDeltaMovement(way.x, Math.max(way.y, foe.horizontalCollision ? 0.35 : 0.08), way.z);
        foe.hurtMarked = true;
        foe.resetFallDistance();
        setPos(foe.position().add(grip));
    }

    /** Client side: a player's own client moves them, so it draws them in, and hops them up a ledge once they are there. */
    private void draw(@Nullable Player owner) {
        if (owner == null || !owner.isLocalPlayer()) {
            return;
        }
        boolean draws = state() == State.HOLDS;
        Vec3 to = pull(owner);
        double far = to.length();
        if (draws || drew) {
            arrived |= far <= NEAR + 0.3;
        }
        if (draws) {
            if (far > NEAR) {
                owner.setDeltaMovement(to.scale(Math.min(1.3, 0.3 + far * 0.12) / far));
            }
            owner.resetFallDistance();
        } else if (drew && arrived) {
            Vec3 on = owner.getDeltaMovement();
            // Enough of a hop to stand a block above where it held.
            double rise = getY() + 1.0 - owner.getY();
            owner.setDeltaMovement(on.x * 0.5, rise > 0.5 ? Math.min(0.85, 0.08 + Math.sqrt(0.16 * rise)) : on.y * 0.5, on.z * 0.5);
        }
        drew = draws;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE * RENDER_DISTANCE;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        sent = new Vec3(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_STATE, (byte) 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
