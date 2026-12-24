package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.SonidoImage;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * An image a named Espada left: he himself, drawn by his own renderer where it stands and turned as it is, so its look,
 * blade and pose are ever his. Two things tell it from him: it throws no shadow, and one tick in ten it is not drawn. The
 * unaware never see one, as with every spirit, and one whose owner the client does not have is not drawn at all.
 */
public final class SonidoImageRenderer extends EntityRenderer<SonidoImage> {
    private static int lastDrawn = -1;

    public SonidoImageRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SonidoImage image, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        NamedEspada his = image.owner();
        // By its id too, so that no two of a few images go out at once.
        if (his == null || (image.tickCount + image.getId()) % 10 == 0) {
            return;
        }
        poseStack.pushPose();
        // His renderer turns him the way his body faces: undone here, and the image's way put in its place.
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, his.yBodyRotO, his.yBodyRot) - image.getYRot()));
        NamedEspadaRenderer.drawingImage = true;
        entityRenderDispatcher.getRenderer(his).render(his, entityYaw, partialTick, poseStack, buffer, packedLight);
        NamedEspadaRenderer.drawingImage = false;
        poseStack.popPose();
        lastDrawn = image.getId();
    }

    /** The id of the image last drawn, or -1: the smoke test reads it. */
    static int lastDrawn() {
        return lastDrawn;
    }

    /** Never asked, as his renderer uses his own. */
    @Override
    public ResourceLocation getTextureLocation(SonidoImage image) {
        return ArrancarNpcRenderer.TEXTURE;
    }
}
