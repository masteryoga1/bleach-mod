package io.github.masteryoga1.bleach.block;

import com.mojang.serialization.MapCodec;
import io.github.masteryoga1.bleach.closet.Closet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A closet, two blocks high, a mirror on one of its doors: a hand on it opens the page where one's clothes are given their look ({@link Closet}). */
public final class ClosetBlock extends TallBlock {
    public static final MapCodec<ClosetBlock> CODEC = simpleCodec(ClosetBlock::new);

    public ClosetBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ClosetBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer soul) {
            level.playSound(null, pos, SoundEvents.CHERRY_WOOD_DOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.1F);
            Closet.open(soul, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.closet").withStyle(ChatFormatting.GRAY));
    }
}
