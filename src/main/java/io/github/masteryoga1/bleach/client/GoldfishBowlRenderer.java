package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.block.GoldfishBowlBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** The two goldfish of a bowl, one behind the other, a little higher and lower as they go. Which two they are, and where they are, goes by the place the bowl stands at. */
public final class GoldfishBowlRenderer implements BlockEntityRenderer<GoldfishBowlBlockEntity> {
    private static final float ROUND = 0.16F;
    /** One swing in a day: all that swings here does so whole times a day, so that no fish jumps as the count starts over. */
    private static final float DAILY = Mth.TWO_PI / 24_000.0F;

    public GoldfishBowlRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GoldfishBowlBlockEntity bowl, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (bowl.getLevel() == null) {
            return;
        }
        int which = (int) Math.floorMod(Mth.getSeed(bowl.getBlockPos()) >> 16, 6L);
        float time = bowl.getLevel().getGameTime() % 24_000L + partialTick + which * 50.0F;
        FestivalPropRenderer.Pen pen = new FestivalPropRenderer.Pen(buffers.getBuffer(RenderType.entityCutoutNoCull(FestivalPropRenderer.SHEET)), pose, light);
        for (int i = 0; i < 2; i++) {
            float turn = time * 1.5F + i * 165.0F + 20.0F * Mth.sin(time * 80.0F * DAILY + i * 2.0F);
            pose.pushPose();
            pose.translate(0.5F + ROUND * Mth.sin(turn * Mth.DEG_TO_RAD), 0.3F + 0.05F * i + 0.035F * Mth.sin(time * 190.0F * DAILY + i * 2.0F), 0.5F + ROUND * Mth.cos(turn * Mth.DEG_TO_RAD));
            pen.turnY(turn + 90.0F);
            pen.scale(0.62F);
            // A red one always, and with it another red one, a black one or a golden one.
            FestivalGameDrawing.fish(pen, i == 0 ? 0 : which % 3, time + i * 9.0F, 2.0F * 1528.0F * DAILY);
            pose.popPose();
        }
    }
}
