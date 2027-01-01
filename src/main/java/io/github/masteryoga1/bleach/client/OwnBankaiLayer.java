package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.item.ZanpakutoItem;
import io.github.masteryoga1.bleach.registry.ModComponents;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.zanpakuto.SwordColours;
import io.github.masteryoga1.bleach.zanpakuto.SwordDesign;
import io.github.masteryoga1.bleach.zanpakuto.ZanpakutoStage;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * What is seen of the Bankai of a sword that its wielder made up, past the blade itself: an armour of light, two wings, or a
 * swarm of little blades that fly round it, each in the colour of its power. Like every Bankai's look it is read from the blade
 * in the wielder's own hand alone, and only souls who can see spirits see it.
 */
final class OwnBankaiLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final RenderType ARMOUR = RenderType.entityTranslucentEmissive(BleachMod.id("textures/entity/own_armour.png"));
    private static final RenderType WINGS = RenderType.entityTranslucentEmissive(BleachMod.id("textures/entity/own_wings.png"));
    /** The little blades, how far off they fly, how big each is, and how fast they go round, in degrees a tick. */
    private static final int BLADES = 6;
    private static final float ROUND = 1.25F, SMALL = 0.7F, TURNS = 5.0F;
    /** How many have been drawn since the game started, one for each wielder in each frame, for the smoke test. */
    static int drawn;

    private final HumanoidModel<AbstractClientPlayer> armour;

    OwnBankaiLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        armour = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    }

    /** The colours of a player's own sword in Bankai in its own hand, or null. */
    @Nullable
    static SwordColours worn(Player player) {
        ItemStack held = player.getMainHandItem();
        return held.getItem() instanceof ZanpakutoItem && ZanpakutoItem.blade(held).stage() == ZanpakutoStage.BANKAI
                && ZanpakutoItem.isOwnedBy(held, player.getUUID()) ? held.get(ModComponents.SWORD_COLOURS.get()) : null;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SwordColours own = worn(player);
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (own == null || player.isInvisible() || viewer == null || !SoulLogic.seesSpirits(viewer)) {
            return;
        }
        int colour = 0xFF000000 | own.power();
        if (own.might() == SwordDesign.Might.ARMOUR) {
            getParentModel().copyPropertiesTo(armour);
            armour.renderToBuffer(poseStack, buffer.getBuffer(ARMOUR), packedLight, OverlayTexture.NO_OVERLAY, colour);
        } else if (own.might() == SwordDesign.Might.WINGS) {
            IceWingsLayer.draw(poseStack, buffer.getBuffer(WINGS), packedLight, colour, 0, getParentModel().body,
                    IceWingsLayer.laidDown(player, partialTick), limbSwingAmount, ageInTicks);
        } else if (own.might() == SwordDesign.Might.SWARM) {
            for (int each = 0; each < BLADES; each++) {
                float angle = (ageInTicks * TURNS + each * 360.0F / BLADES) * Mth.DEG_TO_RAD;
                poseStack.pushPose();
                poseStack.translate(ROUND * Mth.cos(angle), 0.35F + 0.12F * Mth.sin(ageInTicks * 0.1F + 2.0F * each), ROUND * Mth.sin(angle));
                // Its point goes first, and it lies flat on its way.
                poseStack.mulPose(Axis.YP.rotation(-angle - Mth.HALF_PI));
                poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(-45.0F));
                poseStack.scale(SMALL, SMALL, SMALL);
                Minecraft.getInstance().getItemRenderer().renderStatic(player.getMainHandItem(), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, poseStack, buffer, player.level(), each);
                poseStack.popPose();
            }
        }
        drawn++;
    }
}
