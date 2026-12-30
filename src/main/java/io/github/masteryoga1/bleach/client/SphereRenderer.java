package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Sphere;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A {@link Sphere}: two skins of poison, one within the other, that turn against each other; or one skin of space or rock. */
public final class SphereRenderer extends EntityRenderer<Sphere> {
    private static final ResourceLocation GIFT = BleachMod.id("textures/entity/gift_sphere.png"),
            SPACE = BleachMod.id("textures/entity/space_sphere.png"), METEOR = BleachMod.id("textures/entity/meteor.png");
    /** Its slices from top to bottom and round about, and how often its picture goes round. */
    private static final int HIGH = 12, ROUND = 24, TILES = 4;
    /** How many times one has been drawn since the game started, for the smoke test. */
    static int drawn;

    public SphereRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(Sphere sphere, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float grown = sphere.grown(partialTick), age = sphere.age(partialTick);
        if (grown > 0.0F) {
            boolean gift = sphere.look() == Sphere.Look.GIFT, meteor = sphere.look() == Sphere.Look.METEOR;
            VertexConsumer consumer = buffer.getBuffer(gift ? RenderType.entityTranslucent(getTextureLocation(sphere))
                    : RenderType.entityCutoutNoCull(getTextureLocation(sphere)));
            for (int skin = gift ? 0 : 1; skin < 2; skin++) {
                float share = grown * (skin == 0 ? 0.93F : 1.0F);
                poseStack.pushPose();
                poseStack.translate(0.0F, sphere.drop(partialTick), 0.0F);
                if (meteor) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(age * 3.0F));
                }
                poseStack.scale(sphere.radius() * share, sphere.height() * share, sphere.radius() * share);
                poseStack.mulPose(Axis.YP.rotationDegrees(age * (skin == 0 ? 0.7F : -0.5F)));
                ball(consumer, poseStack.last());
                poseStack.popPose();
            }
            drawn++;
        }
        super.render(sphere, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void ball(VertexConsumer consumer, PoseStack.Pose pose) {
        for (int i = 0; i < HIGH; i++) {
            for (int j = 0; j < ROUND; j++) {
                corner(consumer, pose, i, j);
                corner(consumer, pose, i, j + 1);
                corner(consumer, pose, i + 1, j + 1);
                corner(consumer, pose, i + 1, j);
            }
        }
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, int high, int round) {
        float up = Mth.PI * high / HIGH - Mth.HALF_PI, about = Mth.TWO_PI * round / ROUND, flat = Mth.cos(up);
        consumer.addVertex(pose, flat * Mth.cos(about), Mth.sin(up), flat * Mth.sin(about)).setColor(0xFFFFFFFF)
                .setUv(round * TILES / (float) ROUND, 2.0F * high / HIGH).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(Sphere sphere) {
        return switch (sphere.look()) {
            case GIFT -> GIFT;
            case SPACE -> SPACE;
            case METEOR -> METEOR;
        };
    }
}
