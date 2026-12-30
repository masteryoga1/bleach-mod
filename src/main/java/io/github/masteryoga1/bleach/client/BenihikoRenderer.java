package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Benihiko;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The blades Suzumushi rains: they come to be in an arc high over the place, point down, and fall, a red streak above each;
 * then they stand in the ground at a slant, and fade. The picture has a blade on its left half and the streak on its right.
 */
public final class BenihikoRenderer extends EntityRenderer<Benihiko> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/benihiko.png");
    private static final RenderType LOOK = RenderType.entityTranslucent(TEXTURE);
    /** Half a blade's breadth, its length, how much of it goes into the ground, and how far the streak goes up from it. */
    private static final float HALF = 0.17F, LONG = 1.7F, IN = 0.35F, STREAK = 4.0F;
    /** The ticks in which they come to be, and in which they fade. */
    private static final float COMES = 6.0F, FADES = 6.0F;
    private static int drawn;

    public BenihikoRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Benihiko rain, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(LOOK);
        float age = rain.age() + partialTick;
        for (int i = 0; i < Benihiko.BLADES * Benihiko.TIMES; i++) {
            // Down how long, or, below 0, until it is: a tick late, as what it does is seen a tick late.
            float down = age - Benihiko.FIRST - Benihiko.EACH * (i / Benihiko.BLADES);
            if (down < Benihiko.STAND) {
                blade(poseStack, consumer, rain.place(i), i, age, down);
            }
        }
        drawn++;
        super.render(rain, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void blade(PoseStack poseStack, VertexConsumer consumer, Vec3 place, int i, float age, float down) {
        float falls = Mth.clamp(1.0F + down / Benihiko.FALL, 0.0F, 1.0F);
        // Over the place they stand in an arc, evenly, the middle of it highest.
        float along = ((i * 7) % (Benihiko.BLADES * Benihiko.TIMES) + 0.5F) / (Benihiko.BLADES * Benihiko.TIMES) * 2.0F - 1.0F;
        Vec3 above = new Vec3(along * Benihiko.WIDE, Benihiko.HIGH - 2.5F * along * along, 1.2F * Mth.sin(i * 2.4F));
        Vec3 at = above.lerp(place, falls * falls);
        float seen = Math.min(Mth.clamp(age / COMES, 0.0F, 1.0F), Mth.clamp((Benihiko.STAND - down) / FADES, 0.0F, 1.0F));
        poseStack.pushPose();
        poseStack.translate(at.x, at.y - IN * falls, at.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(i * 47.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees((i * 31 % 25 - 12) * falls));
        for (int side = 0; side < 2; side++) {
            sheet(poseStack.last(), consumer, 0.0F, LONG, 0.0F, seen);
            if (falls > 0.0F && down < 4.0F) {
                sheet(poseStack.last(), consumer, LONG, LONG + STREAK * falls, 0.5F, seen * Mth.clamp(1.0F - down / 4.0F, 0.0F, 1.0F));
            }
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        }
        poseStack.popPose();
    }

    /** From so high to so high, the half of the picture that begins at this u, as much of it to be seen. */
    private static void sheet(PoseStack.Pose pose, VertexConsumer consumer, float low, float high, float u, float seen) {
        int colour = (int) (255.0F * seen) << 24 | 0xFFFFFF;
        corner(consumer, pose, colour, -HALF, low, u, 1.0F);
        corner(consumer, pose, colour, HALF, low, u + 0.5F, 1.0F);
        corner(consumer, pose, colour, HALF, high, u + 0.5F, 0.0F);
        corner(consumer, pose, colour, -HALF, high, u, 0.0F);
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, int colour, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0F).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(Benihiko rain) {
        return TEXTURE;
    }
}
