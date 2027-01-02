package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.camera.PictureFrame;
import io.github.masteryoga1.bleach.camera.Print;
import io.github.masteryoga1.bleach.entity.WallPicture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A picture on a wall ({@link FramedPicture}), lit at each of its corners by what light there is; who looks at one that has a name reads it. */
public final class WallPictureRenderer extends EntityRenderer<WallPicture> {
    public WallPictureRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** How broad the frame of one of this size is. */
    private static float border(int size) {
        return 0.0375F + 0.03125F * size;
    }

    @Override
    public void render(WallPicture hung, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        Print print = hung.print();
        if (print != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-hung.getYRot()));
            // A hair off the wall, so that its back is not in it.
            pose.translate(0.0F, 0.0F, 0.002F - WallPicture.DEPTH / 2.0F);
            float wide = hung.wide(), high = hung.high();
            Direction right = hung.getDirection().getCounterClockWise();
            int[] light = new int[4];
            for (int corner = 0; corner < 4; corner++) {
                double x = (corner == 1 || corner == 2 ? 0.5 : -0.5) * (wide - 0.5), y = (corner < 2 ? -0.5 : 0.5) * (high - 0.5);
                light[corner] = LevelRenderer.getLightColor(hung.level(), BlockPos.containing(hung.getX() + right.getStepX() * x, hung.getY() + y, hung.getZ() + right.getStepZ() * x));
            }
            FramedPicture.draw(pose, buffers, print, wide, high, border(hung.size()), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(hung, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    protected boolean shouldShowName(WallPicture hung) {
        return Minecraft.renderNames() && entityRenderDispatcher.crosshairPickEntity == hung && hung.print() != null && !hung.print().photo().name().isEmpty();
    }

    /** Above its frame, however high that is. */
    @Override
    protected void renderNameTag(WallPicture hung, Component name, PoseStack pose, MultiBufferSource buffers, int packedLight, float partialTick) {
        pose.pushPose();
        pose.translate(hung.getDirection().getStepX() * 0.2F, hung.high() / 2.0F - 0.75F, hung.getDirection().getStepZ() * 0.2F);
        super.renderNameTag(hung, name, pose, buffers, packedLight, partialTick);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(WallPicture hung) {
        return FramedPicture.frame(hung.print() == null ? PictureFrame.PAPER : hung.print().frame());
    }
}
