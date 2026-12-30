package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Myoo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Tenken's giant: an arm of it, a little of the world behind it showing through. */
public final class MyooRenderer extends EntityRenderer<Myoo> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/myoo.png");
    /** How much larger than a man it is, how far behind its wielder it would stand, and its colour, not quite opaque. */
    private static final float SCALE = 3.2F, BEHIND = 0.2F;
    private static final int COLOUR = 0xD8FFFFFF;
    private static int drawn;

    private final MyooModel model;

    public MyooRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new MyooModel(context.bakeLayer(BleachModelLayers.MYOO));
    }

    @Override
    public void render(Myoo giant, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, giant.yRotO, giant.getYRot())));
        poseStack.translate(0.0F, 0.0F, BEHIND);
        poseStack.scale(-SCALE, -SCALE, SCALE);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        model.setupAnim(giant, giant.blow(partialTick), 0.0F, giant.tickCount + partialTick, 0.0F, giant.getXRot());
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentCull(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, COLOUR);
        poseStack.popPose();
        drawn++;
        super.render(giant, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Myoo giant) {
        return TEXTURE;
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }
}
