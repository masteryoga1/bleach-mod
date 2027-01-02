package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.entity.Sled;
import io.github.masteryoga1.bleach.entity.SnowHill;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** A {@link Sled} under the arm, in the colour it has been painted. */
public final class SledItem extends Item {
    public SledItem() {
        super(new Properties().stacksTo(1));
    }

    /** The colour of this one. */
    public static DyeColor paint(ItemStack stack) {
        return stack.getOrDefault(DataComponents.BASE_COLOR, DyeColor.RED);
    }

    /** On the hill by the river, which is no block. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Vec3 at = onTheHill(player);
        return at == null ? InteractionResultHolder.pass(stack) : put(level, at, player.getYRot(), stack) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide) : InteractionResultHolder.fail(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Direction face = context.getClickedFace();
        Vec3 at = face == Direction.UP ? context.getClickLocation() : Vec3.atBottomCenterOf(context.getClickedPos().relative(face));
        Vec3 hill = context.getPlayer() == null ? null : onTheHill(context.getPlayer());
        if (hill != null) {
            Vec3 eye = context.getPlayer().getEyePosition();
            at = eye.distanceToSqr(hill) < eye.distanceToSqr(context.getClickLocation()) ? hill : at;
        }
        return (face != Direction.DOWN || at == hill) && put(level, at, context.getRotation(), context.getItemInHand()) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.FAIL;
    }

    /** What of the hill's snow this one looks at, if it is within reach. */
    @Nullable
    private static Vec3 onTheHill(Player player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        for (double far = 0.3; far < player.blockInteractionRange(); far += 0.1) {
            Vec3 at = eye.add(look.scale(far));
            double floor = SnowHill.floor(player.level(), at.x, at.z);
            if (at.y <= floor) {
                // From the side one looks at its wall, and its top is out of reach.
                return floor - at.y < 0.4 ? new Vec3(at.x, floor, at.z) : null;
            }
        }
        return null;
    }

    private static boolean put(Level level, Vec3 at, float yaw, ItemStack stack) {
        Sled sled = Sled.of(level, at, yaw, paint(stack));
        if (!level.noCollision(sled, sled.getBoundingBox().deflate(0.05).move(0.0, 0.06, 0.0))) {
            return false;
        }
        if (!level.isClientSide) {
            sled.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
            level.addFreshEntity(sled);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.8F, 1.1F);
            stack.shrink(1);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.sled").withStyle(ChatFormatting.GRAY));
    }
}
