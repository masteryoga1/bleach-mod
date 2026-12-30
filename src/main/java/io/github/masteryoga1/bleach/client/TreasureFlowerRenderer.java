package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.TreasureFlower;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The flower of Sakanade's Bankai: two rings of eight golden petals about its wielder, the outer laid out wide, the inner
 * standing up about him. It opens as it comes, and trembles before it flies apart.
 */
public final class TreasureFlowerRenderer extends EntityRenderer<TreasureFlower> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/treasure_flower.png");
    /** What petals of the same gold are drawn with, Kinshara's too. */
    static final RenderType PETALS_OF = RenderType.entityCutoutNoCull(TEXTURE);
    private static final int PETALS = 8;
    /** A petal from its root to its tip, for each ring: how far out, how high, and how broad to either side, in blocks. */
    static final float[][] OUTER = {{0.4F, 0.05F, 0.2F}, {1.5F, 0.12F, 0.75F}, {2.5F, 0.4F, 0.8F}, {3.2F, 0.85F, 0.5F},
            {3.5F, 1.3F, 0.0F}}, INNER = {{0.4F, 0.1F, 0.15F}, {1.4F, 0.25F, 0.55F}, {2.1F, 0.6F, 0.6F}, {2.4F, 1.1F, 0.35F},
            {2.45F, 1.5F, 0.0F}};
    private static int drawn;

    public TreasureFlowerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.0F;
    }

    @Override
    public void render(TreasureFlower flower, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(PETALS_OF);
        float age = flower.age() + partialTick, open = flower.open(partialTick);
        for (int i = 0; i < 2 * PETALS; i++) {
            boolean inner = i >= PETALS;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees((i % PETALS + (inner ? 0.5F : 0.0F)) * 360.0F / PETALS));
            float sways = flower.shakes() ? 5.0F * Mth.sin(age * 2.4F + i * 1.7F) : 1.2F * Mth.sin(age * 0.08F + i);
            poseStack.mulPose(Axis.XP.rotationDegrees(sways));
            petal(consumer, poseStack.last(), inner ? INNER : OUTER, open, inner ? 0xFFFFFFFF : 0xFFE4D4C4);
            poseStack.popPose();
        }
        drawn++;
        super.render(flower, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** One petal, that goes out towards positive Z; shut, all of them stand up close about the middle. */
    static void petal(VertexConsumer consumer, PoseStack.Pose pose, float[][] shape, float open, int colour) {
        float out = 0.35F + 0.65F * open, up = 1.4F - 0.4F * open, whole = 0.2F + 0.8F * open;
        for (int i = 0; i + 1 < shape.length; i++) {
            float low = 1.0F - (float) i / (shape.length - 1), high = 1.0F - (float) (i + 1) / (shape.length - 1);
            float[] from = shape[i], to = shape[i + 1];
            corner(consumer, pose, from, -1.0F, out, up, whole, low, colour);
            corner(consumer, pose, from, 1.0F, out, up, whole, low, colour);
            corner(consumer, pose, to, 1.0F, out, up, whole, high, colour);
            corner(consumer, pose, to, -1.0F, out, up, whole, high, colour);
        }
    }

    private static void corner(VertexConsumer consumer, PoseStack.Pose pose, float[] at, float side, float out, float up, float whole,
                               float v, int colour) {
        consumer.addVertex(pose, side * at[2] * whole, at[1] * up * whole, at[0] * out).setColor(colour)
                .setUv(0.5F + side * 0.5F, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /** How many times one has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(TreasureFlower flower) {
        return TEXTURE;
    }
}
