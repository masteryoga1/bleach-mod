package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.BurntDead;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** One of the burnt dead: the game's own wither skeleton, its arms out before it, coming up out of the ground. */
public final class BurntDeadRenderer extends EntityRenderer<BurntDead> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");
    /** How deep it begins, how far its legs swing, and how much of a swing a block is. */
    private static final float DEEP = 2.0F, STRIDE = 0.9F, STEPS = 2.4F;

    private final ModelPart bones, rightArm, leftArm, rightLeg, leftLeg;

    public BurntDeadRenderer(EntityRendererProvider.Context context) {
        super(context);
        bones = context.bakeLayer(ModelLayers.WITHER_SKELETON);
        rightArm = bones.getChild("right_arm");
        leftArm = bones.getChild("left_arm");
        rightLeg = bones.getChild("right_leg");
        leftLeg = bones.getChild("left_leg");
        shadowRadius = 0.5F;
    }

    @Override
    public void render(BurntDead dead, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, DEEP * (dead.risen(partialTick) - 1.0F), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, dead.yRotO, dead.getYRot())));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        float step = Mth.cos(dead.gone(partialTick) * STEPS) * STRIDE, sway = Mth.sin((dead.tickCount + partialTick) * 0.15F) * 0.1F;
        rightLeg.xRot = step;
        leftLeg.xRot = -step;
        rightArm.xRot = -Mth.HALF_PI + sway;
        leftArm.xRot = -Mth.HALF_PI - sway;
        bones.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(dead, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BurntDead dead) {
        return TEXTURE;
    }
}
