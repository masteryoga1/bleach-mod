package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.block.SquadFlagBlock;
import io.github.masteryoga1.bleach.item.SquadFlagItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.squad.FlagStyle;
import io.github.masteryoga1.bleach.squad.Squad;
import io.github.masteryoga1.bleach.squad.SquadMark;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** A squad's flag as an item, with the squad's own flag on it: still in the bag, and in the wind in a hand. */
final class SquadFlagItemRenderer extends BlockEntityWithoutLevelRenderer {
    private SquadFlagItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    static void register(IEventBus bus) {
        bus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private SquadFlagItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SquadFlagItemRenderer();
                }
                return renderer;
            }
        }, ModItems.SQUAD_FLAG.get(), ModItems.GIANT_SQUAD_FLAG.get()));
        NeoForge.EVENT_BUS.addListener(SquadFlagItemRenderer::onTooltip);
    }

    /** Whose squad's it is. */
    private static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof SquadFlagItem)) {
            return;
        }
        SquadMark mark = event.getItemStack().get(ModComponents.SQUAD);
        Squad squad = mark == null ? null : SquadBook.look(mark.owner());
        if (squad != null) {
            event.getToolTip().add(1, Component.literal(squad.look().name()).withStyle(ChatFormatting.GOLD));
            event.getToolTip().add(2, Component.translatable("screen.bleach.squad.by", squad.by()).withStyle(ChatFormatting.GRAY));
        } else {
            event.getToolTip().add(1, Component.translatable("tooltip.bleach.squad_flag").withStyle(ChatFormatting.GRAY));
        }
    }

    /** One that is nobody's yet shows the player's own, as it will be that once the player has it. */
    @Nullable
    private static Squad squad(ItemStack stack) {
        SquadMark mark = stack.get(ModComponents.SQUAD);
        Minecraft minecraft = Minecraft.getInstance();
        return mark != null ? SquadBook.look(mark.owner()) : minecraft.player != null ? SquadBook.flies(minecraft.player.getUUID()) : null;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean giant = stack.getItem() instanceof SquadFlagItem item && item.size() == SquadFlagBlock.Size.GIANT;
        boolean held = switch (context) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> true;
            default -> false;
        };
        Minecraft minecraft = Minecraft.getInstance();
        pose.pushPose();
        if (held) {
            // The hand is at the middle, a little above the pole's lower end.
            float time = minecraft.level == null ? 0.0F : minecraft.level.getGameTime() % 24000L + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
            HeldFlags.up(pose, context);
            pose.translate(0.5F, giant ? 0.0F : 0.1F, 0.5F);
            new FlagCloth(pose.last(), buffers, light, overlay).standing(squad(stack), giant ? 3.4F : 2.1F, giant ? 0.14F : 0.09F, giant ? 2.4F : 1.25F, time, giant);
        } else {
            pose.translate(giant ? 0.07F : 0.16F, 0.0F, 0.5F);
            Squad squad = squad(stack);
            // What is on its top is to be in the picture too.
            new FlagCloth(pose.last(), buffers, light, overlay).standing(squad, squad == null || squad.style().top() == FlagStyle.Top.BALL ? 1.0F : 0.88F, giant ? 0.09F : 0.06F, giant ? 0.9F : 0.72F, 0.0F, giant);
        }
        pose.popPose();
    }
}
