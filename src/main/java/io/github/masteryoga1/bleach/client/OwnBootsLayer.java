package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.fullbring.FullbringDesign;
import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import io.github.masteryoga1.bleach.soul.OwnFullbrings;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What cherished boots turn into while their soul is drawn out, when their wearer made up a Fullbring of its own
 * ({@link FullbringDesign.Boots}): in place of the boots themselves, on both legs, in three colours, the last of which shines. One
 * grey sheet does for all of them ({@code tools/art/own_fullbring.py}).
 */
public final class OwnBootsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation SHEET = BleachMod.id("textures/entity/own_boots.png");
    private static final String RIGHT = "right", LEFT = "left", MAIN = "main", TRIM = "trim", LIGHT = "light";
    /** As much larger than the leg as boots are, and a little more for what goes about those. */
    private static final CubeDeformation SHOE = new CubeDeformation(1.0F, 1.0F, 1.0F), BAND = new CubeDeformation(1.35F, 0.0F, 1.35F);

    private static ModelPart model;

    OwnBootsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        model = models.bakeLayer(BleachModelLayers.OWN_BOOTS);
    }

    // ---- Their shapes, as the left leg has them: x grows outward, y down from the hip, and z to the back ----

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition leg = mesh.getRoot().addOrReplaceChild(side < 0 ? RIGHT : LEFT, CubeListBuilder.create(), PartPose.ZERO);
            for (FullbringDesign.Boots boots : FullbringDesign.Boots.values()) {
                PartDefinition all = leg.addOrReplaceChild(boots.getSerializedName(), CubeListBuilder.create(), PartPose.ZERO);
                PartDefinition main = all.addOrReplaceChild(MAIN, CubeListBuilder.create(), PartPose.ZERO),
                        trim = all.addOrReplaceChild(TRIM, CubeListBuilder.create(), PartPose.ZERO),
                        light = all.addOrReplaceChild(LIGHT, CubeListBuilder.create(), PartPose.ZERO);
                main.addOrReplaceChild("shoe", box(side, 0, 0, -2.0F, 7.0F, -2.0F, 4.0F, 4.0F, 4.0F, SHOE), PartPose.ZERO);
                main.addOrReplaceChild("toe", box(side, 0, 8, -2.4F, 9.6F, -4.6F, 4.8F, 2.4F, 2.0F, CubeDeformation.NONE), PartPose.ZERO);
                switch (boots) {
                    case GREAVES -> greaves(side, main, trim, light);
                    case WINGED -> winged(side, trim, light);
                    case SKATES -> skates(side, trim, light);
                    case SPRINGS -> springs(side, trim, light);
                    case TALONS -> talons(side, trim, light);
                    case ROCKETS -> rockets(side, main, trim, light);
                }
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A plate up the shin with a horn at the knee, and a line of light down it. */
    private static void greaves(int side, PartDefinition main, PartDefinition trim, PartDefinition light) {
        main.addOrReplaceChild("shin", box(side, 16, 0, -2.5F, 1.5F, -3.4F, 5.0F, 7.0F, 1.0F, CubeDeformation.NONE), PartPose.ZERO);
        trim.addOrReplaceChild("knee", box(side, 30, 0, -1.5F, -4.0F, -0.5F, 3.0F, 5.0F, 1.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 2.0F, -3.4F, 0.35F, 0.0F, 0.0F));
        trim.addOrReplaceChild("band", box(side, 32, 8, -2.0F, 5.4F, -2.0F, 4.0F, 1.2F, 4.0F, BAND), PartPose.ZERO);
        light.addOrReplaceChild("line", box(side, 0, 16, -0.5F, 2.0F, -3.7F, 1.0F, 6.0F, 1.0F, CubeDeformation.NONE), PartPose.ZERO);
    }

    /** Three feathers of light on the outer side, swept back from the ankle. */
    private static void winged(int side, PartDefinition trim, PartDefinition light) {
        trim.addOrReplaceChild("band", box(side, 32, 8, -2.0F, 5.6F, -2.0F, 4.0F, 1.0F, 4.0F, BAND), PartPose.ZERO);
        trim.addOrReplaceChild("root", box(side, 40, 0, 2.9F, 5.8F, -1.0F, 1.0F, 3.0F, 3.0F, CubeDeformation.NONE), PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            light.addOrReplaceChild("feather_" + i, box(side, 0, 16, 0.0F, -1.0F, 0.0F, 0.6F, 2.0F, 8.0F - 1.5F * i, CubeDeformation.NONE),
                    PartPose.offsetAndRotation(side * 3.5F, 6.6F + 0.9F * i, 0.6F, 0.95F - 0.42F * i, side * 0.3F, 0.0F));
        }
    }

    /** A rail on the outer side and three wheels on it. */
    private static void skates(int side, PartDefinition trim, PartDefinition light) {
        trim.addOrReplaceChild("rail", box(side, 32, 16, 3.0F, 9.0F, -4.4F, 0.8F, 1.2F, 9.0F, CubeDeformation.NONE), PartPose.ZERO);
        trim.addOrReplaceChild("band", box(side, 32, 8, -2.0F, 5.6F, -2.0F, 4.0F, 1.0F, 4.0F, BAND), PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            light.addOrReplaceChild("wheel_" + i, box(side, 0, 16, 2.9F, 10.0F, -4.8F + 3.6F * i, 1.4F, 2.4F, 2.4F, CubeDeformation.NONE), PartPose.ZERO);
        }
    }

    /** Coils about the calf, each leaning the other way, and a ring of light under the knee. */
    private static void springs(int side, PartDefinition trim, PartDefinition light) {
        for (int i = 0; i < 3; i++) {
            trim.addOrReplaceChild("coil_" + i, box(side, 32, 8, -2.0F, -0.4F, -2.0F, 4.0F, 0.9F, 4.0F, BAND),
                    PartPose.offsetAndRotation(0.0F, 1.6F + 1.7F * i, 0.0F, i % 2 == 0 ? 0.16F : -0.16F, 0.0F, i % 2 == 0 ? 0.1F : -0.1F));
        }
        light.addOrReplaceChild("ring", box(side, 16, 16, -2.0F, 0.0F, -2.0F, 4.0F, 0.8F, 4.0F, new CubeDeformation(1.6F, 0.0F, 1.6F)), PartPose.ZERO);
        light.addOrReplaceChild("heel", box(side, 0, 16, -1.0F, 9.2F, 2.9F, 2.0F, 2.4F, 1.0F, CubeDeformation.NONE), PartPose.ZERO);
    }

    /** Three claws at the toe and one at the heel, and an eye of light on the instep. */
    private static void talons(int side, PartDefinition trim, PartDefinition light) {
        for (int i = -1; i <= 1; i++) {
            trim.addOrReplaceChild("claw_" + (i + 1), box(side, 32, 0, -0.5F, 0.0F, -3.4F, 1.0F, 1.2F, 4.0F, CubeDeformation.NONE),
                    PartPose.offsetAndRotation(side * 1.7F * i, 10.0F, -4.2F, 0.3F, -0.16F * side * i, 0.0F));
        }
        trim.addOrReplaceChild("spur", box(side, 32, 0, -0.5F, 0.0F, 0.0F, 1.0F, 1.2F, 3.4F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, 9.0F, 2.8F, 0.5F, 0.0F, 0.0F));
        trim.addOrReplaceChild("band", box(side, 32, 8, -2.0F, 5.6F, -2.0F, 4.0F, 1.0F, 4.0F, BAND), PartPose.ZERO);
        light.addOrReplaceChild("eye", box(side, 0, 16, -1.0F, 7.6F, -3.5F, 2.0F, 1.4F, 1.0F, CubeDeformation.NONE), PartPose.ZERO);
    }

    /** A rocket on the outer side with a flame under it. */
    private static void rockets(int side, PartDefinition main, PartDefinition trim, PartDefinition light) {
        main.addOrReplaceChild("tube", box(side, 16, 0, 2.9F, 2.4F, -0.9F, 2.4F, 5.0F, 2.4F, CubeDeformation.NONE), PartPose.ZERO);
        trim.addOrReplaceChild("nose", box(side, 40, 0, 3.4F, 1.0F, -0.4F, 1.4F, 1.4F, 1.4F, CubeDeformation.NONE), PartPose.ZERO);
        trim.addOrReplaceChild("mouth", box(side, 40, 0, 2.7F, 7.4F, -1.1F, 2.8F, 0.9F, 2.8F, CubeDeformation.NONE), PartPose.ZERO);
        trim.addOrReplaceChild("band", box(side, 32, 8, -2.0F, 5.0F, -2.0F, 4.0F, 1.0F, 4.0F, BAND), PartPose.ZERO);
        light.addOrReplaceChild("flame", box(side, 0, 16, 3.2F, 8.3F, -0.6F, 1.8F, 2.0F, 1.8F, CubeDeformation.NONE), PartPose.ZERO);
        light.addOrReplaceChild("tip", box(side, 0, 16, 3.7F, 10.3F, -0.1F, 0.8F, 1.4F, 0.8F, CubeDeformation.NONE), PartPose.ZERO);
    }

    /** A box given as the left side has it, and turned over for the right ({@code side} -1). */
    private static CubeListBuilder box(int side, int u, int v, float x, float y, float z, float w, float h, float d, CubeDeformation growth) {
        return CubeListBuilder.create().mirror(side > 0).texOffs(u, v).addBox(side > 0 ? x : -x - w, y, z, w, h, d, growth);
    }

    // ---- Who wears them ----

    /** How the boots look that this one wears in place of its own, if it does. */
    private static Optional<FullbringDesign.Look> worn(LivingEntity wearer) {
        if (!(wearer instanceof Player player)) {
            return Optional.empty();
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        return OwnFullbrings.isOut(player, boots) && FullbringKind.of(boots).filter(kind -> kind == FullbringKind.FOOTWEAR).isPresent() ? OwnFullbringArt.look(player) : Optional.empty();
    }

    /** Whether what is worn on the feet is not drawn, as these are in its place. */
    public static boolean covers(LivingEntity wearer, EquipmentSlot slot) {
        return slot == EquipmentSlot.FEET && worn(wearer).isPresent();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        // On an invisible player too, as all that is worn is.
        worn(player).ifPresent(look -> {
            model.getChild(RIGHT).copyFrom(getParentModel().rightLeg);
            model.getChild(LEFT).copyFrom(getParentModel().leftLeg);
            lay(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(player, 0.0F), look);
        });
    }

    private static void lay(PoseStack pose, MultiBufferSource buffer, int light, int overlay, FullbringDesign.Look look) {
        for (String side : new String[]{RIGHT, LEFT}) {
            ModelPart leg = model.getChild(side), boots = leg.getChild(look.boots().getSerializedName());
            pose.pushPose();
            leg.translateAndRotate(pose);
            boots.getChild(MAIN).render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(SHEET)), light, overlay, 0xFF000000 | look.main());
            boots.getChild(TRIM).render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(SHEET)), light, overlay, 0xFF000000 | look.trim());
            boots.getChild(LIGHT).render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(SHEET)), LightTexture.FULL_BRIGHT, overlay, 0xFF000000 | look.light());
            pose.popPose();
        }
    }

    /** Draws a pair, its middle here, a pixel of it this big, turned this far. */
    static void show(GuiGraphics graphics, FullbringDesign.Look look, float x, float y, float size, float turned) {
        if (model == null) {
            return;
        }
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 150.0F);
        pose.scale(16.0F * size, 16.0F * size, -16.0F * size);
        pose.mulPose(Axis.XP.rotationDegrees(12.0F));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F + turned));
        pose.translate(0.0F, -6.2F / 16.0F, 0.0F);
        for (int side = -1; side <= 1; side += 2) {
            ModelPart leg = model.getChild(side < 0 ? RIGHT : LEFT);
            leg.resetPose();
            leg.x = side * 3.4F;
        }
        Lighting.setupForEntityInInventory();
        lay(pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, look);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }
}
