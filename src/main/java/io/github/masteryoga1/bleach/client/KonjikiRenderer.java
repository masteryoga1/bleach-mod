package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Konjiki;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Konjiki Ashisogi Jizō, turned the way it crawls. The unaware never see it, as with every spirit. */
public final class KonjikiRenderer extends EntityRenderer<Konjiki> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/konjiki.png");
    private static final float SCALE = 2.0F;
    private static int drawn;

    private final KonjikiModel model;

    public KonjikiRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new KonjikiModel(context.bakeLayer(BleachModelLayers.KONJIKI));
        shadowRadius = 1.6F;
    }

    /** As a mob's model is drawn: turned to its yaw, flipped upright, and stood on its feet. */
    @Override
    public void render(Konjiki konjiki, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, konjiki.yRotO, konjiki.getYRot())));
        float scale = SCALE * konjiki.size(partialTick);
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        model.setupAnim(konjiki, konjiki.crawled(partialTick), 0.0F, konjiki.tickCount + partialTick, 0.0F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(model.renderType(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        drawn++;
        super.render(konjiki, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** In a passage too narrow for it it stands where its wielder does: nobody sees it from inside. */
    @Override
    public boolean shouldRender(Konjiki konjiki, Frustum frustum, double x, double y, double z) {
        return !konjiki.getBoundingBox().inflate(0.5).contains(x, y, z) && super.shouldRender(konjiki, frustum, x, y, z);
    }

    @Override
    public ResourceLocation getTextureLocation(Konjiki konjiki) {
        return TEXTURE;
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int drawnFrames() {
        return drawn;
    }
}
