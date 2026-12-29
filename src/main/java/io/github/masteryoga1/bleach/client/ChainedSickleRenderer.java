package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.ChainedSickle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Kazeshini's sickle in the air: the blade its wielder holds, spinning flat, and a chain to it from his hand. */
public final class ChainedSickleRenderer extends EntityRenderer<ChainedSickle> {
    /** The game's own dark metal, for links too small to need a picture. */
    private static final ResourceLocation IRON = ResourceLocation.withDefaultNamespace("textures/block/netherite_block.png");
    /** The blocks of chain to a link, how large the sickle is drawn, its turn in a tick, in degrees, and the links drawn at most. */
    private static final float LINK = 0.3F, SIZE = 1.5F, SPIN = 47.0F;
    private static final int LINKS = 90;
    /** How much of the chain next to his hand its own wielder does not see. */
    private static final double BARE = 1.5;
    private static int drawn;

    public ChainedSickleRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ChainedSickle sickle, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(sickle.owner() instanceof LivingEntity wielder)) {
            return;
        }
        drawn++;
        Vec3 line = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, wielder, partialTick, -0.6F)
                .subtract(sickle.getPosition(partialTick));
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && wielder == Minecraft.getInstance().getCameraEntity()) {
            line = line.scale(Math.max(0.0, 1.0 - BARE / Math.max(BARE, line.length()))); // His own last links fill his eyes.
        }
        poseStack.pushPose();
        chain(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(IRON)), packedLight, line);
        poseStack.mulPose(Axis.YP.rotationDegrees((sickle.tickCount + partialTick) * -SPIN));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(SIZE, SIZE, SIZE);
        Minecraft.getInstance().getItemRenderer().renderStatic(wielder.getMainHandItem(), ItemDisplayContext.FIXED, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, sickle.level(), sickle.getId());
        poseStack.popPose();
        super.render(sickle, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Links from the pose's origin along this line, each on its side to the last. */
    static void chain(PoseStack poseStack, VertexConsumer links, int light, Vec3 line) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(line.x, line.z)));
        poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(line.y, line.horizontalDistance())));
        for (int i = Math.min(LINKS, (int) (line.length() / LINK)); i > 0; i--) {
            poseStack.translate(0.0F, 0.0F, LINK);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
            ZabimaruLashRenderer.segment(links, poseStack.last(), light, 0.07F, 0.025F, 0.17F);
        }
        poseStack.popPose();
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(ChainedSickle sickle) {
        return IRON;
    }
}
