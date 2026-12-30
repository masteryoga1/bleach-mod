package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Pernida;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Pernida: hooded in its uniform, and once its cloak has fallen a great left hand with an eye in its palm. */
public final class PernidaRenderer extends SternritterRenderer<Pernida> {
    static final ResourceLocation HAND = BleachMod.id("textures/entity/pernida_hand.png");
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/pernida.png");

    public PernidaRenderer(EntityRendererProvider.Context context) {
        super(context, BleachModelLayers.PERNIDA, TEXTURE, NO_WINGS);
        PernidaHandModel hand = new PernidaHandModel(context.bakeLayer(BleachModelLayers.PERNIDA_HAND));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Pernida pernida, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (pernida.released() && !pernida.isInvisible()) {
                    hand.setup(pernida.art(), pernida.artAge() + (ageInTicks - Mth.floor(ageInTicks)), pernida.fingers(), ageInTicks, headPitch);
                    hand.renderToBuffer(poseStack, buffer.getBuffer(hand.renderType(HAND)), packedLight, getOverlayCoords(pernida, 0.0F), -1);
                }
            }
        });
    }

    /** As the hand it has no body for its layers to stand on. */
    @Override
    @Nullable
    protected RenderType getRenderType(Pernida pernida, boolean visible, boolean translucent, boolean glowing) {
        return pernida.released() ? null : super.getRenderType(pernida, visible, translucent, glowing);
    }
}
