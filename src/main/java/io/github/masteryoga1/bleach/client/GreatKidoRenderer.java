package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.GreatKido;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What a great Kidō raises, drawn by its kind. The unaware never see it, as with every spirit (see {@code mixin.client}). */
public final class GreatKidoRenderer extends EntityRenderer<GreatKido> {
    /** An iron pillar on the left half of the sheet, 16 by 64, and the chain between two on the right, 16 by 8. */
    private static final ResourceLocation PILLAR = BleachMod.id("textures/entity/kido_pillar.png");
    private static final float PILLAR_HALF = 0.3F, DROP = 16.0F, LEAN = 7.0F, CHAIN_HALF = 0.11F;
    private static int drawn;

    public GreatKidoRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(GreatKido work, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        switch (work.kind()) {
            case PILLARS -> pillars(work, partialTick, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(PILLAR)), packedLight);
        }
        drawn++;
        super.render(work, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Each falls out of the sky in its turn, faster and faster, and leans in; the chains are there once all stand. */
    private static void pillars(GreatKido work, float partialTick, PoseStack poseStack, VertexConsumer out, int light) {
        float age = work.age(partialTick), size = work.size(), height = work.height();
        float sunk = height * (1.0F - Mth.clamp(work.left(partialTick) / GreatKido.SINK_TICKS, 0.0F, 1.0F));
        for (int i = 0; i < GreatKido.PILLARS; i++) {
            float fallen = Mth.clamp((age - i * GreatKido.STAGGER_TICKS) / GreatKido.FALL_TICKS, 0.0F, 1.0F);
            if (fallen <= 0.0F) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(0.0F, DROP * (1.0F - fallen * fallen) - sunk, 0.0F);
            // Out along local x, so that x reaches it and it leans back over the middle.
            poseStack.mulPose(Axis.YP.rotation((float) -work.angleOf(i)));
            poseStack.translate(size + PILLAR_HALF, 0.0F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(LEAN));
            box(out, poseStack.last(), -PILLAR_HALF, -0.6F, -PILLAR_HALF, PILLAR_HALF, height, PILLAR_HALF, 0.0F, 0.0F, 0.5F, 1.0F, light, -1);
            poseStack.popPose();
        }
        if (age < GreatKido.FALL_TICKS + GreatKido.PILLARS * GreatKido.STAGGER_TICKS) {
            return;
        }
        for (float up : new float[] {0.35F, 0.75F}) {
            // As far in as the lean has brought them at that height.
            float in = size + PILLAR_HALF - height * up * Mth.sin(LEAN * Mth.DEG_TO_RAD);
            float half = in * Mth.sin(Mth.PI / GreatKido.PILLARS), mid = in * Mth.cos(Mth.PI / GreatKido.PILLARS);
            for (int i = 0; i < GreatKido.PILLARS; i++) {
                poseStack.pushPose();
                poseStack.translate(0.0F, height * up - sunk, 0.0F);
                poseStack.mulPose(Axis.YP.rotation((float) (-work.angleOf(i) - Math.PI / GreatKido.PILLARS)));
                poseStack.translate(mid, 0.0F, 0.0F);
                PoseStack.Pose pose = poseStack.last();
                float long0 = half * 4.0F;
                corner(out, pose, 0.0F, -CHAIN_HALF, -half, 0.5F, 0.125F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, -CHAIN_HALF, half, 0.5F + 0.5F * Math.min(1.0F, long0 / 4.0F), 0.125F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, CHAIN_HALF, half, 0.5F + 0.5F * Math.min(1.0F, long0 / 4.0F), 0.0F, light, -1, Direction.EAST);
                corner(out, pose, 0.0F, CHAIN_HALF, -half, 0.5F, 0.0F, light, -1, Direction.EAST);
                poseStack.popPose();
            }
        }
    }

    /**
     * A box with this piece of the sheet on each side, upright, and its top row on both ends; in a colour as ARGB, -1 for the
     * sheet's own.
     */
    static void box(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float u0,
                    float v0, float u1, float v1, int light, int colour) {
        float[][] round = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        Direction[] faces = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int side = 0; side < 4; side++) {
            float[] from = round[side], to = round[(side + 1) % 4];
            corner(out, pose, from[0], y0, from[1], u0, v1, light, colour, faces[side]);
            corner(out, pose, to[0], y0, to[1], u1, v1, light, colour, faces[side]);
            corner(out, pose, to[0], y1, to[1], u1, v0, light, colour, faces[side]);
            corner(out, pose, from[0], y1, from[1], u0, v0, light, colour, faces[side]);
        }
        float end = v0 + (v1 - v0) * 0.0625F;
        for (Direction face : new Direction[] {Direction.DOWN, Direction.UP}) {
            float y = face == Direction.UP ? y1 : y0;
            for (int i = 0; i < 4; i++) {
                corner(out, pose, round[i][0], y, round[i][1], i == 1 || i == 2 ? u1 : u0, i < 2 ? v0 : end, light, colour, face);
            }
        }
    }

    static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, int colour,
                       Direction face) {
        out.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(GreatKido work) {
        return PILLAR;
    }
}
