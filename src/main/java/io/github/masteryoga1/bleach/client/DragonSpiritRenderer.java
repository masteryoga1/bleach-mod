package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.Dart;
import io.github.masteryoga1.bleach.entity.DragonSpirit;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Hyōrinmaru drawn out: {@link IceDragonRenderer}'s dragon at {@link #SIZE} times its size, his body wound down from under
 * his head in two coils and a quarter, thinner towards the tail, which hangs lowest. The coils reach a fifth of a block past
 * his box and the horns and the muzzle more, so what a blade is swung at is what it strikes. His head turns to his wielder,
 * and darts down and out as he bites. Those blind to spirits never reach this.
 */
public final class DragonSpiritRenderer extends EntityRenderer<DragonSpirit> {
    private static final float SIZE = 4.0F;
    /** The coils' boxes: how many, how far round and down from one to the next, how far out, and where the first is. */
    private static final int COILS = 18;
    private static final float TURN = Mth.PI / 4.0F, DOWN = 0.135F, OUT = 1.1F, TOP = 2.7F;
    /** How many times he has been drawn since the game started, for the smoke test. */
    static int drawn;

    public DragonSpiritRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.6F;
    }

    @Override
    public void render(DragonSpirit dragon, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int light) {
        VertexConsumer ice = buffer.getBuffer(IceDragonRenderer.ICE);
        float body = Mth.rotLerp(partialTick, dragon.yBodyRotO, dragon.yBodyRot), age = dragon.tickCount + partialTick;
        float bite = Mth.sin(dragon.getAttackAnim(partialTick) * Mth.PI);
        poseStack.pushPose();
        // A slow breath up and down; a blow that lands shakes him.
        poseStack.translate(dragon.hurtTime > 0 ? 0.12F * Mth.sin(age * 3.0F) : 0.0F, 0.08F * Mth.sin(age * 0.08F), 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-body));
        for (int i = 1; i <= COILS; i++) {
            // Out from under the head within half a turn, then round and round.
            float round = Mth.PI + i * TURN, out = OUT * Math.min(1.0F, i / 4.0F), thick = SIZE * (1.0F - 0.045F * i);
            poseStack.pushPose();
            poseStack.translate(out * Mth.sin(round), TOP - DOWN * i, out * Mth.cos(round));
            poseStack.mulPose(Axis.YP.rotation(round + Mth.HALF_PI));
            ZabimaruLashRenderer.segment(ice, poseStack.last(), light, 0.27F * thick, 0.23F * thick, 0.6F);
            poseStack.popPose();
        }
        poseStack.translate(0.0F, DragonSpirit.HEAD - 0.6F * bite, 0.8F * bite);
        poseStack.mulPose(Axis.YP.rotationDegrees(body - Mth.rotLerp(partialTick, dragon.yHeadRotO, dragon.yHeadRot)));
        poseStack.mulPose(Axis.XP.rotationDegrees(dragon.getViewXRot(partialTick)));
        poseStack.scale(SIZE, SIZE, SIZE);
        IceDragonRenderer.head(ice, poseStack, light);
        poseStack.popPose();
        super.render(dragon, yaw, partialTick, poseStack, buffer, light);
        drawn++;
    }

    @Override
    public ResourceLocation getTextureLocation(DragonSpirit dragon) {
        return Dart.Kind.ICE_DRAGON.texture();
    }
}
