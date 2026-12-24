package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Tesla;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws Tesla as any Arrancar NPC, slim for want of a jacket's shell, on a model of his own: an NPC's, grown by his hair,
 * the thin band his mask left him, his coat's tails and, in his right hand, his sword, which is no item.
 */
public class TeslaRenderer extends ArrancarNpcRenderer {
    private static final ResourceLocation SKIN = BleachMod.id("textures/entity/tesla.png");
    private static final ResourceLocation HIDE = BleachMod.id("textures/entity/verruga.png");
    /** His sword, in his right arm, and in it the ring at its hilt, a part of its own, so that it can be drawn apart. */
    static final String SWORD = "sword", RING = "ring";
    /** The entity id of the one last drawn, or -1: the smoke test reads it. */
    static int lastDrawn = -1;
    /** So the last one drawn released. */
    static int bruteDrawn = -1;
    /** That ring grown solid before him while he guards, in place of the hilt's; and whether that last one showed it. */
    private static final String SHIELD = "shield";
    static boolean shieldDrawn;
    private final PlayerModel<ArrancarNpc> man, brute;
    private final ModelPart ring, shield;

    public TeslaRenderer(EntityRendererProvider.Context context) {
        super(context);
        man = new PlayerModel<>(context.bakeLayer(BleachModelLayers.TESLA), false);
        brute = new Brute(context.bakeLayer(BleachModelLayers.VERRUGA));
        ring = man.rightArm.getChild(SWORD).getChild(RING);
        shield = man.body.getChild(SHIELD);
    }

    @Override
    public void render(ArrancarNpc npc, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight) {
        model = ((Tesla) npc).released() ? brute : man;
        super.render(npc, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /**
     * No face lies in another's plane: the band goes under the hair at the sides, and the tails hang outside the boots'
     * shells. The sword: a grip, a guard with a spike at each end, the ring, eight pieces about nothing, and the blade.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        root.getChild("head").addOrReplaceChild("hair", CubeListBuilder.create()
                .texOffs(0, 76).addBox(-4.5F, -6.6F, -4.5F, 9.0F, 1.0F, 9.0F, new CubeDeformation(-0.1F))
                .texOffs(0, 64).addBox(-4.5F, -8.0F, 4.2F, 9.0F, 9.0F, 1.0F)
                .texOffs(20, 64).addBox(-5.2F, -7.9F, -1.9F, 1.0F, 6.0F, 6.0F)
                .mirror().addBox(4.2F, -7.9F, -1.9F, 1.0F, 6.0F, 6.0F), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild("tails", CubeListBuilder.create().texOffs(36, 64)
                .addBox(-3.2F, 0.0F, -2.8F, 5.0F, 10.0F, 6.0F, EnumSet.of(Direction.WEST, Direction.SOUTH)), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild("tails", CubeListBuilder.create().texOffs(36, 64)
                .addBox(-1.8F, 0.0F, -2.8F, 5.0F, 10.0F, 6.0F, EnumSet.of(Direction.EAST, Direction.SOUTH)), PartPose.ZERO);
        CubeDeformation thin = new CubeDeformation(-0.15F, 0.0F, 0.0F), spike = new CubeDeformation(-0.1F);
        PartDefinition ring = root.getChild("right_arm").addOrReplaceChild(SWORD, CubeListBuilder.create()
                .texOffs(0, 86).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(4, 86).addBox(-1.0F, -5.0F, -4.5F, 2.0F, 1.0F, 9.0F)
                .texOffs(26, 86).addBox(-0.5F, -7.5F, -4.5F, 1.0F, 5.0F, 1.0F, spike)
                .addBox(-0.5F, -7.5F, 3.5F, 1.0F, 5.0F, 1.0F, spike)
                .texOffs(40, 86).addBox(-0.5F, -22.0F, -2.0F, 1.0F, 10.0F, 4.0F, thin)
                .texOffs(50, 86).addBox(-0.5F, -24.0F, -1.0F, 1.0F, 2.0F, 2.0F, thin),
                PartPose.offsetAndRotation(-1.0F, 9.5F, 0.0F, 1.1F, 0.0F, 0.0F))
                .addOrReplaceChild(RING, CubeListBuilder.create(), PartPose.offset(0.0F, -8.7F, 0.0F));
        for (int i = 0; i < 8; i++) {
            ring.addOrReplaceChild(RING + i, CubeListBuilder.create().texOffs(30, 86)
                    .addBox(-0.5F, -3.8F, -1.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.2F + i % 2 * 0.1F, 0.0F, 0.0F)),
                    PartPose.rotation(i * Mth.PI / 4.0F, 0.0F, 0.0F));
        }
        // Four slabs through one middle, each a little the thicker, clear of the spikes of the sword held up behind it.
        PartDefinition shield = root.getChild("body").addOrReplaceChild(SHIELD, CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 5.0F, -12.5F, 0.0F, Mth.HALF_PI, 0.0F));
        for (int i = 0; i < 4; i++) {
            shield.addOrReplaceChild(SHIELD + i, CubeListBuilder.create().texOffs(0, 100)
                    .addBox(-0.5F, -10.0F, -4.0F, 1.0F, 20.0F, 8.0F, new CubeDeformation(i * 0.05F, 0.0F, 0.14F)),
                    PartPose.rotation(i * Mth.PI / 4.0F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 128);
    }

    /**
     * Released, Verruga: a brute, all hump and arms, on a player's parts, whose outer shells go empty; his head slung low,
     * tusked and crested, and his legs, in his hakama still, a little apart, so that no face lies in another.
     */
    static LayerDefinition createVerruga() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition root = mesh.getRoot();
        for (String shell : List.of("hat", "jacket", "right_sleeve", "left_sleeve", "right_pants", "left_pants")) {
            root.addOrReplaceChild(shell, CubeListBuilder.create(), PartPose.ZERO);
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 21).addBox(-4.0F, -3.5F, -12.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(22, 37).addBox(-3.0F, 0.5F, -15.0F, 6.0F, 3.0F, 3.0F)
                .texOffs(0, 37).addBox(-1.5F, -5.5F, -11.0F, 3.0F, 2.0F, 8.0F), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.5F, -6.0F, -5.0F, 13.0F, 10.0F, 11.0F)
                .texOffs(48, 0).addBox(-6.0F, 2.0F, -4.5F, 12.0F, 11.0F, 9.0F)
                .texOffs(32, 21).addBox(-4.5F, -8.0F, 0.0F, 9.0F, 9.0F, 7.0F), PartPose.ZERO);
        for (int side = -1; side < 2; side += 2) {
            String name = side < 0 ? "right_" : "left_";
            head.addOrReplaceChild(name + "tusk", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(40, 37).addBox(-1.0F, 1.5F, -17.5F, 2.0F, 2.0F, 6.0F)
                    .texOffs(56, 37).addBox(-1.0F, -3.5F, -17.5F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.15F)),
                    PartPose.offset(side * 4.2F, 0.0F, 0.0F));
            root.addOrReplaceChild(name + "arm", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(64, 21).addBox(side * 3.5F - 2.5F, -5.0F, -3.0F, 5.0F, 10.0F, 6.0F)
                    .texOffs(86, 21).addBox(side * 3.5F - 3.0F, 4.0F, -3.5F, 6.0F, 10.0F, 7.0F),
                    PartPose.offset(side * 5.0F, 2.0F, 0.0F));
            root.addOrReplaceChild(name + "leg", CubeListBuilder.create().mirror(side > 0).texOffs(90, 0)
                    .addBox(-3.0F, -2.2F, -3.0F, 6.0F, 14.0F, 6.0F, new CubeDeformation(0.2F)),
                    PartPose.offset(side * 3.3F, 12.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The brute: bent for his charge, his head down and his fists before him; lower, his arms hanging, once it is spent. */
    private static final class Brute extends PlayerModel<ArrancarNpc> {
        Brute(ModelPart root) {
            super(root, false);
        }

        @Override
        public void setupAnim(ArrancarNpc npc, float swing, float swingAmount, float age, float headYaw, float headPitch) {
            boolean spent = ((Tesla) npc).act() == Tesla.SPENT;
            crouching = ((Tesla) npc).act() > Tesla.VERRUGA;
            super.setupAnim(npc, swing, swingAmount, age, headYaw, spent ? 50.0F : crouching ? 30.0F : headPitch);
            float fists = spent ? 0.4F : crouching ? 1.2F : 0.0F;
            rightArm.xRot -= fists;
            leftArm.xRot -= fists;
        }
    }

    @Override
    protected HumanoidModel.ArmPose armPose(ArrancarNpc npc, boolean main) {
        return main && ((Tesla) npc).guarding() ? HumanoidModel.ArmPose.BLOCK : super.armPose(npc, main);
    }

    /** Each drawing of him asks this. */
    @Override
    public ResourceLocation getTextureLocation(ArrancarNpc npc) {
        if (((Tesla) npc).released()) {
            bruteDrawn = npc.getId();
            return HIDE;
        }
        lastDrawn = npc.getId();
        shieldDrawn = ((Tesla) npc).guarding();
        shield.visible = shieldDrawn;
        ring.visible = !shieldDrawn;
        return SKIN;
    }
}
