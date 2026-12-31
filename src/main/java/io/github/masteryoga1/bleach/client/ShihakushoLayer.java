package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.closet.Closet;
import io.github.masteryoga1.bleach.soul.BodyRecord;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The Shihakushō a Substitute's soul is dressed in while it is out of its body ({@link BodyRecord#LOOK_GARB}): its power's
 * own, no item, so it is only drawn. Each piece, the kosode, the hakama and the waraji, shows where the soul wears nothing
 * itself, as the item of it would look. Whoever sees the soul at all sees it.
 */
public final class ShihakushoLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation OUTER = BleachMod.id("textures/models/armor/shihakusho_layer_1.png");
    public static final ResourceLocation INNER = BleachMod.id("textures/models/armor/shihakusho_layer_2.png");

    /** Kosode drawn since the game started, one for each soul in each frame, for the smoke test. */
    private static int drawn;

    private final HumanoidArmorModel<AbstractClientPlayer> outer, inner;

    /** @param slim whether it is on the renderer of the slim-armed model */
    public ShihakushoLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                           EntityModelSet models, boolean slim) {
        super(parent);
        outer = new HumanoidArmorModel<>(models.bakeLayer(
                slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR));
        inner = new HumanoidArmorModel<>(models.bakeLayer(
                slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR));
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if ((ClientSouls.appearance(player).bodyLook() & BodyRecord.LOOK_GARB) == 0 || player.isInvisible()) {
            return;
        }
        // In the order the game draws armour, so a piece hides what it hides as an item.
        if (Closet.seen(player, EquipmentSlot.CHEST).isEmpty()) {
            drawn++;
            HumanoidArmorModel<AbstractClientPlayer> kosode = posed(outer);
            kosode.body.visible = kosode.rightArm.visible = kosode.leftArm.visible = true;
            draw(kosode, OUTER, poseStack, buffer, packedLight);
        }
        if (Closet.seen(player, EquipmentSlot.LEGS).isEmpty()) {
            HumanoidArmorModel<AbstractClientPlayer> hakama = posed(inner);
            hakama.body.visible = hakama.rightLeg.visible = hakama.leftLeg.visible = true;
            draw(hakama, INNER, poseStack, buffer, packedLight);
        }
        if (Closet.seen(player, EquipmentSlot.FEET).isEmpty()) {
            HumanoidArmorModel<AbstractClientPlayer> waraji = posed(outer);
            waraji.rightLeg.visible = waraji.leftLeg.visible = true;
            draw(waraji, OUTER, poseStack, buffer, packedLight);
        }
    }

    /** This model in the player's pose, with no part of it showing yet. */
    private HumanoidArmorModel<AbstractClientPlayer> posed(HumanoidArmorModel<AbstractClientPlayer> model) {
        getParentModel().copyPropertiesTo(model);
        model.setAllVisible(false);
        return model;
    }

    private static void draw(HumanoidArmorModel<AbstractClientPlayer> piece, ResourceLocation texture, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight) {
        piece.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(texture)), packedLight,
                OverlayTexture.NO_OVERLAY);
    }

    /** How many kosode have been drawn since the game started, one for each soul in each frame. */
    public static int drawnFrames() {
        return drawn;
    }
}
