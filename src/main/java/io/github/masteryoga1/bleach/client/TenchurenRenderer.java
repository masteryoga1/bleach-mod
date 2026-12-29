package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Tenchuren;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The Tenchūren, drawn from outside alone, so that whoever rides in it sees the sky it flies through. */
public final class TenchurenRenderer extends EntityRenderer<Tenchuren> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/tenchuren.png");
    /** How many times one was drawn, for the smoke test. */
    static int drawn;

    private final TenchurenModel model;

    public TenchurenRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new TenchurenModel(context.bakeLayer(BleachModelLayers.TENCHUREN));
        shadowRadius = 0.9F;
    }

    @Override
    public void render(Tenchuren pillar, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        drawn++;
        super.render(pillar, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Tenchuren pillar) {
        return TEXTURE;
    }
}
