package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Tesla;
import java.util.EnumSet;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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
    /** His sword, in his right arm, and in it the ring at its hilt, a part of its own, so that it can be drawn apart. */
    static final String SWORD = "sword", RING = "ring";
    /** The entity id of the one last drawn, or -1: the smoke test reads it. */
    static int lastDrawn = -1;
    /** That ring grown solid before him while he guards, in place of the hilt's; and whether that last one showed it. */
    private static final String SHIELD = "shield";
    static boolean shieldDrawn;
    private final ModelPart ring, shield;

    public TeslaRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new PlayerModel<>(context.bakeLayer(BleachModelLayers.TESLA), false);
        ring = model.rightArm.getChild(SWORD).getChild(RING);
        shield = model.body.getChild(SHIELD);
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

    @Override
    protected HumanoidModel.ArmPose armPose(ArrancarNpc npc, boolean main) {
        return main && ((Tesla) npc).guarding() ? HumanoidModel.ArmPose.BLOCK : super.armPose(npc, main);
    }

    /** Each drawing of him asks this. */
    @Override
    public ResourceLocation getTextureLocation(ArrancarNpc npc) {
        lastDrawn = npc.getId();
        shieldDrawn = ((Tesla) npc).guarding();
        shield.visible = shieldDrawn;
        ring.visible = !shieldDrawn;
        return SKIN;
    }
}
