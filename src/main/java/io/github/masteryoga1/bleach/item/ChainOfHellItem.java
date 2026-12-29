package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.entity.HellHook;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.registry.ModSounds;
import io.github.masteryoga1.bleach.soul.BakudoEffect;
import io.github.masteryoga1.bleach.soul.Negacion;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SpiritSenses;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Chain of Hell, forged of the links sinners leave: thrown, its hook drags a light foe in, or its thrower to ground or to
 * a heavy foe ({@link HellHook}). Used again while it is out, it lets go. It answers only those who see spirits.
 */
public final class ChainOfHellItem extends Item {
    /** Ticks from a throw to when it can be let go by a second use, and from letting go to the next throw. */
    public static final int THROW_TICKS = 8, REST_TICKS = 20;

    public ChainOfHellItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        HellHook out = HellHook.of(player);
        if (out != null) {
            out.letGo();
            return InteractionResultHolder.success(stack);
        }
        if (!SoulLogic.seesSpirits(player)) {
            player.displayClientMessage(Component.translatable("message.bleach.chain_of_hell.unaware")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (BakudoEffect.bound(player) || Negacion.held(player)) {
            return InteractionResultHolder.fail(stack);
        }
        HellHook.launch(server, player);
        SpiritSenses.play(player, ModSounds.CHAIN_OF_HELL_THROW.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        player.getCooldowns().addCooldown(this, THROW_TICKS);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ModItems.HELL_LINK.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 10;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.chain_of_hell").withStyle(ChatFormatting.GRAY));
    }
}
