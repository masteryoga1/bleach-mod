package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Maw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Draws a {@link Maw}: two jaws full of teeth at the end of a neck of drawn-out skin that runs back to its owner's mouth. */
public final class MawRenderer extends EntityRenderer<Maw> {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/maw_skin.png"),
            GUM = BleachMod.id("textures/entity/maw_gum.png"), TOOTH = BleachMod.id("textures/entity/maw_tooth.png");
    /** Half of a jaw's width, height and length, for a maw one block wide, and how far each opens in degrees. */
    private static final float WIDE = 0.5F, THICK = 0.12F, LONG = 0.42F, OPENS = 38.0F;
    /** Teeth along the front of a jaw, and along each side. */
    private static final int FRONT = 5, SIDE = 4;
    /** How long a piece of the neck is, how thick it is at the jaws, and how thin at the mouth. */
    private static final float PIECE = 0.5F, THROAT = 0.24F, LIPS = 0.07F;

    public MawRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Maw maw, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        Entity owner = maw.owner();
        if (owner == null) {
            return;
        }
        Vec3 at = maw.getPosition(partialTick);
        boolean own = owner == Minecraft.getInstance().player && entityRenderDispatcher.options.getCameraType().isFirstPerson();
        // From below his own view, or it would fill it.
        Vec3 mouth = owner.getEyePosition(partialTick).add(0.0, own ? -0.55 : -0.22, 0.0).add(owner.getViewVector(partialTick).scale(own ? 0.5 : 0.28));
        Vec3 back = mouth.subtract(at);
        float length = (float) back.length(), size = maw.size();
        if (own && length < size * 1.5F) {
            // He would look into his own mouth.
            return;
        }
        poseStack.pushPose();
        if (length > 0.05F) {
            // Local +z runs from the jaws back to the mouth.
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(back.x, back.z)));
            poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(back.y, back.horizontalDistance())));
        }
        VertexConsumer skin = buffer.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        for (float z = LONG * size; z < length; z += PIECE) {
            float thick = Mth.lerp(z / Math.max(length, 0.01F), THROAT * size, LIPS), half = Math.min(PIECE, length - z) / 2.0F;
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, z + half);
            ZabimaruLashRenderer.segment(skin, poseStack.last(), packedLight, thick, thick * 0.8F, half);
            poseStack.popPose();
        }
        float open = maw.isShut() ? 4.0F : OPENS;
        jaw(maw, poseStack, buffer, packedLight, open, 1.0F);
        jaw(maw, poseStack, buffer, packedLight, -open, -1.0F);
        poseStack.popPose();
        super.render(maw, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** The upper jaw, {@code side} 1, or the lower one, -1, turned so far about the hinge at its back. */
    private static void jaw(Maw maw, PoseStack poseStack, MultiBufferSource buffer, int light, float turned, float side) {
        poseStack.pushPose();
        poseStack.scale(maw.size(), maw.size(), maw.size());
        poseStack.translate(0.0F, 0.0F, LONG);
        poseStack.mulPose(Axis.XP.rotationDegrees(turned));
        poseStack.translate(0.0F, side * THICK, -LONG);
        ZabimaruLashRenderer.segment(buffer.getBuffer(RenderType.entityCutoutNoCull(SKIN)), poseStack.last(), light, WIDE, THICK, LONG);
        poseStack.pushPose();
        poseStack.translate(0.0F, -side * THICK, 0.0F);
        ZabimaruLashRenderer.segment(buffer.getBuffer(RenderType.entityCutoutNoCull(GUM)), poseStack.last(), light, WIDE * 0.93F, 0.03F, LONG * 0.93F);
        poseStack.popPose();
        VertexConsumer teeth = buffer.getBuffer(RenderType.entityCutoutNoCull(TOOTH));
        for (int i = 0; i < FRONT; i++) {
            tooth(poseStack, teeth, light, (i + 0.5F) / FRONT * 2.0F * WIDE - WIDE, side, -LONG * 0.9F);
        }
        for (int i = 1; i < SIDE; i++) {
            float z = -LONG * 0.9F + i * 2.0F * LONG / SIDE;
            tooth(poseStack, teeth, light, -WIDE * 0.88F, side, z);
            tooth(poseStack, teeth, light, WIDE * 0.88F, side, z);
        }
        poseStack.popPose();
    }

    private static void tooth(PoseStack poseStack, VertexConsumer teeth, int light, float x, float side, float z) {
        poseStack.pushPose();
        poseStack.translate(x, -side * (THICK + 0.08F), z);
        ZabimaruLashRenderer.segment(teeth, poseStack.last(), light, 0.065F, 0.075F, 0.05F);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Maw maw) {
        return SKIN;
    }
}
