package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.DeathTroupe;
import io.github.masteryoga1.bleach.entity.DeathTroupe.Program;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Kinshara Butōdan: twelve dancers wound of golden rope, petals where a face would be and nothing where a heart would, and two
 * great hands above their wielder that conduct them, one with a baton. For Sea Drift there is a whirlpool between them.
 */
public final class DeathTroupeRenderer extends EntityRenderer<DeathTroupe> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/golden_whip.png");
    private static final ResourceLocation SEA = BleachMod.id("textures/entity/sea_drift.png");
    /** The whirlpool's sides, how high it goes, and how wide it is below and above. */
    private static final int SIDES = 24;
    private static final float HIGH = 3.2F, LOW_WIDE = 1.0F, HIGH_WIDE = 4.4F;
    private static int drawn;

    public DeathTroupeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(DeathTroupe troupe, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        if (!(troupe.owner() instanceof LivingEntity wielder)) {
            return;
        }
        drawn++;
        Vec3 here = troupe.getPosition(partialTick);
        float age = troupe.tickCount + partialTick;
        for (int i = 0; i < DeathTroupe.DANCERS; i++) {
            Vec3 at = troupe.dancer(i, partialTick);
            if (at == null) {
                continue;
            }
            Vec3 off = at.subtract(here), to = troupe.facing(i, at).subtract(at);
            poseStack.pushPose();
            poseStack.translate(off.x, off.y, off.z);
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(to.x, to.z)));
            dancer(poseStack, buffer, age * (troupe.program() == Program.REST ? 0.12F : 0.45F) + i * 1.3F,
                    troupe.program() == Program.FIRE);
            poseStack.popPose();
        }
        Vec3 his = wielder.getPosition(partialTick).subtract(here);
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(his.x, his.y, his.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-troupe.yaw()));
            hand(poseStack, buffer, side, age * (troupe.program() == Program.REST ? 0.1F : 0.3F));
            poseStack.popPose();
        }
        if (troupe.program() == Program.SEA) {
            Vec3 sea = troupe.place().subtract(here);
            poseStack.pushPose();
            poseStack.translate(sea.x, sea.y + 0.05, sea.z);
            whirl(poseStack, buffer.getBuffer(RenderType.entityTranslucent(SEA)), age, Mth.clamp((troupe.since() + partialTick) / 12.0F, 0.0F, 1.0F));
            poseStack.popPose();
        }
        super.render(troupe, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** One dancer on the pose's origin, that looks towards positive Z: this far on in its dance, its hands before it or up. */
    private static void dancer(PoseStack poseStack, MultiBufferSource buffer, float dance, boolean gives) {
        VertexConsumer rope = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float sway = 0.12F * Mth.sin(dance), step = 0.16F * Mth.sin(dance * 2.0F);
        poseStack.translate(0.0F, 0.08F * Math.abs(Mth.sin(dance * 2.0F)), 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(sway * 0.5F));
        for (int side = -1; side <= 1; side += 2) {
            line(poseStack, rope, side * 0.16, 0.0, side * step, side * 0.09, 1.0, 0.0, 0.05F);          // a leg
            line(poseStack, rope, side * 0.09, 1.0, 0.0, side * 0.24, 1.35, 0.0, 0.045F);                // about the gap
            line(poseStack, rope, side * 0.24, 1.35, 0.0, side * 0.2, 1.75, 0.0, 0.045F);
            double lift = gives ? 0.05 : 0.35 * Mth.sin(dance + side), out = gives ? 0.28 : 0.55;
            line(poseStack, rope, side * 0.26, 1.75, 0.0, side * out, 1.6 + lift * 0.5, 0.2, 0.04F);       // an arm
            line(poseStack, rope, side * out, 1.6 + lift * 0.5, 0.2, side * (gives ? 0.12 : 0.62), 1.65 + lift, gives ? 0.6 : 0.4, 0.035F);
        }
        line(poseStack, rope, -0.12, 1.0, 0.0, 0.12, 1.0, 0.0, 0.05F);
        line(poseStack, rope, -0.28, 1.76, 0.0, 0.28, 1.76, 0.0, 0.05F);
        line(poseStack, rope, 0.0, 1.76, 0.0, 0.0, 2.02, 0.0, 0.04F);
        poseStack.pushPose();
        poseStack.translate(0.0F, 2.0F, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(35.0F));
        GoldenWhipRenderer.flower(poseStack, buffer, 0.0F, 0.15F);
        poseStack.popPose();
    }

    /** One of the great hands, on this side above the pose's origin, as it conducts; the right one has the baton. */
    private static void hand(PoseStack poseStack, MultiBufferSource buffer, int side, float beat) {
        VertexConsumer rope = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        poseStack.translate(-side * (1.9F + 0.35F * Mth.sin(beat)), 3.3F + 0.35F * Mth.cos(beat * 2.0F), 0.9F);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 14.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(22.0F + 12.0F * Mth.sin(beat * 2.0F)));
        poseStack.pushPose();
        ZabimaruLashRenderer.segment(rope, poseStack.last(), LightTexture.FULL_BRIGHT, 0.36F, 0.13F, 0.38F);
        poseStack.popPose();
        for (int i = 0; i < 4; i++) {
            double x = -0.27 + 0.18 * i, curl = side > 0 ? -0.34 : -0.1 - 0.05 * Mth.sin(beat * 2.0F + i);
            line(poseStack, rope, x, 0.0, 0.36, x, curl * 0.4, 0.72, 0.075F);
            line(poseStack, rope, x, curl * 0.4, 0.72, x, curl, side > 0 ? 0.62 : 0.98, 0.065F);
        }
        line(poseStack, rope, side * 0.34, -0.02, -0.1, side * 0.56, -0.16, 0.3, 0.085F);                // the thumb
        line(poseStack, rope, 0.0, 0.0, -0.36, 0.0, 0.1, -0.7, 0.16F);                                   // the wrist
        if (side > 0) {
            line(poseStack, rope, 0.2, -0.24, 0.3, 0.05, 0.3, 2.1, 0.035F);
        }
    }

    private static void line(PoseStack poseStack, VertexConsumer rope, double x, double y, double z, double tox, double toy, double toz,
                             float thick) {
        GoldenWhipRenderer.piece(poseStack, rope, LightTexture.FULL_BRIGHT, new Vec3(x, y, z), new Vec3(tox, toy, toz), thick);
    }

    /** Water that goes round and round, wider above, one funnel in another. */
    private static void whirl(PoseStack poseStack, VertexConsumer water, float age, float there) {
        for (int layer = 0; layer < 2; layer++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-age * (layer == 0 ? 14.0F : 22.0F)));
            PoseStack.Pose pose = poseStack.last();
            float whole = (layer == 0 ? 1.0F : 0.62F) * there;
            for (int i = 0; i < SIDES; i++) {
                float left = Mth.TWO_PI * i / SIDES, right = Mth.TWO_PI * (i + 1) / SIDES;
                float u = (i % 4) / 4.0F;
                drop(water, pose, LOW_WIDE * whole, 0.0F, left, u, 1.0F);
                drop(water, pose, LOW_WIDE * whole, 0.0F, right, u + 0.25F, 1.0F);
                drop(water, pose, HIGH_WIDE * whole, HIGH * there * (0.85F + 0.15F * Mth.sin(right * 3.0F)), right, u + 0.25F, 0.0F);
                drop(water, pose, HIGH_WIDE * whole, HIGH * there * (0.85F + 0.15F * Mth.sin(left * 3.0F)), left, u, 0.0F);
            }
            poseStack.popPose();
        }
    }

    private static void drop(VertexConsumer water, PoseStack.Pose pose, float wide, float high, float round, float u, float v) {
        water.addVertex(pose, wide * Mth.cos(round), high, wide * Mth.sin(round)).setColor(0xC8FFFFFF).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public boolean shouldRender(DeathTroupe troupe, Frustum frustum, double x, double y, double z) {
        return troupe.owner() == Minecraft.getInstance().getCameraEntity() || super.shouldRender(troupe, frustum, x, y, z);
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(DeathTroupe troupe) {
        return TEXTURE;
    }
}
