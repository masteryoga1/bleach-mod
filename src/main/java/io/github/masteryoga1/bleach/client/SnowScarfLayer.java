package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.snow.SnowSide;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** The thick scarf of whoever is in a snowball fight, in the colour of the side. */
public final class SnowScarfLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation WOOL = ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");
    /** The model's dots to a block. */
    private static final float DOT = 1.0F / 16.0F;

    private final Function<T, SnowSide> side;

    public SnowScarfLayer(RenderLayerParent<T, M> parent, Function<T, SnowSide> side) {
        super(parent);
        this.side = side;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T one, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        @Nullable SnowSide of = one.isInvisible() ? null : side.apply(one);
        if (of == null) {
            return;
        }
        int colour = of.colour(), dark = FestivalPropRenderer.shade(colour, 0.82F);
        VertexConsumer wool = buffers.getBuffer(RenderType.entityCutoutNoCull(WOOL));
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.scale(DOT, DOT, DOT);
        // Round the neck, over whatever is worn.
        SnowmanRenderer.box(pose, wool, -4.9F, -1.1F, -3.5F, 4.9F, 1.5F, 3.5F, colour, light);
        SnowmanRenderer.box(pose, wool, -5.1F, -0.3F, -3.7F, 5.1F, 0.7F, 3.7F, dark, light);
        // And an end that hangs down in front and swings as it goes.
        pose.translate(2.2F, 1.0F, -3.4F);
        pose.mulPose(Axis.XP.rotationDegrees(-6.0F - 22.0F * limbSwingAmount - 3.0F * Mth.sin(ageInTicks * 0.1F)));
        for (int piece = 0; piece < 4; piece++) {
            SnowmanRenderer.box(pose, wool, -1.3F, piece * 1.9F, -0.5F, 1.3F, piece * 1.9F + 1.9F, 0.5F, piece % 2 == 0 ? colour : dark, light);
        }
        pose.popPose();
    }
}
