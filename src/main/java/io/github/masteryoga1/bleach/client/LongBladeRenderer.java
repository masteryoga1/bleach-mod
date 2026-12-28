package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.LongBlade;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Shinsō's blade run out: one thin line of steel from the wielder's hand to its tip, lit by the place each part is in. */
public final class LongBladeRenderer extends EntityRenderer<LongBlade> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/long_blade.png");
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TEXTURE);
    /** Half its thickness and half its breadth, in blocks, and the most of its length lit as one. */
    private static final float HALF_WIDTH = 0.018F, HALF_HEIGHT = 0.055F, PART = 4.0F;
    /** How long its point is, and how far under the middle of his own view its hilt is. */
    private static final float POINT = 0.8F, HELD = -1.05F;

    private static int drawn;

    public LongBladeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LongBlade blade, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        Entity owner = blade.owner();
        if (owner == null) {
            return;
        }
        // The pose's origin is the tip, and local +z runs from it back to the hand.
        Vec3 tip = blade.getPosition(partialTick);
        Vec3 hand = ZabimaruLashRenderer.handPosition(entityRenderDispatcher, owner, partialTick, HELD).subtract(tip);
        float length = (float) hand.length();
        if (length > 0.1F) {
            drawn++;
            VertexConsumer steel = buffer.getBuffer(TYPE);
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotation((float) Mth.atan2(hand.x, hand.z)));
            poseStack.mulPose(Axis.XP.rotation((float) -Mth.atan2(hand.y, hand.horizontalDistance())));
            for (float from = 0.0F, to = Math.min(POINT, length); from < length; from = to, to = Math.min(to + PART, length)) {
                part(steel, poseStack.last(), LevelRenderer.getLightColor(blade.level(),
                        BlockPos.containing(tip.add(hand.scale((from + to) / 2.0 / length)))), from, to);
            }
            poseStack.popPose();
        }
        super.render(blade, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** How many times such a blade has been drawn since the game started: the smoke test reads it. */
    public static int frames() {
        return drawn;
    }

    /** Its two sides, back and edge between these distances from its tip. All are lit as if from above, as steel gleams. */
    private static void part(VertexConsumer steel, PoseStack.Pose pose, int light, float from, float to) {
        float back = from == 0.0F ? -HALF_HEIGHT : HALF_HEIGHT;
        for (float x : new float[] {-HALF_WIDTH, HALF_WIDTH}) {
            corner(steel, pose, light, x, -HALF_HEIGHT, from, 0.0F);
            corner(steel, pose, light, x, -HALF_HEIGHT, to, 0.0F);
            corner(steel, pose, light, x, HALF_HEIGHT, to, 1.0F);
            corner(steel, pose, light, x, back, from, 1.0F);
        }
        for (float side : new float[] {-1.0F, 1.0F}) {
            float across = side < 0.0F ? 0.0F : 1.0F;
            corner(steel, pose, light, -HALF_WIDTH, side < 0.0F ? -HALF_HEIGHT : back, from, across);
            corner(steel, pose, light, HALF_WIDTH, side < 0.0F ? -HALF_HEIGHT : back, from, across);
            corner(steel, pose, light, HALF_WIDTH, side * HALF_HEIGHT, to, across);
            corner(steel, pose, light, -HALF_WIDTH, side * HALF_HEIGHT, to, across);
        }
    }

    /** One corner of a side: so far across the texture, between its outer pixels' middles, from its edge to its back. */
    private static void corner(VertexConsumer steel, PoseStack.Pose pose, int light, float x, float y, float z, float across) {
        steel.addVertex(pose, x, y, z).setColor(-1).setUv(0.0625F + across * 0.875F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(LongBlade blade) {
        return TEXTURE;
    }
}
