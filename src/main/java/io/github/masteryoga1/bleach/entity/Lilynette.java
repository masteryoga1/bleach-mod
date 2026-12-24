package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lilynette, Starrk's other half and his sharp-tongued comrade: awake by his bed's foot while he sleeps, then a step behind
 * his left shoulder, where she ducks before each Cero of his ({@link Starrk#ceroGoal}). He makes her, and she goes with him,
 * or, as he releases, into his hands: his pistols speak as her from then on, till he falls ({@link Starrk#falls}).
 *
 * <p>She is seen and heard as spirits are, but is no creature: nothing hunts, binds, trains on or counts her. A hand, an
 * arrow and a hook look for what may be picked, and a body, a boat and a cart for what may be pushed, which no entity is by
 * itself; a lead takes only creatures; and her tick is her own, so no water, wind, blast or portal takes her either.
 */
public class Lilynette extends Entity {
    /** What she does, synced so a client may draw it. Any other reads as {@link #STANDS}. */
    public static final byte STANDS = 0, KICKS = 1, DUCKS = 2, LAUGHS = 3, SCOLDS = 4, WAVES = 5;
    private static final int WAVE_TICKS = 24;
    /** Where she stands by him, from him and facing as he does, the first that has her in no stone: a step behind his left
     * shoulder, right behind him, or where he stands. */
    private static final List<Vec3> BY_HIM = List.of(new Vec3(1.0, 0.0, -0.8), new Vec3(0.0, 0.0, -1.1), Vec3.ZERO);
    private static final EntityDataAccessor<Byte> DATA_STATE =
            SynchedEntityData.defineId(Lilynette.class, EntityDataSerializers.BYTE);
    /** His id while she is by him, where a client puts her itself, in step with him as it draws him; by his bed, -1. */
    private static final EntityDataAccessor<Integer> DATA_BY =
            SynchedEntityData.defineId(Lilynette.class, EntityDataSerializers.INT);

    /** Server side: whose she is; and till when she kicks, since when she has ducked, and till when, in game time. */
    private Starrk his;
    private long kicksTill, duckedAt, ducksTill;

    public Lilynette(EntityType<? extends Lilynette> type, Level level) {
        super(type, level);
    }

    /** His, in her place. Server side. */
    Lilynette(Starrk his) {
        this(ModEntities.LILYNETTE.get(), his.level());
        this.his = his;
        setPos(his.position());
        tick();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_STATE, STANDS).define(DATA_BY, -1);
    }

    /** Says this line of hers to these souls in chat, under her name, as his are said. */
    static void say(List<? extends Player> souls, String line) {
        Component said = Component.translatable("chat.type.text", ModEntities.LILYNETTE.get().getDescription(),
                Component.translatable("message.bleach.lilynette." + line));
        souls.forEach(soul -> soul.sendSystemMessage(said));
    }

    public byte state() {
        byte state = entityData.get(DATA_STATE);
        return state > STANDS && state <= WAVES ? state : STANDS;
    }

    /** Has her kick his bed's frame. Server side. */
    void kick() {
        kicksTill = level().getGameTime() + 14L;
        SpiritSenses.play(this, SoundEvents.WOOD_HIT, getSoundSource(), 1.0F, 0.7F, false);
    }

    boolean kicking() {
        return level().getGameTime() < kicksTill;
    }

    /**
     * Has her duck, with a high note heard 32 blocks off, or stay down, for this many ticks from now; never asked as she
     * kicks. For how many she has been down. Server side; public for the smoke.
     */
    public int duck(int ticks) {
        long now = level().getGameTime();
        if (now >= ducksTill) {
            duckedAt = now;
            SpiritSenses.play(this, ModSounds.LILYNETTE_DUCK.get(), getSoundSource(), 2.0F, 1.0F, false);
        }
        ducksTill = now + ticks;
        return (int) (now - duckedAt);
    }

    /** Him, while she is by him: for her renderer too. */
    @Nullable
    public Starrk by() {
        return level().getEntity(entityData.get(DATA_BY)) instanceof Starrk by ? by : null;
    }

    /** Whether, he beaten, she keeps to where she stands. Not as she is made, or she would have no place yet. */
    private boolean stays() {
        return state() >= SCOLDS && tickCount > 0;
    }

    /** Nothing of an entity's own (see the class). */
    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            if (his == null || !his.mayHaveHer(0)) {
                if (his != null) {
                    his.runs(server, getBoundingBox().getCenter(), his.getBoundingBox().getCenter());
                }
                discard();
                return;
            }
            settle();
        }
        Starrk by = by();
        if (stays()) {
            Vec3 way = by == null ? getLookAngle() : by.position().subtract(position());
            setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
        } else if (by != null) {
            setYRot(by.yBodyRot);
            BY_HIM.stream().map(spot -> from(by, spot)).anyMatch(this::goes);
        } else if (level().isClientSide()) {
            setPos(getPositionCodec().getBase());
            setYRot(Starrk.ROW.ground().yaw() + (state() == KICKS ? 180.0F : 0.0F));
        }
    }

    private static Vec3 from(Starrk by, Vec3 spot) {
        return by.position().add(spot.yRot(-by.yBodyRot * Mth.DEG_TO_RAD));
    }

    /** What she does now, and by whom; at his bed's foot as she kicks it, and while a place of hers by him is on its wool. */
    private void settle() {
        if (his.isReleased() && !his.isBeaten() && level().getGameTime() % 4L == 0L) {
            SpiritSenses.play(this, ModSounds.LILYNETTE_DUCK.get(), getSoundSource(), 1.0F, 0.7F, false);
        }
        entityData.set(DATA_STATE, his.isBeaten() ? his.mayHaveHer(WAVE_TICKS) ? SCOLDS : WAVES
                : his.isReleased() ? LAUGHS : kicking() ? KICKS : level().getGameTime() < ducksTill ? DUCKS : STANDS);
        boolean abed = !stays() && his.bed() != null && (kicking() || BY_HIM.stream().map(spot -> from(his, spot)
                .subtract(his.bed())).anyMatch(off -> Math.max(Math.abs(off.x), Math.abs(off.z)) < 2.3));
        entityData.set(DATA_BY, abed ? -1 : his.getId());
        if (abed) {
            setPos(his.bed().add(Vec3.directionFromRotation(0.0F, Starrk.ROW.ground().yaw()).scale(2.75)));
        }
    }

    /** Stands her here, up to 0.6 higher or a block lower as the ground is, unless that has her in stone. */
    private boolean goes(Vec3 at) {
        AABB over = getType().getDimensions().makeBoundingBox(at.add(0.0, 0.6, 0.0)).contract(0.0, 0.6, 0.0);
        if (!level().noCollision(this, over)) {
            return false;
        }
        double down = collideBoundingBox(this, new Vec3(0.0, -1.6, 0.0), over, level(), List.of()).y;
        setPos(at.add(0.0, down > -1.6 ? 0.6 + down : 0.0, 0.0));
        return true;
    }

    /** Left to her tick. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
    }

    /** Not by a blow, a blast, a flame or lightning, and it wakes nobody. Nor does a hand's blow at her begin. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    /** No piston or shulker shifts her. */
    @Override
    public void move(MoverType type, Vec3 way) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
