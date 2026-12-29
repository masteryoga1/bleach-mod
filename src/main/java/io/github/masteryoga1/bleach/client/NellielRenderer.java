package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Nelliel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Nelliel grown up, 176 cm tall. */
public final class NellielRenderer extends MobRenderer<Nelliel, NellielModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/nelliel.png");
    private static final float SCALE = 0.94F;

    public NellielRenderer(EntityRendererProvider.Context context) {
        super(context, new NellielModel(context.bakeLayer(BleachModelLayers.NELLIEL)), 0.5F);
    }

    @Override
    protected void scale(Nelliel her, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(Nelliel her) {
        return TEXTURE;
    }
}
