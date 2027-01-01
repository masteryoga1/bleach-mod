package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.block.BambooFountainBlock;
import io.github.masteryoga1.bleach.block.BambooFountainBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws the tube of a bamboo fountain, tipped as it is now. Its model is made by {@code tools/art/ornaments.py}, about the middle of the block. */
final class BambooFountainRenderer implements BlockEntityRenderer<BambooFountainBlockEntity> {
    private static final ModelResourceLocation TUBE = ModelResourceLocation.standalone(BleachMod.id("block/bamboo_fountain_tube"));
    /** Where the tube turns: this high, and this far behind the middle. */
    private static final float HIGH = 8.5F / 16.0F, BEHIND = 2.0F / 16.0F;
    private final BlockRenderDispatcher blocks;

    BambooFountainRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    static void onModels(ModelEvent.RegisterAdditional event) {
        event.register(TUBE);
    }

    @Override
    public void render(BambooFountainBlockEntity fountain, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5F, HIGH, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - fountain.getBlockState().getValue(BambooFountainBlock.FACING).toYRot()));
        pose.translate(0.0F, 0.0F, BEHIND);
        pose.mulPose(Axis.XP.rotationDegrees(fountain.tilt(partialTick)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, Minecraft.getInstance().getModelManager().getModel(TUBE), 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, null);
        pose.popPose();
    }
}
