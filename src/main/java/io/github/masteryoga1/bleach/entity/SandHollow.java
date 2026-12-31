package io.github.masteryoga1.bleach.entity;

import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Hollow of Hueco Mundo's dunes that can bury itself in sand. Buried it lies still with only a little of it showing, its
 * mask under the sand where no blow finds it, and is a flat, low thing to strike; a wisp of sand stirs over it now and
 * then. A blow brings it out at once, and so does the sand being dug away.
 */
public abstract class SandHollow extends Hollow {
    /** Its own synced flag: it lies buried. */
    private static final int FLAG_BURIED = 16;
    /**
     * How much of it stands out of the sand, as what is struck: half its height, and this much at most; and how far down
     * it is seen to go each tick.
     */
    private static final float SHOWING = 0.3F;
    private static final float SINK_STEP = 0.12F;
    private static final int STIR_TICKS = 50;

    /** How far down it is, now and a tick ago, for its model. Client side. */
    private float sunk;
    private float sunkBefore;
    /** The game time from which it may bury itself again. Not saved. */
    private long digReadyAt;

    protected SandHollow(EntityType<? extends SandHollow> type, Level level) {
        super(type, level);
    }

    /** Whether it lies buried in the sand. On both sides. */
    public boolean isBuried() {
        return getFlag(FLAG_BURIED);
    }

    /** How far down in the sand it is, from 0 to 1, for its model. */
    public float sunk(float partialTick) {
        return sunkBefore + (sunk - sunkBefore) * partialTick;
    }

    /** Whether it stands on sand it could dig into. */
    public boolean onSand() {
        BlockState ground = getBlockStateOn();
        return onGround() && (ground.is(ModBlocks.WHITE_SAND.get()) || ground.is(BlockTags.SAND));
    }

    /** Whether it may go down now: alive, on sand, its rest from the last time over, nothing holding it, and no pack to keep up with. */
    protected boolean mayBury() {
        return isAlive() && !isBuried() && level().getGameTime() >= digReadyAt && onSand() && !isPassenger()
                && !isSeized() && !isBaitHeld() && !isPractice() && !isDeparting() && packOf() == null;
    }

    /** Goes down into the sand. */
    public void bury() {
        setFlag(FLAG_BURIED, true);
        getNavigation().stop();
        dig(12);
    }

    /** Comes up out of the sand, and stays up for this many ticks at least. */
    public void unbury(int restTicks) {
        digReadyAt = level().getGameTime() + restTicks;
        if (isBuried()) {
            setFlag(FLAG_BURIED, false);
            dig(20);
        }
    }

    /** Sand flies, and is heard. */
    private void dig(int grains) {
        playSound(ModSounds.SAND_HOLLOW_DIG.get(), 0.9F, 0.9F + random.nextFloat() * 0.2F);
        stir(grains);
    }

    private void stir(int grains) {
        BlockState ground = getBlockStateOn();
        if (level() instanceof ServerLevel server && !ground.isAir()) {
            SpiritSenses.particles(server, new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1,
                    getZ(), grains, getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.1);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            sunkBefore = sunk;
            sunk = Math.clamp(sunk + (isBuried() ? SINK_STEP : -2.0F * SINK_STEP), 0.0F, 1.0F);
        } else if (isBuried()) {
            if (!isAlive() || !onSand()) {
                unbury(0);
            } else if ((tickCount + getId()) % STIR_TICKS == 0) {
                stir(2);
            }
        }
    }

    /** A blow brings it out of the sand. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isBuried()) {
            unbury(REGEN_DELAY_TICKS);
        }
        return hurt;
    }

    /** Buried, it is out of the way of whatever walks over it. */
    @Override
    public boolean isPushable() {
        return !isBuried() && super.isPushable();
    }

    @Override
    protected void flagsChanged() {
        refreshDimensions();
    }

    /** Buried, it is as low as what shows of it. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions whole = super.getDefaultDimensions(pose);
        if (!isBuried()) {
            return whole;
        }
        float showing = Math.min(SHOWING, whole.height() * 0.5F);
        return EntityDimensions.scalable(whole.width(), showing).withEyeHeight(showing * 0.8F);
    }
}
