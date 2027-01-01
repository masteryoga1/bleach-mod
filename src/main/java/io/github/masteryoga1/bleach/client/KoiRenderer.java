package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.Koi;
import io.github.masteryoga1.bleach.garden.KoiColour;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a koi in its colour, a young one small, and one out of the water on its side. */
final class KoiRenderer extends MobRenderer<Koi, KoiModel> {
    private static final Map<KoiColour, ResourceLocation> LOOKS = Arrays.stream(KoiColour.values())
            .collect(Collectors.toMap(colour -> colour, colour -> BleachMod.id("textures/entity/koi/" + colour.key() + ".png")));
    /** Its model is a little over a block long. */
    private static final float LENGTH = 0.85F;

    KoiRenderer(EntityRendererProvider.Context context) {
        super(context, new KoiModel(context.bakeLayer(BleachModelLayers.KOI)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(Koi koi) {
        return LOOKS.get(koi.colour());
    }

    @Override
    protected void scale(Koi koi, PoseStack pose, float partialTick) {
        float size = LENGTH * koi.getAgeScale();
        pose.scale(size, size, size);
    }

    @Override
    protected void setupRotations(Koi koi, PoseStack pose, float bob, float yaw, float partialTick, float scale) {
        super.setupRotations(koi, pose, bob, yaw, partialTick, scale);
        if (!koi.isInWater()) {
            pose.translate(0.1F, 0.1F, 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }
}
