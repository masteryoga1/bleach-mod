package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.soul.ArrancarRank;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

/**
 * Draws an Arrancar NPC as a player with wide arms, in the mod's own pale, black-haired placeholder skin, wearing
 * the white uniform as armour (as a player wears it) and holding its sealed blade in the main hand. Its {@link Layer}
 * adds what the creature's soul shows: the hole, the mask remnant and the number tattoo, drawn by the helpers a
 * player's are ({@link SoulLayer}, {@link TattooLayer}). Each is what the creature says of itself
 * ({@link ArrancarNpc#holePlace} and the rest: a plain NPC's from its UUID, a named Espada's hole and spot from his
 * class) or its synced number, so every viewer sees the same. A jacket hides the hole and a tattoo under it by depth,
 * as on a player.
 */
public class ArrancarNpcRenderer extends HumanoidMobRenderer<ArrancarNpc, PlayerModel<ArrancarNpc>> {
    /** The one skin every Arrancar NPC wears, drawn by the art script: bare skin, black hair and dark eyes. */
    public static final ResourceLocation TEXTURE = BleachMod.id("textures/entity/arrancar.png");

    public ArrancarNpcRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        addLayer(new Layer(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(ArrancarNpc npc) {
        return TEXTURE;
    }

    /**
     * Unlike a player's, a mob's model is never told how its arms are posed, so they are set here: the blade held
     * out in the main hand, the other arm empty. The poses follow the main arm, as the held item and the swing do,
     * since a few NPCs are left-handed. Nor is it told when to crouch: a Número kneeling to an Espada stoops as a
     * sneaking player does, from the pose the server syncs (see {@link #getRenderOffset}).
     */
    @Override
    public void render(ArrancarNpc npc, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        PlayerModel<ArrancarNpc> model = getModel();
        HumanoidModel.ArmPose main = armPose(npc, true), other = armPose(npc, false);
        boolean right = npc.getMainArm() == HumanoidArm.RIGHT;
        model.rightArmPose = right ? main : other;
        model.leftArmPose = right ? other : main;
        model.crouching = npc.isCrouching();
        super.render(npc, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** Whether what this NPC holds is drawn, and its arm posed to hold it: always, unless a renderer says otherwise. */
    protected boolean showsHeld(ArrancarNpc npc) {
        return true;
    }

    /** How its main arm or its other is posed: the main holding what is drawn held ({@link #showsHeld}), else empty. */
    protected HumanoidModel.ArmPose armPose(ArrancarNpc npc, boolean main) {
        return main && !npc.getMainHandItem().isEmpty() && showsHeld(npc) ? HumanoidModel.ArmPose.ITEM
                : HumanoidModel.ArmPose.EMPTY;
    }

    /** A kneeling Número is drawn lower by as much as a sneaking player is, so its feet stay on the ground as it stoops. */
    @Override
    public Vec3 getRenderOffset(ArrancarNpc npc, float partialTick) {
        return npc.isCrouching()
                ? new Vec3(0.0, npc.getScale() * -2.0F / 16.0, 0.0)
                : super.getRenderOffset(npc, partialTick);
    }

    /**
     * What an Arrancar NPC's soul shows on the outside, in this order: its hole at its place, the remnant of its mask
     * in its shape, if it has one of the shared shapes (never cracked, as nothing breaks an NPC's), and the number it
     * is tattooed with, if any, on its spot. Clothing covers the hole and the tattoo by depth.
     */
    static final class Layer extends RenderLayer<ArrancarNpc, PlayerModel<ArrancarNpc>> {
        private final HollowMaskModel mask;

        Layer(RenderLayerParent<ArrancarNpc, PlayerModel<ArrancarNpc>> parent, EntityModelSet models) {
            super(parent);
            this.mask = new HollowMaskModel(models.bakeLayer(BleachModelLayers.HOLLOW_PLAYER_MASK));
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ArrancarNpc npc, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (npc.isInvisible()) {
                return;
            }
            PlayerModel<ArrancarNpc> model = getParentModel();
            int overlay = LivingEntityRenderer.getOverlayCoords(npc, 0.0F);
            int hole = npc.holePlace();
            if (hole >= 0) {
                SoulLayer.renderHole(model, poseStack, buffer, packedLight, overlay, hole);
            }
            // Anything worn on the head (a helmet or a skull given by command) sits where the remnant is, as on a player.
            int shape = npc.remnantShape();
            if (shape >= 0 && npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                SoulLayer.renderFragment(mask, model.getHead(), poseStack, buffer, packedLight, overlay, shape, false);
            }
            int number = npc.tattooNumber();
            ArrancarRank.Spot spot = npc.tattooSpot();
            if (number > 0 && spot != null) {
                TattooLayer.draw(poseStack, buffer, packedLight, overlay, model, false, spot, number, TattooLayer.INK);
            }
        }
    }
}
