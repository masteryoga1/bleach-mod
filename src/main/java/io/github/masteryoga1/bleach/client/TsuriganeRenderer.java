package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Tsurigane;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Tsurigane, its model drawn a quarter larger so its crown meets its box. Those blind to spirits never reach this. */
public final class TsuriganeRenderer extends MobRenderer<Tsurigane, TsuriganeModel> {
    private static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/tsurigane.png");
    private static final float SIZE = 1.25F, SHADOW = 1.1F;

    public TsuriganeRenderer(EntityRendererProvider.Context context) {
        super(context, new TsuriganeModel(context.bakeLayer(BleachModelLayers.TSURIGANE)), SHADOW);
    }

    @Override
    protected void scale(Tsurigane tsurigane, PoseStack poseStack, float partialTick) {
        poseStack.scale(SIZE, SIZE, SIZE);
    }

    @Override
    public ResourceLocation getTextureLocation(Tsurigane tsurigane) {
        return TEXTURE;
    }
}
