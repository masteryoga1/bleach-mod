package io.github.masteryoga1.bleach.item;

import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.ShinigamiLogic;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulForm;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Substitute Shinigami's badge. Used, it knocks its holder's soul out of its body, which is left lying there; used again
 * out of the body, it tells where that lies. It cries out when a Garganta tears open near (see {@code GargantaEvents}).
 * The Thirteenth Division's officer gives it to a Substitute that has purified a few Hollows, or Kisuke Urahara on a server
 * that keeps no ranks and so no officers. Where the server keeps a Substitute's arts to soul form ({@link SoulForm#strict})
 * both give it, with no Hollow purified. In anyone else's hand it does nothing.
 */
public final class SubstituteBadgeItem extends Item {
    private static final int COOLDOWN_TICKS = 20;

    public SubstituteBadgeItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && SoulLogic.hasSoul(player)) {
            press(player, SoulLogic.get(player));
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    private static void press(Player player, SoulData data) {
        if (!ShinigamiLogic.isSubstitute(data)) {
            player.displayClientMessage(Component.translatable("message.bleach.substitute_badge.still")
                    .withStyle(ChatFormatting.GRAY), true);
        } else if (data.body().kind().isApart()) {
            player.displayClientMessage(SoulForm.screenLine(data, player.level().dimension()), true);
        } else {
            String refusal = SoulForm.leave(player, false);
            if (refusal != null) {
                SoulForm.refuse(player, refusal);
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.bleach.substitute_badge").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.bleach.substitute_badge.cry").withStyle(ChatFormatting.GRAY));
    }

    public static boolean carries(Player player) {
        return player.getInventory().contains(stack -> stack.is(ModItems.SUBSTITUTE_BADGE.get()));
    }

    /**
     * How many Hollows this soul has still to purify for its badge, or -1 for one that is given none. One whose arts are kept
     * to soul form needs it to purify any.
     */
    private static int toPurify(SoulData data) {
        return !BleachConfig.get(BleachConfig.SOUL_FORM_ENABLED) || !ShinigamiLogic.isSubstitute(data) ? -1
                : SoulForm.strict() ? 0 : Math.max(0, BleachConfig.get(BleachConfig.SOUL_FORM_BADGE_HOLLOWS) - data.hunt().purified());
    }

    /** What whoever gives the badge says of it to this soul, in his dialogue, or null to one that is given none. */
    @Nullable
    public static Component note(SoulData data) {
        int left = toPurify(data);
        return left < 0 ? null : left == 0 ? Component.translatable("screen.bleach.dialogue.substitute_badge")
                : Component.translatable("screen.bleach.dialogue.substitute_badge.wait", left);
    }

    /** Where a Substitute without its badge gets one, for the soul screen, or null for any other soul. */
    @Nullable
    public static Component whence(Player player, SoulData data) {
        return toPurify(data) < 0 || carries(player) ? null : Component.translatable(SoulForm.strict()
                ? "screen.bleach.soul.next.badge.strict" : Gotei.enabled() ? "screen.bleach.soul.next.badge" : "screen.bleach.soul.next.badge.shop");
    }

    /** Hands a Substitute that has earned its badge one, unless it carries one: into its inventory, or at its feet. */
    public static void giveIfEarned(ServerPlayer player) {
        if (toPurify(SoulLogic.get(player)) != 0 || carries(player)) {
            return;
        }
        ItemStack badge = new ItemStack(ModItems.SUBSTITUTE_BADGE.get());
        if (!player.getInventory().add(badge) && !badge.isEmpty()) {
            player.drop(badge, false);
        }
        player.sendSystemMessage(Component.translatable("message.bleach.substitute_badge.received")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        Milestones.grant(player, Milestones.SUBSTITUTE_BADGE);
    }
}
