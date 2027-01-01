package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.garden.Garden;
import io.github.masteryoga1.bleach.registry.ModComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A watering can. A click on water fills it, and for as long as the button is held it rains over the garden before the player
 * ({@link Garden#water}), until the can is empty.
 */
public final class WateringCanItem extends Item {
    /** So many times it splashes before it is empty, one splash in so many ticks: ten seconds in all. */
    public static final int FULL = 40;
    private static final int TICKS = 5;
    private static final int WATER = 0x5FB4E8;

    public WateringCanItem() {
        super(new Properties().stacksTo(1));
    }

    public static int water(ItemStack can) {
        return Mth.clamp(can.getOrDefault(ModComponents.WATER, 0), 0, FULL);
    }

    private static void fill(Level level, Player player, ItemStack can) {
        can.set(ModComponents.WATER, FULL);
        // A click that is a little long does not pour it out at once.
        player.getCooldowns().addCooldown(can.getItem(), 10);
        level.playSound(player, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.2F);
    }

    /** Out of a cauldron too. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        Player player = context.getPlayer();
        if (player == null || !state.is(Blocks.WATER_CAULDRON) || water(context.getItemInHand()) == FULL) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            LayeredCauldronBlock.lowerFillLevel(state, level, context.getClickedPos());
        }
        fill(level, player, context.getItemInHand());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack can = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (water(can) < FULL && hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).is(Blocks.WATER) && level.mayInteract(player, hit.getBlockPos())) {
            fill(level, player, can);
            return InteractionResultHolder.sidedSuccess(can, level.isClientSide);
        }
        if (water(can) == 0 && !player.hasInfiniteMaterials()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.bleach.garden.can_empty"), true);
            }
            return InteractionResultHolder.fail(can);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(can);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack can, int left) {
        if (!(level instanceof ServerLevel here) || !(user instanceof ServerPlayer player) || left % TICKS != 0) {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            int water = water(can);
            if (water == 0) {
                player.stopUsingItem();
                player.displayClientMessage(Component.translatable("message.bleach.garden.can_empty"), true);
                return;
            }
            can.set(ModComponents.WATER, water - 1);
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        Vec3 at = hit.getLocation();
        here.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 1.1, at.z, 12, 0.6, 0.1, 0.6, 0.0);
        here.playSound(null, at.x, at.y, at.z, SoundEvents.WEATHER_RAIN, SoundSource.PLAYERS, 0.25F, 1.4F + 0.2F * level.random.nextFloat());
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        here.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.05, at.z, 8, 0.7, 0.0, 0.7, 0.0);
        BlockPos pos = hit.getBlockPos();
        if (!level.getFluidState(pos).is(FluidTags.LAVA) && !level.dimensionType().ultraWarm()) {
            Garden.water(here, player, pos);
        }
    }

    @Override
    public int getUseDuration(ItemStack can, LivingEntity user) {
        return 72_000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack can) {
        return UseAnim.BRUSH;
    }

    /** The water going down in it is no other can. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, after);
    }

    @Override
    public boolean isBarVisible(ItemStack can) {
        return water(can) > 0;
    }

    @Override
    public int getBarWidth(ItemStack can) {
        return Math.max(1, Math.round(MAX_BAR_WIDTH * (float) water(can) / FULL));
    }

    @Override
    public int getBarColor(ItemStack can) {
        return WATER;
    }

    @Override
    public void appendHoverText(ItemStack can, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.bleach.watering_can.desc").withStyle(ChatFormatting.GRAY));
    }
}
