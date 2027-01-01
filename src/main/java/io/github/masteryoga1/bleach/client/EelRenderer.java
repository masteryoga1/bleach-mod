package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.RideEel;
import io.github.masteryoga1.bleach.ride.RideKind;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A dune eel: its head where it is, and the lengths of its body along the way it came, rising and diving behind its riders. A cloth lies over each length that is sat on. */
public final class EelRenderer extends EntityRenderer<RideBeast> {
    private static final ResourceLocation TEXTURE = RideRenderer.texture(RideKind.EEL);
    /** From the length that is this many before the last on it grows thinner; and the one with the bow. */
    private static final int THIN = 3, TIED = 4;

    private final EelModel model;
    private final ItemRenderer items;

    public EelRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new EelModel(context.bakeLayer(BleachModelLayers.EEL));
        items = context.getItemRenderer();
        shadowRadius = 0.8F;
    }

    @Override
    public void render(RideBeast beast, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        RideEel eel = (RideEel) beast;
        VertexConsumer skin = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Vec3 here = eel.getPosition(partialTick);
        float age = eel.tickCount + partialTick, moves = Math.min(1.0F, eel.walkAnimation.speed(partialTick)), bucks = eel.bucks() ? 1.0F : 0.0F;
        int overlay = LivingEntityRenderer.getOverlayCoords(eel, 0.0F), colour = 0xFF000000 | eel.cloth();
        model.move(eel, age, moves);
        for (int i = 0; i <= RideEel.LENGTHS; i++) {
            double back = i * RideEel.GAP;
            Vec3 ahead = eel.behind(Math.max(0.0, back - 0.6), partialTick), after = eel.behind(back + 0.6, partialTick);
            Vec3 at = i == 0 ? here : eel.behind(back, partialTick), along = ahead.subtract(after);
            float yaw = i == 0 || along.horizontalDistanceSqr() < 1.0E-4 ? eel.getViewYRot(partialTick)
                    : (float) (Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG) - 90.0F;
            // Behind its last seat it goes up and down, as one that swims at the top of the water.
            float loose = Mth.clamp((i - eel.kind().seats()) / 2.0F, 0.0F, 1.0F), phase = age * (0.05F + 0.30F * moves) - i * 0.95F;
            float wave = Mth.sin(phase) * loose * (0.05F + 0.28F * moves), slope = Mth.cos(phase) * loose * (3.0F + 17.0F * moves);
            float pitch = (float) (Mth.atan2(along.y, along.horizontalDistance()) * Mth.RAD_TO_DEG) + slope + bucks * Mth.sin(age * 0.8F - i) * 14.0F;
            float wind = Mth.sin(age * (0.05F + 0.25F * moves) - i * 0.9F) * 0.03F * i * (0.4F + moves);
            int left = RideEel.LENGTHS - i;
            float thick = left > THIN || left == 0 ? 1.0F : 0.66F + 0.34F * left / (THIN + 1.0F);
            ModelPart part = i == 0 ? model.head : left == 0 ? model.tail : model.length;
            poseStack.pushPose();
            poseStack.translate(at.x - here.x, (i == 0 ? 0.0 : (ahead.y + after.y) * 0.5 - here.y) + wave, at.z - here.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
            poseStack.translate(wind, 0.0F, 0.0F);
            poseStack.scale(-thick, -thick, 1.0F);
            poseStack.translate(0.0F, -1.501F, 0.0F);
            boolean sat = !eel.isWild() && i > 0 && i <= eel.kind().seats();
            model.ridge.visible = !sat;
            part.render(poseStack, skin, packedLight, overlay);
            if (sat) {
                model.cloth.render(poseStack, skin, packedLight, overlay, colour);
            } else if (!eel.isWild() && i == TIED) {
                model.bow.render(poseStack, skin, packedLight, overlay, colour);
            }
            poseStack.popPose();
        }
        if (eel.wants()) {
            SnackBubble.draw(entityRenderDispatcher, items, eel, eel.kind().snack(), eel.getBbHeight() + 0.75, 1.3F, partialTick, poseStack, buffer);
        }
        super.render(eel, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RideBeast eel) {
        return TEXTURE;
    }
}
