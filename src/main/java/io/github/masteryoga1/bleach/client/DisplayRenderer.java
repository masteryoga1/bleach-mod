package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.block.DisplayBlock;
import io.github.masteryoga1.bleach.block.DisplayBlock.Lie;
import io.github.masteryoga1.bleach.block.DisplayBlock.Spot;
import io.github.masteryoga1.bleach.block.DisplayBlockEntity;
import io.github.masteryoga1.bleach.block.FishTankBlock;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** Draws what is on a sword rack, a trophy shelf or a low table, as it is in the hand but smaller. */
public final class DisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity> {
    /** Half the thickness of a flat thing, in blocks. */
    private static final double HALF_THICK = 0.5 / 16.0;
    private final ItemRenderer items;

    public DisplayRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(DisplayBlockEntity shown, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (shown.getBlockState().getBlock() instanceof FishTankBlock) {
            TankFish.draw(shown, partialTick, pose, buffers, light);
            return;
        }
        List<Spot> spots = ((DisplayBlock) shown.getBlockState().getBlock()).spots();
        for (int i = 0; i < spots.size(); i++) {
            ItemStack stack = shown.items().get(i);
            if (stack.isEmpty()) {
                continue;
            }
            Spot spot = spots.get(i);
            BakedModel model = items.getModel(stack, shown.getLevel(), null, i);
            pose.pushPose();
            pose.translate(0.5, 0.0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - shown.getBlockState().getValue(DisplayBlock.FACING).toYRot()));
            pose.translate(spot.x() / 16.0 - 0.5, spot.y() / 16.0, spot.z() / 16.0 - 0.5);
            // A block shows its north side as its front; a flat picture is turned that way by "fixed", as is a shield, which only
            // "fixed" puts in the middle. A block that draws itself, such as a chest or a head, looks south.
            boolean block = model.isGui3d(), whole = block && (!model.isCustomRenderer() || stack.getItem() instanceof BlockItem), bed = stack.getItem() instanceof BedItem;
            // A bed is two blocks long, with its middle where a block begins.
            float size = bed ? spot.size() / 2.0F : spot.size();
            if (spot.lie() == Lie.BLADE) {
                pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            } else if (spot.lie() == Lie.FLAT && !block) {
                pose.translate(0.0, HALF_THICK * size, 0.0);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            } else {
                pose.translate(0.0, size / 2.0, 0.0);
            }
            if (whole && model.isCustomRenderer()) {
                pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
            pose.scale(size, size, size);
            if (bed) {
                pose.translate(0.0, 0.0, 0.5);
            }
            items.render(stack, whole ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED, false, pose, buffers, light, overlay, model);
            pose.popPose();
        }
    }

    /** A long blade reaches out of the rack's own block. */
    @Override
    public AABB getRenderBoundingBox(DisplayBlockEntity shown) {
        return new AABB(shown.getBlockPos()).inflate(0.5);
    }
}
