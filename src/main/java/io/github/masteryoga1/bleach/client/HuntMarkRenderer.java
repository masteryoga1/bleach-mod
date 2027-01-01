package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.HuntMark;
import io.github.masteryoga1.bleach.registry.ModItems;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What a treasure hunt has led to: a note that sways in the air, a cross of red boards with the ground dug up about it, or the chest, which rises out of that. */
public final class HuntMarkRenderer extends EntityRenderer<HuntMark> {
    private static final BlockState BOARD = Blocks.RED_CONCRETE.defaultBlockState();
    /** The least light the cross and the chest are seen in. */
    private static final int LIT = 13;
    /** How long the cross's boards are, how wide and how thick. */
    private static final float LONG = 1.5F, BROAD = 0.3F, THICK = 0.06F;
    /** Where the clumps of earth come to lie, one after the other, and how big each is. */
    private static final float[][] CLUMPS = {{0.62F, 0.1F, 0.3F}, {-0.55F, -0.3F, 0.34F}, {0.1F, 0.66F, 0.28F}, {-0.2F, -0.7F, 0.32F}, {0.5F, -0.5F, 0.26F}, {-0.64F, 0.3F, 0.28F}, {0.45F, 0.55F, 0.3F}, {-0.45F, 0.68F, 0.24F}};

    private final BlockRenderDispatcher blocks;
    private final ItemRenderer items;
    private final ModelPart lid, bottom, lock;

    public HuntMarkRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        items = context.getItemRenderer();
        ModelPart chest = context.bakeLayer(ModelLayers.CHEST);
        lid = chest.getChild("lid");
        bottom = chest.getChild("bottom");
        lock = chest.getChild("lock");
        shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(HuntMark mark) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(HuntMark mark, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        switch (mark.kind()) {
            case NOTE -> note(mark, mark.tickCount + partialTick, pose, buffer);
            case CROSS -> {
                clumps(mark, mark.dug(), pose, buffer, light);
                cross(mark.dug(), pose, buffer, lit(light));
            }
            case CHEST -> {
                clumps(mark, 1.0F, pose, buffer, light);
                chest(mark, partialTick, pose, buffer, lit(light));
            }
        }
        super.render(mark, entityYaw, partialTick, pose, buffer, light);
    }

    /** It is bright by itself, so that it is found in the dark too. */
    private void note(HuntMark mark, float time, PoseStack pose, MultiBufferSource buffer) {
        ItemStack note = ModItems.TREASURE_MAP.toStack();
        pose.pushPose();
        pose.translate(0.0F, 0.55F + 0.08F * Mth.sin(time * 0.1F), 0.0F);
        // It sways, but never turns its thin edge to whoever looks for it.
        pose.mulPose(Axis.YP.rotationDegrees(-entityRenderDispatcher.camera.getYRot() + 28.0F * Mth.sin(time * 0.07F)));
        pose.scale(0.9F, 0.9F, 0.9F);
        items.renderStatic(note, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffer, mark.level(), mark.getId());
        pose.popPose();
    }

    /** It can be seen by night and in the shade: a red cross that looks brown is hard to find. */
    private static int lit(int light) {
        return LightTexture.pack(Math.max(LightTexture.block(light), LIT), LightTexture.sky(light));
    }

    /** Two boards, which go down as it is dug at. */
    private void cross(float dug, PoseStack pose, MultiBufferSource buffer, int light) {
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            // One a hair over the other, or they flicker where they cross.
            pose.translate(0.0F, 0.02F + 0.004F * i - 0.05F * dug, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(45.0F + 90.0F * i));
            pose.scale(LONG, THICK, BROAD);
            pose.translate(-0.5F, 0.0F, -0.5F);
            blocks.renderSingleBlock(BOARD, pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Clumps of the ground it lies under, as many as are dug out. */
    private void clumps(HuntMark mark, float dug, PoseStack pose, MultiBufferSource buffer, int light) {
        BlockState ground = mark.level().getBlockState(mark.blockPosition().below());
        if (ground.isAir() || !ground.isSolidRender(mark.level(), mark.blockPosition().below())) {
            ground = Blocks.DIRT.defaultBlockState();
        }
        int many = Mth.ceil(dug * CLUMPS.length);
        for (int i = 0; i < many; i++) {
            float[] clump = CLUMPS[i];
            pose.pushPose();
            pose.translate(clump[0], -0.04F, clump[1]);
            pose.mulPose(Axis.YP.rotationDegrees(37.0F * i));
            pose.scale(clump[2], clump[2] * 0.7F, clump[2]);
            pose.translate(-0.5F, 0.0F, -0.5F);
            blocks.renderSingleBlock(ground, pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private void chest(HuntMark mark, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float up = 1.0F - mark.risen(partialTick), open = 1.0F - mark.lid(partialTick);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-mark.getYRot()));
        pose.translate(-0.5F, -0.9F * up * up, -0.5F);
        // As a chest's own renderer does it: fast at first, slower as it is open.
        lid.xRot = -((1.0F - open * open * open) * Mth.HALF_PI);
        lock.xRot = lid.xRot;
        Material wood = Sheets.CHEST_LOCATION;
        var wooden = wood.buffer(buffer, RenderType::entityCutout);
        lid.render(pose, wooden, light, OverlayTexture.NO_OVERLAY);
        lock.render(pose, wooden, light, OverlayTexture.NO_OVERLAY);
        bottom.render(pose, wooden, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
