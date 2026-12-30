package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.masteryoga1.bleach.BleachMod;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Light that a power's renderer draws about what it draws: balls, streaks and rings of it, in the same pictures the
 * particles have ({@link PowerParticles}). It is added to what is behind it, so it hides nothing, and is seen from both sides.
 */
final class PowerLight {
    static final ResourceLocation BALL = BleachMod.id("textures/particle/glow_outer.png");
    static final ResourceLocation STREAK = BleachMod.id("textures/particle/spark_outer.png");
    static final ResourceLocation STREAK_CORE = BleachMod.id("textures/particle/spark_core.png");
    static final ResourceLocation RING = BleachMod.id("textures/particle/ring_outer_2.png");

    private static final Function<ResourceLocation, RenderType> TYPES = Util.memoize(LightType::of);

    private PowerLight() {
    }

    /** What light in this picture is drawn with. */
    static RenderType type(ResourceLocation picture) {
        return TYPES.apply(picture);
    }

    /** A ball of light of this half-size, that faces the camera. */
    static void ball(VertexConsumer consumer, PoseStack.Pose pose, Vector3f at, float half, Quaternionf camera, int rgb, float alpha) {
        Vector3f right = new Vector3f(half, 0.0F, 0.0F).rotate(camera), up = new Vector3f(0.0F, half, 0.0F).rotate(camera);
        flat(consumer, pose, at, right, up, rgb, alpha);
    }

    /** A streak of light with its head here and its tail there, as wide as it can be seen from the eye, which is there too. */
    static void streak(VertexConsumer consumer, PoseStack.Pose pose, Vector3f head, Vector3f tail, Vector3f eye, float halfWidth, int rgb,
                       float alpha) {
        Vector3f half = new Vector3f(head).sub(tail).mul(0.5F), middle = new Vector3f(tail).add(half);
        Vector3f across = new Vector3f(eye).sub(middle).cross(half);
        if (across.lengthSquared() > 1.0E-8F) {
            flat(consumer, pose, middle, half, across.normalize().mul(halfWidth), rgb, alpha);
        }
    }

    /** A flat piece with the whole picture on it: its middle, and from there to its right edge and to its top. */
    static void flat(VertexConsumer consumer, PoseStack.Pose pose, Vector3f at, Vector3f right, Vector3f up, int rgb, float alpha) {
        int colour = Math.clamp(Math.round(alpha * 255.0F), 0, 255) << 24 | rgb & 0xFFFFFF;
        corner(consumer, pose, at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z, 1.0F, 1.0F, colour);
        corner(consumer, pose, at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z, 1.0F, 0.0F, colour);
        corner(consumer, pose, at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z, 0.0F, 0.0F, colour);
        corner(consumer, pose, at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z, 0.0F, 1.0F, colour);
    }

    /**
     * One corner, at full light. The shader still shades by the normal, so every corner gets one pointing up, where the
     * world's two lights both fall.
     */
    static void corner(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int argb) {
        consumer.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
    }

    /** A subclass only to reach the game's own states. */
    private static final class LightType extends RenderType {
        private LightType(String name, VertexFormat format, VertexFormat.Mode mode, int size, Runnable set, Runnable clear) {
            super(name, format, mode, size, false, true, set, clear);
        }

        static RenderType of(ResourceLocation picture) {
            return create("bleach_power_light", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(picture, false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setOverlayState(OVERLAY)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }
    }
}
