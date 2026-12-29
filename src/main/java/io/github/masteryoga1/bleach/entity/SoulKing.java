package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.RoyalGifts;
import io.github.masteryoga1.bleach.world.ReiokyuPlan;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * The Soul King, without arms or legs in his crystal, who holds the worlds apart by being there. Nothing harms him and he says
 * nothing; but his eyes open as a soul comes into his hall, and stay on it. One that kneels under him he may regard
 * ({@link RoyalGifts#regard}). {@code RoyalKeeper} keeps him in his place, and he is never saved.
 */
public class SoulKing extends Entity {
    /** How long a soul has to kneel, and how near the middle of the hall, in blocks. */
    public static final int KNEEL_TICKS = 100;
    public static final double KNEEL_NEAR = 9.0;
    /** How often he looks who is there. */
    private static final int EVERY = 5;
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(SoulKing.class, EntityDataSerializers.BOOLEAN);
    /** The souls in his hall, with how long each has knelt; under 0 for one he has answered since it knelt down. Server side. */
    private final Map<UUID, Integer> here = new HashMap<>();

    public SoulKing(EntityType<? extends SoulKing> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** One for the crystal of this palace, not in the world yet. */
    public static SoulKing of(ServerLevel palace) {
        SoulKing king = new SoulKing(ModEntities.SOUL_KING.get(), palace);
        king.setPos(ReiokyuPlan.THRONE);
        return king;
    }

    /** Whether his eyes are open. Both sides. */
    public boolean awake() {
        return entityData.get(AWAKE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && tickCount % EVERY == 0) {
            look(level);
        }
    }

    /** Sees who is in his hall now, and who of them kneels. */
    public void look(ServerLevel level) {
        Map<UUID, Integer> were = Map.copyOf(here);
        here.clear();
        for (ServerPlayer soul : level.players()) {
            if (soul.isAlive() && !soul.isSpectator() && ReiokyuPlan.inTheHall(soul.position())) {
                Integer knelt = were.get(soul.getUUID());
                if (knelt == null) {
                    RoyalGifts.beheld(soul);
                }
                boolean kneels = soul.isShiftKeyDown() && soul.onGround()
                        && Math.hypot(soul.getX() - getX(), soul.getZ() - getZ()) <= KNEEL_NEAR;
                int now = !kneels ? 0 : knelt == null ? EVERY : knelt < 0 ? knelt : knelt + EVERY;
                if (now >= KNEEL_TICKS) {
                    RoyalGifts.regard(soul);
                    now = -1;
                }
                here.put(soul.getUUID(), now);
            }
        }
        boolean awake = !here.isEmpty();
        if (awake != awake()) {
            entityData.set(AWAKE, awake);
            level.playSound(null, blockPosition(), awake ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 2.0F, 0.5F);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /** He hangs well over whoever looks up at him, in a hall as wide as a village square. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AWAKE, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
