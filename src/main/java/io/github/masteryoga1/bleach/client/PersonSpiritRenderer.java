package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.entity.PersonSpirit;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoSpirits;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;

/**
 * A spirit of a person's shape drawn out, on a player's model with wide arms as Zangetsu is (see
 * {@link ZangetsuSpiritRenderer}), in its own spirit's skin: {@code textures/entity/<spirit>_spirit.png}, in the
 * namespace of the spirit's id, so another such spirit needs a skin there and nothing here.
 */
public final class PersonSpiritRenderer extends HumanoidMobRenderer<PersonSpirit, PlayerModel<PersonSpirit>> {
    private static int drawn;

    public PersonSpiritRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public void render(PersonSpirit spirit, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        boolean right = spirit.getMainArm() == HumanoidArm.RIGHT;
        getModel().rightArmPose = right ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
        getModel().leftArmPose = right ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        super.render(spirit, yaw, partialTick, poseStack, buffer, packedLight);
        drawn++;
    }

    @Override
    public ResourceLocation getTextureLocation(PersonSpirit spirit) {
        return spirit.shown().map(PersonSpiritRenderer::skin).orElseGet(DefaultPlayerSkin::getDefaultTexture);
    }

    /** Sakanade stands on her head, which she would deny. */
    @Override
    protected void setupRotations(PersonSpirit spirit, PoseStack poseStack, float bob, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(spirit, poseStack, bob, bodyYaw, partialTick, scale);
        if (spirit.shown().filter(ZanpakutoSpirits.SAKANADE.location()::equals).isPresent()) {
            poseStack.translate(0.0F, (spirit.getBbHeight() + 0.1F) / scale, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    static ResourceLocation skin(ResourceLocation spirit) {
        return spirit.withPath(name -> "textures/entity/" + name + "_spirit.png");
    }

    /** How many times such a spirit has been drawn since the game started: the smoke test reads it. */
    public static int drawnFrames() {
        return drawn;
    }
}
