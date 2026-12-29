package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.BleachMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** A black chain of Hell drawn straight from one place to another: links face on and edge on, along two crossed strips. */
final class HellChain {
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(BleachMod.id("textures/entity/hell_chain.png"));
    /** Half a strip's width, and the length of chain one height of the texture shows, in blocks. */
    private static final float HALF = 0.13F;
    private static final float LENGTH = 0.9F;

    private HellChain() {
    }

    /** Draws it between these places of the pose's space. */
    static void draw(PoseStack poseStack, MultiBufferSource buffer, Vec3 from, Vec3 to, int packedLight) {
        Vec3 way = to.subtract(from);
        if (way.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 along = way.normalize();
        Vec3 across = along.cross(Math.abs(along.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 over = across.cross(along);
        VertexConsumer vertices = buffer.getBuffer(TYPE);
        float v = (float) way.length() / LENGTH;
        // Turned an eighth, so that neither strip lies flat to one who stands level with it.
        strip(poseStack.last(), vertices, from, to, across.add(over).normalize().scale(HALF), over, 0.0F, v, packedLight);
        strip(poseStack.last(), vertices, from, to, across.subtract(over).normalize().scale(HALF), over, 0.5F, v, packedLight);
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer vertices, Vec3 from, Vec3 to, Vec3 side, Vec3 normal,
                              float u, float v, int packedLight) {
        vertex(pose, vertices, from.subtract(side), normal, u, 0.0F, packedLight);
        vertex(pose, vertices, from.add(side), normal, u + 0.5F, 0.0F, packedLight);
        vertex(pose, vertices, to.add(side), normal, u + 0.5F, v, packedLight);
        vertex(pose, vertices, to.subtract(side), normal, u, v, packedLight);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer vertices, Vec3 at, Vec3 normal, float u, float v,
                               int packedLight) {
        vertices.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
