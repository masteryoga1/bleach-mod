package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Roka;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Roka, a slight figure. */
public final class RokaRenderer extends MobRenderer<Roka, RokaModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/roka.png");
    private static final float SCALE = 0.88F;

    public RokaRenderer(EntityRendererProvider.Context context) {
        super(context, new RokaModel(context.bakeLayer(BleachModelLayers.ROKA)), 0.4F);
    }

    @Override
    protected void scale(Roka her, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(Roka her) {
        return TEXTURE;
    }
}
