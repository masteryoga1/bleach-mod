package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Red light on the ground, which lies over every dune: it tells where something is about to strike. */
final class SandMarks {
    static final RenderType LIGHT = RenderType.entityTranslucentEmissive(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    private static final int RED = 0xFF3030, BRIGHT = 0xF000F0, ROUND = 32, STEPS = 4;
    private static final float OVER = 0.07F, PIECE = 1.0F;

    private SandMarks() {
    }

    /** It beats like a heart, about as strong as this. */
    static float beat(float time, float strong) {
        return strong * (0.8F + 0.2F * Mth.sin(time * 0.7F));
    }

    /** What lies between these two circles about a middle. The pose stands at {@code from}, as for an entity there. */
    static void ring(PoseStack pose, VertexConsumer buffer, Level level, Vec3 from, Vec3 middle, float inner, float outer, float strong) {
        int rings = Math.max(1, Mth.ceil((outer - inner) / PIECE / 1.5F));
        for (int ring = 0; ring < rings; ring++) {
            float near = Mth.lerp(ring / (float) rings, inner, outer), far = Mth.lerp((ring + 1) / (float) rings, inner, outer);
            for (int i = 0; i < ROUND; i++) {
                float one = i * Mth.TWO_PI / ROUND, two = (i + 1) * Mth.TWO_PI / ROUND;
                corner(pose, buffer, level, from, middle.x + Mth.cos(one) * near, middle.z + Mth.sin(one) * near, strong);
                corner(pose, buffer, level, from, middle.x + Mth.cos(two) * near, middle.z + Mth.sin(two) * near, strong);
                corner(pose, buffer, level, from, middle.x + Mth.cos(two) * far, middle.z + Mth.sin(two) * far, strong);
                corner(pose, buffer, level, from, middle.x + Mth.cos(one) * far, middle.z + Mth.sin(one) * far, strong);
            }
        }
    }

    /** A strip that begins there, goes so far that way, and reaches so far to either side. */
    static void strip(PoseStack pose, VertexConsumer buffer, Level level, Vec3 from, Vec3 begins, Vec3 way, float far, float half, float strong) {
        int pieces = Mth.ceil(far / PIECE);
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        for (int i = 0; i < pieces; i++) {
            double one = far * i / pieces, two = far * (i + 1) / pieces;
            for (int across = -2; across < 2; across++) {
                double left = half * across / 2.0, right = half * (across + 1) / 2.0;
                corner(pose, buffer, level, from, begins.x + way.x * one + side.x * left, begins.z + way.z * one + side.z * left, strong);
                corner(pose, buffer, level, from, begins.x + way.x * one + side.x * right, begins.z + way.z * one + side.z * right, strong);
                corner(pose, buffer, level, from, begins.x + way.x * two + side.x * right, begins.z + way.z * two + side.z * right, strong);
                corner(pose, buffer, level, from, begins.x + way.x * two + side.x * left, begins.z + way.z * two + side.z * left, strong);
            }
        }
    }

    private static void corner(PoseStack pose, VertexConsumer buffer, Level level, Vec3 from, double x, double z, float strong) {
        // As high as the highest step beside it, so that no edge of a block hides it.
        int high = Integer.MIN_VALUE;
        for (int side = 0; side < 4; side++) {
            high = Math.max(high, level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x + ((side & 1) == 0 ? -0.4 : 0.4)), Mth.floor(z + ((side & 2) == 0 ? -0.4 : 0.4))));
        }
        // Not up the trunk of a tree: no more than a few steps over the ground below the middle.
        high = Math.min(high, level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(from.x), Mth.floor(from.z)) + STEPS);
        buffer.addVertex(pose.last(), (float) (x - from.x), (float) (high + OVER - from.y), (float) (z - from.z)).setColor(RED | (int) (Mth.clamp(strong, 0.0F, 1.0F) * 255.0F) << 24)
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(pose.last(), 0.0F, 1.0F, 0.0F);
    }
}
