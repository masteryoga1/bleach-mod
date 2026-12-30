package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.TitereDoll;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A soul's doll in vanilla's smooth quartz, no art of its own, turning where it hangs, its gems still whole aglow on it. */
public final class TitereDollRenderer extends EntityRenderer<TitereDoll> {
    /** Its skirt, trunk, arms and head: each one's width, height, depth and how far up its foot is, in blocks. */
    private static final float[][] PARTS = {{0.36F, 0.3F, 0.36F, 0.0F}, {0.22F, 0.3F, 0.16F, 0.3F},
            {0.5F, 0.08F, 0.08F, 0.46F}, {0.28F, 0.28F, 0.28F, 0.6F}};
    /** The colours of its gems, the first to break first, from its breast down. */
    private static final int[] COLOURS = {0xE0384A, 0x3C78E8, 0xF0B428};
    /** As bright as a beam, but it writes its depth too: the doll, drawn after it, would cover a gem that did not. */
    private static final RenderType GEM = RenderType.beaconBeam(CeroBeamRenderer.BEAM_TEXTURE, false);
    /** The id of the last doll drawn, or -1: the smoke test reads it. */
    static int lastDrawn = -1;
    private final BlockRenderDispatcher blocks;

    public TitereDollRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(TitereDoll doll, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        float age = doll.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw + Mth.sin(age * 0.07F) * 25.0F));
        for (float[] part : PARTS) {
            poseStack.pushPose();
            poseStack.translate(-part[0] / 2.0F, part[3], -part[2] / 2.0F);
            poseStack.scale(part[0], part[1], part[2]);
            blocks.renderSingleBlock(Blocks.SMOOTH_QUARTZ.defaultBlockState(), poseStack, buffer, packedLight,
                    OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        for (int gem = COLOURS.length - doll.gemsLeft(); gem < COLOURS.length; gem++) {
            CeroBeamRenderer.cube(buffer.getBuffer(GEM), poseStack.last(),
                    new Vec3(0.0, 0.5 - gem * 0.17, gem < 2 ? 0.08 : 0.18), 0.05F, age * 0.02F, COLOURS[gem], 1.0F);
        }
        poseStack.popPose();
        super.render(doll, entityYaw, partialTick, poseStack, buffer, packedLight);
        lastDrawn = doll.getId();
    }

    @Override
    public ResourceLocation getTextureLocation(TitereDoll doll) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
