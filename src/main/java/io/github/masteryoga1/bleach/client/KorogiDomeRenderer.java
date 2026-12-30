package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.KorogiDome;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Enma Kōrogi: a black dome with ten rings of pale violet light about it, which turn. From without nothing shows through it;
 * from within, for the one who still sees, it is a dusk through which the world outside can be made out. As it hums, before it
 * rings, the rings are bright and beat.
 */
public final class KorogiDomeRenderer extends EntityRenderer<KorogiDome> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/korogi_dome.png");
    private static final RenderType WITHOUT = RenderType.entityCutoutNoCull(TEXTURE), WITHIN = RenderType.entityTranslucent(TEXTURE);
    /** Its slices from top to bottom and round about, its rings, and how broad one is, in blocks. */
    private static final int HIGH = 14, ROUND = 28, RINGS = 10;
    private static final float BROAD = 0.12F;
    /** Where the rings lie for one within, as a share of the way out: before the flat faces the black is made of. */
    private static final float INNER = 0.97F;
    /** The black, from within and from without, and the rings. */
    private static final int DUSK = 0xA8FFFFFF, BLACK = 0xFFFFFFFF;
    private static int drawn;

    public KorogiDomeRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(KorogiDome dome, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        float radius = dome.grown(partialTick), age = dome.age() + partialTick;
        boolean within = entityRenderDispatcher.camera.getPosition().distanceTo(dome.position()) < radius;
        VertexConsumer consumer = buffer.getBuffer(within ? WITHIN : WITHOUT);
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < HIGH; i++) {
            float low = Mth.PI * i / HIGH - Mth.HALF_PI, high = Mth.PI * (i + 1) / HIGH - Mth.HALF_PI;
            for (int j = 0; j < ROUND; j++) {
                float left = Mth.TWO_PI * j / ROUND, right = Mth.TWO_PI * (j + 1) / ROUND;
                corner(consumer, pose, radius, low, left, 0.0F, 1.0F, within ? DUSK : BLACK);
                corner(consumer, pose, radius, low, right, 0.5F, 1.0F, within ? DUSK : BLACK);
                corner(consumer, pose, radius, high, right, 0.5F, 0.0F, within ? DUSK : BLACK);
                corner(consumer, pose, radius, high, left, 0.0F, 0.0F, within ? DUSK : BLACK);
            }
        }
        float light = dome.hums() ? 0.75F + 0.25F * Mth.sin(age * 1.4F) : 0.45F;
        int colour = (int) (255.0F * light) << 24 | 0xFFFFFF;
        VertexConsumer rings = buffer.getBuffer(WITHIN);
        for (int i = 0; i < RINGS; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 360.0F / RINGS + age * (i % 2 == 0 ? 0.6F : -0.4F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(25.0F + i * 41.0F));
            ring(rings, poseStack.last(), within ? radius * INNER : radius + 0.1F, dome.hums() ? BROAD * 2.0F : BROAD, colour);
            poseStack.popPose();
        }
        drawn++;
        super.render(dome, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void ring(VertexConsumer consumer, PoseStack.Pose pose, float radius, float broad, int colour) {
        float up = broad / radius;
        for (int j = 0; j < 2 * ROUND; j++) {
            float left = Mth.PI * j / ROUND, right = Mth.PI * (j + 1) / ROUND;
            corner(consumer, pose, radius, -up, left, 0.5F, 1.0F, colour);
            corner(consumer, pose, radius, -up, right, 1.0F, 1.0F, colour);
            corner(consumer, pose, radius, up, right, 1.0F, 0.0F, colour);
            corner(consumer, pose, radius, up, left, 0.5F, 0.0F, colour);
        }
    }

    /** On the ball, so high up and so far round. */
    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, float radius, float up, float round, float u, float v,
                               int colour) {
        float flat = Mth.cos(up) * radius;
        consumer.addVertex(pose, flat * Mth.cos(round), Mth.sin(up) * radius, flat * Mth.sin(round)).setColor(colour).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public boolean shouldRender(KorogiDome dome, Frustum frustum, double x, double y, double z) {
        return true; // Whoever is near enough to be told of it is in it, or has it in sight.
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(KorogiDome dome) {
        return TEXTURE;
    }
}
