package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.PackWolf;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A wolf of Starrk's pack: the game's own wolf in light, posed by hand, as the game's model takes only a living one. */
public final class PackWolfRenderer extends EntityRenderer<PackWolf> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/pack_wolf.png");
    /** How many times a still one has been drawn, for the smoke test. */
    static int drawn;

    private final ModelPart root;

    public PackWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(ModelLayers.WOLF);
    }

    /** Turned and stood on its feet as a mob's model is; its legs go as it does, or are flat out in a crouch or a spring. */
    @Override
    public void render(PackWolf wolf, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        boolean flat = wolf.state() == PackWolf.CROUCHES, springs = wolf.state() == PackWolf.SPRINGS;
        float out = flat ? 0.95F : springs ? 1.3F : 0.0F, stride = springs ? 0.0F : Mth.cos((wolf.tickCount + partialTick)
                * 1.2F) * (float) wolf.position().subtract(wolf.xo, wolf.yo, wolf.zo).horizontalDistance() * 3.0F;
        root.getChild("right_front_leg").xRot = stride - out;
        root.getChild("left_front_leg").xRot = -stride - out;
        root.getChild("right_hind_leg").xRot = out - stride;
        root.getChild("left_hind_leg").xRot = out + stride;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, wolf.yRotO, wolf.getYRot())));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, flat ? -1.28F : -1.501F, 0.0F);
        root.render(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        drawn += wolf.state() == PackWolf.STANDS ? 1 : 0;
    }

    @Override
    public ResourceLocation getTextureLocation(PackWolf wolf) {
        return TEXTURE;
    }
}
