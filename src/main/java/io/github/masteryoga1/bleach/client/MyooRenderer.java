package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Myoo;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Tenken's giant, an arm of it or the whole, a little of the world behind it showing through. */
public final class MyooRenderer extends EntityRenderer<Myoo> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/myoo.png");
    private static final ResourceLocation BARE = BleachMod.id("textures/entity/myoo_bare.png");
    /** How much larger than a man the one with the lone arm would be, and the whole one is; and its colour, not quite opaque. */
    private static final float ARM_SCALE = 3.2F, SCALE = 6.0F;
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
        float scale = giant.form() == Myoo.Form.ARM ? ARM_SCALE : SCALE;
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        // Its own wielder looks out from between its feet, and sees no more of it than what comes down before him.
        Minecraft minecraft = Minecraft.getInstance();
        boolean armsOnly = giant.owner() == minecraft.getCameraEntity()
                && minecraft.options.getCameraType() != CameraType.THIRD_PERSON_FRONT;
        model.setupAnim(giant, giant.blow(partialTick), (float) Math.hypot(giant.getX() - giant.xo, giant.getZ() - giant.zo),
                giant.tickCount + partialTick, armsOnly ? 1.0F : 0.0F, giant.getXRot());
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityTranslucentCull(getTextureLocation(giant))),
                packedLight, OverlayTexture.NO_OVERLAY, COLOUR);
        poseStack.popPose();
        drawn++;
        super.render(giant, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Myoo giant) {
        return giant.form() == Myoo.Form.BARE ? BARE : TEXTURE;
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }
}
