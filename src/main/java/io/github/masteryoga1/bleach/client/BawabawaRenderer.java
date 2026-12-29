package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Bawabawa;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Bawabawa: his head where he is, and the lengths of his body along the way it came, thinner toward the tail, winding a little. */
public final class BawabawaRenderer extends EntityRenderer<Bawabawa> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/bawabawa.png");
    /** From the length that is this many before the last on, he grows thinner. */
    private static final int THIN = 3;

    private final BawabawaModel model;

    public BawabawaRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new BawabawaModel(context.bakeLayer(BleachModelLayers.BAWABAWA));
        shadowRadius = 1.1F;
    }

    @Override
    public void render(Bawabawa eel, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        VertexConsumer skin = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Vec3 here = eel.getPosition(partialTick);
        float age = eel.tickCount + partialTick, moves = Math.min(1.0F, eel.walkAnimation.speed(partialTick));
        for (int i = 0; i <= Bawabawa.LENGTHS; i++) {
            double back = i * Bawabawa.GAP;
            Vec3 ahead = eel.behind(Math.max(0.0, back - 0.8), partialTick), after = eel.behind(back + 0.8, partialTick);
            Vec3 at = i == 0 ? here : eel.behind(back, partialTick), along = ahead.subtract(after);
            float yaw = i == 0 || along.horizontalDistanceSqr() < 1.0E-4 ? eel.getViewYRot(partialTick)
                    : (float) (Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG) - 90.0F;
            float pitch = (float) (Mth.atan2(along.y, along.horizontalDistance()) * Mth.RAD_TO_DEG);
            // He winds from side to side, the more the nearer the tail.
            float wind = Mth.sin(age * (0.05F + 0.25F * moves) - i * 0.9F) * 0.03F * i * (0.4F + moves);
            int left = Bawabawa.LENGTHS - i;
            float thick = left > THIN || left == 0 ? 1.0F : 0.55F + 0.45F * left / (THIN + 1.0F);
            ModelPart part = i == 0 ? model.head : left == 0 ? model.tail : model.length;
            poseStack.pushPose();
            poseStack.translate(at.x - here.x, (ahead.y + after.y) * 0.5 - here.y, at.z - here.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
            poseStack.translate(wind, 0.0F, 0.0F);
            poseStack.scale(-thick, -thick, 1.0F);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            part.render(poseStack, skin, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        super.render(eel, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Bawabawa eel) {
        return TEXTURE;
    }
}
