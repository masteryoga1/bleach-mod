package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.camera.PrintPage;
import io.github.masteryoga1.bleach.camera.Prints;
import io.github.masteryoga1.bleach.entity.WallPicture;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** A picture on paper ({@link Print}): used on a wall it hangs there ({@link WallPicture}), used elsewhere it shows itself large. */
public class PictureItem extends Item {
    public PictureItem() {
        super(new Properties().stacksTo(16));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Direction face = context.getClickedFace();
        ItemStack stack = context.getItemInHand();
        if (Print.of(stack) == null || face.getAxis().isVertical()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(face);
        Player player = context.getPlayer();
        if (player != null && !player.mayUseItemAt(at, face, stack)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            WallPicture picture = WallPicture.hang(level, at, face, stack);
            if (picture == null) {
                if (player != null) {
                    player.displayClientMessage(Component.translatable("message.bleach.picture.no_room"), true);
                }
                return InteractionResult.CONSUME;
            }
            picture.playPlacementSound();
            level.gameEvent(player, GameEvent.ENTITY_PLACE, picture.position());
            level.addFreshEntity(picture);
            stack.consume(1, player);
            if (player instanceof ServerPlayer owner) {
                Milestones.grant(owner, Milestones.PICTURE_WALL);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (Print.of(held) == null) {
            return InteractionResultHolder.pass(held);
        }
        if (player instanceof ServerPlayer looker) {
            Prints.show(looker, PrintPage.IN_HAND);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        Print print = Print.of(stack);
        return print == null ? super.getName(stack) : print.photo().title();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Print print = Print.of(stack);
        if (print != null) {
            tooltip.add(print.photo().line().copy().withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.bleach.picture").withStyle(ChatFormatting.DARK_AQUA));
            tooltip.add(Component.translatable("tooltip.bleach.picture.look").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
