package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Sled;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A sled out of boxes: two runners that bend up in front, boards in its colour, and a rope to hold. */
public final class SledRenderer extends EntityRenderer<Sled> {
    private static final ResourceLocation PLANKS = ResourceLocation.withDefaultNamespace("textures/block/spruce_planks.png"), PAINT = ResourceLocation.withDefaultNamespace("textures/block/white_concrete_powder.png");
    private static final int WHITE = 0xFFFFFFFF, DARK = 0xFFC8B8A8, ROPE = 0xFFB89868;
    /** How far its runners are from its middle. */
    private static final float WIDE = 0.34F;

    public SledRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.55F;
    }

    @Override
    public ResourceLocation getTextureLocation(Sled sled) {
        return PLANKS;
    }

    @Override
    public void render(Sled sled, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, sled.xRotO, sled.getXRot())));
        float hurt = sled.getHurtTime() - partialTick, harm = Math.max(0.0F, sled.getDamage() - partialTick);
        if (hurt > 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * harm / 10.0F * sled.getHurtDir()));
        }
        int paint = 0xFF000000 | sled.paint().getTextureDiffuseColor();
        VertexConsumer wood = buffer.getBuffer(RenderType.entityCutoutNoCull(PLANKS));
        for (int side = -1; side <= 1; side += 2) {
            float x = side * WIDE, thin = 0.035F;
            SnowmanRenderer.box(pose, wood, x - thin, 0.0F, -0.78F, x + thin, 0.07F, 0.58F, DARK, light);
            SnowmanRenderer.box(pose, wood, x - thin, 0.03F, 0.58F, x + thin, 0.11F, 0.7F, DARK, light);
            SnowmanRenderer.box(pose, wood, x - thin, 0.08F, 0.7F, x + thin, 0.2F, 0.79F, DARK, light);
            SnowmanRenderer.box(pose, wood, x - thin, 0.17F, 0.77F, x + thin, 0.36F, 0.84F, DARK, light);
            for (float z : new float[] {-0.6F, -0.05F, 0.45F}) {
                SnowmanRenderer.box(pose, wood, x - thin, 0.07F, z - 0.035F, x + thin, 0.2F, z + 0.035F, WHITE, light);
            }
        }
        for (float z : new float[] {-0.6F, -0.05F, 0.45F}) {
            SnowmanRenderer.box(pose, wood, -WIDE - 0.05F, 0.19F, z - 0.05F, WIDE + 0.05F, 0.235F, z + 0.05F, WHITE, light);
        }
        SnowmanRenderer.box(pose, wood, -WIDE - 0.06F, 0.3F, 0.775F, WIDE + 0.06F, 0.36F, 0.835F, WHITE, light);
        VertexConsumer painted = buffer.getBuffer(RenderType.entityCutoutNoCull(PAINT));
        for (int board = 0; board < 4; board++) {
            float x = -0.38F + board * 0.195F;
            boolean outer = board == 0 || board == 3;
            SnowmanRenderer.box(pose, painted, x, 0.235F, outer ? -0.8F : -0.86F, x + 0.175F, 0.28F, outer ? 0.58F : 0.64F, outer ? FestivalPropRenderer.shade(paint, 0.82F) : paint, light);
        }
        // The rope, from both ends of the bar to the hands.
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.3F, 0.35F, 0.8F);
            pose.mulPose(Axis.YP.rotationDegrees(side * 24.0F));
            pose.mulPose(Axis.XP.rotationDegrees(sled.isVehicle() ? 24.0F : -12.0F));
            SnowmanRenderer.box(pose, painted, -0.015F, -0.015F, -0.62F, 0.015F, 0.015F, 0.0F, ROPE, light);
            pose.popPose();
        }
        pose.popPose();
        super.render(sled, entityYaw, partialTick, pose, buffer, light);
    }
}
