package io.github.masteryoga1.bleach.block;

import io.github.masteryoga1.bleach.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The tube of a bamboo fountain, which fills, tips over, and knocks on its stone as it comes back. It remembers nothing: each client works it out of the time. */
public final class BambooFountainBlockEntity extends BlockEntity {
    /** How long one round takes, and when in it the tube tips, is down, goes back, and knocks. */
    private static final int ROUND = 170, TIPS = 124, DOWN = 131, BACK = 150, KNOCK = 155;
    /** How many degrees its open end is up while it fills, and down as it pours. */
    private static final float UP = 20.0F, LOW = -27.0F;

    public BambooFountainBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BAMBOO_FOUNTAIN.get(), pos, state);
    }

    /** Where in its round one here is; no two in a garden knock together. */
    private static float when(BlockPos pos, long time, float partialTick) {
        return Math.floorMod(time + (Mth.getSeed(pos) >> 16) % ROUND, ROUND) + partialTick;
    }

    /** How far up its open end is now, in degrees. */
    public float tilt(float partialTick) {
        if (level == null || !getBlockState().getValue(BambooFountainBlock.RUNNING)) {
            return UP;
        }
        float at = when(getBlockPos(), level.getGameTime(), partialTick);
        if (at < TIPS) {
            // Heavier and heavier, it gives a little.
            return UP - 3.0F * (at / TIPS) * (at / TIPS);
        }
        if (at < DOWN) {
            float part = (at - TIPS) / (DOWN - TIPS);
            return Mth.lerp(part * part, UP - 3.0F, LOW);
        }
        if (at < BACK) {
            return LOW;
        }
        if (at < KNOCK) {
            float part = (at - BACK) / (KNOCK - BACK);
            return Mth.lerp(part * part, LOW, UP);
        }
        // It bounces off its stone once.
        float since = at - KNOCK;
        return since < 6.0F ? UP - 4.0F * Mth.sin(since / 6.0F * Mth.PI) : UP;
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, BambooFountainBlockEntity fountain) {
        if (!state.getValue(BambooFountainBlock.RUNNING)) {
            return;
        }
        int at = (int) when(pos, level.getGameTime(), 0.0F);
        Direction front = state.getValue(HorizontalDirectionalBlock.FACING);
        Vec3 middle = Vec3.atBottomCenterOf(pos);
        if (at == DOWN) {
            level.playLocalSound(pos, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.12F, 1.7F, false);
        } else if (at == KNOCK) {
            level.playLocalSound(pos, SoundEvents.BAMBOO_WOOD_HIT, SoundSource.BLOCKS, 0.9F, 0.75F, false);
            level.playLocalSound(pos, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundSource.BLOCKS, 0.12F, 0.6F, false);
        }
        if (at >= DOWN - 2 && at < BACK - 3) {
            // Out of the tube into the bowl.
            Vec3 mouth = middle.add(front.getStepX() * 0.42, 0.3, front.getStepZ() * 0.42);
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.FALLING_WATER, mouth.x + (level.random.nextDouble() - 0.5) * 0.16, mouth.y, mouth.z + (level.random.nextDouble() - 0.5) * 0.16, 0.0, 0.0, 0.0);
            }
            level.addParticle(ParticleTypes.SPLASH, mouth.x, pos.getY() + 0.25, mouth.z, 0.0, 0.0, 0.0);
        } else if (at % 3 == 0 && at < TIPS) {
            level.addParticle(ParticleTypes.FALLING_WATER, middle.x + front.getStepX() * 0.16, pos.getY() + 0.86, middle.z + front.getStepZ() * 0.16, 0.0, 0.0, 0.0);
        }
    }
}
