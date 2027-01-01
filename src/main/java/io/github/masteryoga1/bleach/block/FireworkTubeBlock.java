package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.festival.Firework;
import io.github.masteryoga1.bleach.festival.Fireworks;
import io.github.masteryoga1.bleach.item.FireworkShellItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tubes of bamboo that send a festival's rockets up: one put in is lit at once, and goes up after a moment. It needs the open sky
 * over it. Nothing it does harms anything.
 */
public final class FireworkTubeBlock extends Block {
    public static final MapCodec<FireworkTubeBlock> CODEC = simpleCodec(FireworkTubeBlock::new);
    /** Which rocket is in it: 0 for none, else one more than its {@link Firework}'s place. */
    public static final IntegerProperty ROCKET = IntegerProperty.create("rocket", 0, Firework.values().length);
    private static final VoxelShape SHAPE = box(3.0, 0.0, 3.0, 13.0, 15.0, 13.0);
    /** Ticks from the lighting to its going up. */
    public static final int FUSE = 25;

    public FireworkTubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ROCKET, 0));
    }

    @Override
    protected MapCodec<FireworkTubeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROCKET);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof FireworkShellItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer lighter && state.getValue(ROCKET) == 0) {
            if (!Fireworks.open(lighter.serverLevel(), pos)) {
                lighter.displayClientMessage(Component.translatable("message.bleach.festival.no_sky").withStyle(ChatFormatting.RED), true);
                return ItemInteractionResult.CONSUME;
            }
            level.setBlockAndUpdate(pos, state.setValue(ROCKET, FireworkShellItem.kind(stack).ordinal() + 1));
            level.scheduleTick(pos, this, FUSE);
            level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 0.7F, 1.5F);
            stack.consume(1, player);
            Milestones.grant(lighter, Milestones.FIREWORK);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int rocket = state.getValue(ROCKET);
        if (rocket > 0) {
            level.setBlockAndUpdate(pos, state.setValue(ROCKET, 0));
            // A roof put over it in the meantime only holds it back.
            if (Fireworks.open(level, pos)) {
                Vec3 mouth = new Vec3(pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5);
                Fireworks.launch(level, mouth, Firework.of(rocket - 1));
                level.sendParticles(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 8, 0.1, 0.1, 0.1, 0.02);
            } else {
                popResource(level, pos, FireworkShellItem.of(Firework.of(rocket - 1), 1));
            }
        }
    }

    /** One that is broken with its rocket in it gives that back. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && state.getValue(ROCKET) > 0) {
            popResource(level, pos, FireworkShellItem.of(Firework.of(state.getValue(ROCKET) - 1), 1));
        }
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ROCKET) > 0) {
            for (int i = 0; i < 3; i++) {
                level.addParticle(random.nextBoolean() ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.0,
                        pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, 0.03, 0.0);
            }
        }
    }
}
