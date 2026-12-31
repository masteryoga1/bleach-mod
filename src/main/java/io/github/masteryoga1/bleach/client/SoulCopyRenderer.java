package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.SoulCopy;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * A copy of a soul: a body of the soul's size in the soul's own skin ({@link #skin}), wide or slim as that is, and what it
 * holds and wears drawn by the game's own layers. What tells it from the soul is its eyes ({@link #EYES}), with no name over
 * it and nothing of the skin's second layer.
 */
public final class SoulCopyRenderer extends HumanoidMobRenderer<SoulCopy, PlayerModel<SoulCopy>> {
    /**
     * Blank white eyes with four black marks round each, in the skin's layout and clear elsewhere: every skin has its face at
     * the same place, so they lie over any. A helmet, a head or a block worn may hide them, as it hides a player's.
     */
    static final ResourceLocation EYES = BleachMod.id("textures/entity/soul_copy_eyes.png");
    private static int lastDrawn = -1;
    private final PlayerModel<SoulCopy> wide, slim;

    public SoulCopyRenderer(EntityRendererProvider.Context context) {
        super(context, oneLayer(context, false), 0.5F);
        wide = getModel();
        slim = oneLayer(context, true);
        // The one armour does for both: a slim player's is the same mesh, posed on the arms of the model drawn.
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new ExtrasLayer<>(this, context.getModelSet()));
        addLayer(new EyesLayer(this));
    }

    /** A player's model, wide or slim, that never shows the skin's second layer. */
    private static PlayerModel<SoulCopy> oneLayer(EntityRendererProvider.Context context, boolean slim) {
        PlayerModel<SoulCopy> model =
                new PlayerModel<>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        for (ModelPart part : List.of(model.hat, model.jacket, model.leftSleeve, model.rightSleeve, model.leftPants,
                model.rightPants)) {
            part.visible = false;
        }
        return model;
    }

    /**
     * The skin of the soul it is a copy of, by the rule the game draws that player by. The player list holds everyone on the
     * server, in sight or not. It gives the default skin of the soul's id until the soul's own has loaded, and for good in an
     * offline world; a soul that has logged out is not on it, and its copy turns to that same default.
     */
    private static PlayerSkin skin(SoulCopy copy) {
        return skin(copy.soulId().orElse(copy.getUUID()));
    }

    /** The same for this soul's id. */
    static PlayerSkin skin(UUID soul) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo listed = connection == null ? null : connection.getPlayerInfo(soul);
        return listed == null ? DefaultPlayerSkin.get(soul) : listed.getSkin();
    }

    @Override
    public ResourceLocation getTextureLocation(SoulCopy copy) {
        return skin(copy).texture();
    }

    @Override
    public void render(SoulCopy copy, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        model = skin(copy).model() == PlayerSkin.Model.SLIM ? slim : wide;
        super.render(copy, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** At a player's size: the game would draw a mob in this model a fifteenth larger. */
    @Override
    protected void scale(SoulCopy copy, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** The id of the copy whose eyes were last drawn, or -1: the smoke test reads it. */
    static int lastDrawn() {
        return lastDrawn;
    }

    /** {@link #EYES} on the body as it is posed, in the light it stands in. */
    private static final class EyesLayer extends RenderLayer<SoulCopy, PlayerModel<SoulCopy>> {
        EyesLayer(RenderLayerParent<SoulCopy, PlayerModel<SoulCopy>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, SoulCopy copy, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!copy.isInvisible()) {
                renderColoredCutoutModel(getParentModel(), EYES, poseStack, buffer, packedLight, copy, -1);
                lastDrawn = copy.getId();
            }
        }
    }
}
