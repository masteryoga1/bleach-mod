package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.RideBeast;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** A great boar, with its cloth once it is somebody's, and over a wild one's head the bubble with what it would love to eat. */
public final class BoarRenderer extends MobRenderer<RideBeast, BoarModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/ride/boar.png");

    private final ItemRenderer items;

    public BoarRenderer(EntityRendererProvider.Context context) {
        super(context, new BoarModel(context.bakeLayer(BleachModelLayers.BOAR)), 0.9F);
        items = context.getItemRenderer();
        addLayer(new Cloth(this));
    }

    @Override
    public void render(RideBeast boar, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        model.show(false);
        super.render(boar, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (boar.wants()) {
            SnackBubble.draw(entityRenderDispatcher, items, boar, boar.kind().snack(), boar.getBbHeight() + 0.75, 1.3F, partialTick, poseStack, buffer);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RideBeast boar) {
        return TEXTURE;
    }

    private static final class Cloth extends RenderLayer<RideBeast, BoarModel> {
        Cloth(RenderLayerParent<RideBeast, BoarModel> boar) {
            super(boar);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, RideBeast boar, float walked, float pace, float partialTick, float age, float headYaw, float headPitch) {
            if (boar.isWild() || boar.isInvisible()) {
                return;
            }
            getParentModel().show(true);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                    LivingEntityRenderer.getOverlayCoords(boar, 0.0F), 0xFF000000 | boar.cloth());
            getParentModel().show(false);
        }
    }
}
