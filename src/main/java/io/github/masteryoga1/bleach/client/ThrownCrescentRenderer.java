package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import io.github.masteryoga1.bleach.entity.ThrownCrescent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/**
 * Nnoitra's blade out on its chain: the very stack he holds, spinning flat, and links to it from his hand, which is drawn
 * empty the while. Nothing where the client does not know him, or once he has it back.
 */
public final class ThrownCrescentRenderer extends EntityRenderer<ThrownCrescent> {
    /** The game's own iron, for links too small to need a picture. */
    private static final ResourceLocation IRON = ResourceLocation.withDefaultNamespace("textures/block/iron_block.png");
    /** The blocks of chain to a link, how large the blade is drawn, as in his hand, and its turn in a tick, in degrees. */
    private static final float LINK = 0.3F, SIZE = 1.9F, SPIN = 50.0F;
    /** The id of the blade last drawn out, or -1, for the smoke test. */
    static int lastDrawn = -1;

    public ThrownCrescentRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ThrownCrescent crescent, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Nnoitra his = crescent.owner();
        if (his == null) {
            return;
        }
        float middle = crescent.getBbHeight() * 0.5F;
        Vec3 line = his.hand(his.getMainArm(), partialTick).subtract(crescent.getPosition(partialTick).add(0.0, middle, 0.0));
        poseStack.pushPose();
        poseStack.translate(0.0F, middle, 0.0F);
        poseStack.pushPose();
        // Local +z along the chain, from the blade to his hand, each link on its side to the last.
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(line.x, line.z)));
        poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(line.y, line.horizontalDistance())));
        VertexConsumer links = buffer.getBuffer(RenderType.entityCutoutNoCull(IRON));
        for (int i = (int) (line.length() / LINK); i > 0; i--) {
            poseStack.translate(0.0F, 0.0F, LINK);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            ZabimaruLashRenderer.segment(links, poseStack.last(), packedLight, 0.07F, 0.025F, 0.17F);
        }
        poseStack.popPose();
        poseStack.mulPose(Axis.YP.rotationDegrees((crescent.tickCount + partialTick) * SPIN));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(SIZE, SIZE, SIZE);
        Minecraft.getInstance().getItemRenderer().renderStatic(his.getMainHandItem(), ItemDisplayContext.FIXED, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, crescent.level(), crescent.getId());
        poseStack.popPose();
        lastDrawn = crescent.getId();
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownCrescent crescent) {
        return IRON;
    }
}
