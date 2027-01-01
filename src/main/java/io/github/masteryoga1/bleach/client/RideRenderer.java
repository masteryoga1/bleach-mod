package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.ride.RideKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** A beast to ride that is of one piece, with its cloth once it is somebody's, and over a wild one's head the bubble with what it would love to eat. */
public final class RideRenderer extends MobRenderer<RideBeast, RideModel> {
    private final ResourceLocation texture;
    private final ItemRenderer items;

    RideRenderer(EntityRendererProvider.Context context, RideKind kind, RideModel model, float shadow) {
        super(context, model, shadow);
        texture = texture(kind);
        items = context.getItemRenderer();
        addLayer(new Cloth(this, texture));
    }

    static ResourceLocation texture(RideKind kind) {
        return BleachMod.id("textures/entity/ride/" + kind.getSerializedName() + ".png");
    }

    @Override
    public void render(RideBeast beast, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        model.show(false);
        super.render(beast, entityYaw, partialTick, poseStack, buffer, packedLight);
        if (beast.wants()) {
            SnackBubble.draw(entityRenderDispatcher, items, beast, beast.kind().snack(), beast.getBbHeight() + 0.75, 1.3F, partialTick, poseStack, buffer);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RideBeast beast) {
        return texture;
    }

    private static final class Cloth extends RenderLayer<RideBeast, RideModel> {
        private final ResourceLocation texture;

        Cloth(RenderLayerParent<RideBeast, RideModel> beast, ResourceLocation texture) {
            super(beast);
            this.texture = texture;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, RideBeast beast, float walked, float pace, float partialTick, float age, float headYaw, float headPitch) {
            if (beast.isWild() || beast.isInvisible()) {
                return;
            }
            getParentModel().show(true);
            getParentModel().renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight,
                    LivingEntityRenderer.getOverlayCoords(beast, 0.0F), 0xFF000000 | beast.cloth());
            getParentModel().show(false);
        }
    }
}
