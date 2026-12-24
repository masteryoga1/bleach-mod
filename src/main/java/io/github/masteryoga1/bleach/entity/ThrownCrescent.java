package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Nnoitra's great blade out on its chain ({@link CrescentGoal}): from his middle along one level line, and home the same
 * way. It is drawn as the blade he still holds, so there is none to lose or pick up, and is no creature: nothing hunts it,
 * aims at it or carries it. It lives only while he shows it away ({@link Nnoitra#away}), which is every end it has.
 */
public class ThrownCrescent extends Entity {
    /** Its way out in ticks, the blocks it covers in each, and the ticks it hangs at the end: 44 out and home. */
    private static final int OUT = 20, BREATH = 4;
    private static final double SPEED = 0.7;
    private static final EntityDataAccessor<Integer> DATA_OWNER =
            SynchedEntityData.defineId(ThrownCrescent.class, EntityDataSerializers.INT);

    /** Server side: where it left him, a tick of its way out, how many of them it is from there, and the breath left. */
    private Vec3 start = Vec3.ZERO, step = Vec3.ZERO;
    private int out, breath;
    private boolean homeward;
    /** Whom it has met on this way, out or home. */
    private final List<LivingEntity> met = new ArrayList<>();
    /** Client side: where the server last put it, or null before it moved. */
    @Nullable
    private Vec3 sent;

    /** Never culled by its own box, as its chain is drawn back to his hand. */
    public ThrownCrescent(EntityType<? extends ThrownCrescent> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    /** Sends his blade out this level way, and shows it away. Public for the smoke test. */
    public static ThrownCrescent launch(Nnoitra his, Vec3 way) {
        ThrownCrescent crescent = new ThrownCrescent(ModEntities.SANTA_TERESA_CRESCENT.get(), his.level());
        crescent.start = his.getBoundingBox().getCenter().subtract(0.0, crescent.getBbHeight() * 0.5, 0.0);
        crescent.step = way.normalize().scale(SPEED);
        crescent.setPos(crescent.start);
        crescent.entityData.set(DATA_OWNER, his.getId());
        his.setWinds(Nnoitra.AWAY);
        his.level().addFreshEntity(crescent);
        return crescent;
    }

    /** He whose blade it is while he shows it away, or null, as on a client that does not know him. */
    @Nullable
    public Nnoitra owner() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof Nnoitra his && his.away() ? his : null;
    }

    /**
     * A tick of its way, whatever nudged it since the last, and nothing of an entity's own: no fire, water or portal takes
     * it. On a client it only goes where it was sent, a tick at a time, and so is drawn gliding.
     */
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel server)) {
            setPos(sent != null ? sent : position());
            return;
        }
        Nnoitra his = owner();
        if (his == null) {
            discard();
            return;
        }
        if (!homeward) {
            strike(server, his, step);
            Vec3 middle = getBoundingBox().getCenter();
            boolean turned = !open(server, middle, middle.add(step));
            out += turned ? 0 : 1;
            breath = turned ? 0 : BREATH;
            homeward = turned || out == OUT;
            met.removeIf(struck -> homeward);
        } else if (--breath < 0) {
            strike(server, his, step.reverse());
            out--;
        }
        setPos(start.add(step.scale(out)));
        if (homeward && out == 0) {
            his.endWindUp();
        }
    }

    /**
     * Strikes those in the open whom its next step touches, his Cero would strike and he may fight, once on this way: as
     * from where it is itself, so a shield must be turned to it.
     */
    private void strike(ServerLevel server, Nnoitra his, Vec3 next) {
        Vec3 middle = getBoundingBox().getCenter();
        for (LivingEntity target : SpiritProjectiles.creaturesIn(server, getBoundingBox().move(next),
                target -> !met.contains(target) && CeroBeam.mayStrike(his, target) && his.canAttack(target)
                        && open(server, middle, target.getBoundingBox().getCenter()))) {
            met.add(target);
            target.hurt(CeroBeam.sourceOf(server, his, this, NnoitraArts.SWEEP),
                    (float) BleachConfig.get(BleachConfig.NNOITRA_THROW_DAMAGE));
        }
    }

    private static boolean open(ServerLevel server, Vec3 from, Vec3 to) {
        return SpiritClip.clip(server, new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                CollisionContext.empty())).block().getType() == HitResult.Type.MISS;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        sent = new Vec3(x, y, z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
