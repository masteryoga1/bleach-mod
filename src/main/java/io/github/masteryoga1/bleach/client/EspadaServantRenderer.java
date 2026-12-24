package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.entity.EspadaServant;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Szayelaporro's two servants, each in a skin of its own: the player's shape in a child's proportions with a round body, and
 * Lumina's hair in a tail each side of the head or Verona's in one short one behind it.
 */
public final class EspadaServantRenderer extends MobRenderer<EspadaServant, HumanoidModel<EspadaServant>> {
    private static final int[] LAST_DRAWN = {-1, -1};

    public EspadaServantRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(BleachModelLayers.ESPADA_SERVANT)), 0.3F);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-5.0F, 0.0F, -4.0F, 10.0F, 12.0F, 8.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
        head.addOrReplaceChild("tails", CubeListBuilder.create().texOffs(32, 0).addBox(-7.0F, -7.0F, 0.0F, 3.0F, 7.0F, 3.0F)
                .mirror().addBox(4.0F, -7.0F, 0.0F, 3.0F, 7.0F, 3.0F), PartPose.ZERO);
        head.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(44, 0)
                .addBox(-1.0F, -7.0F, 4.0F, 2.0F, 3.0F, 2.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Each drawing asks this once it has told the model the entity's age, which is no child's, and before it poses it. */
    @Override
    protected void scale(EspadaServant servant, PoseStack poseStack, float partialTick) {
        boolean verona = servant.isVerona();
        getModel().young = true;
        getModel().head.getChild("tails").visible = !verona;
        getModel().head.getChild("tail").visible = verona;
        LAST_DRAWN[verona ? 1 : 0] = servant.getId();
    }

    /** The id of the Verona, or the Lumina, last drawn, or -1: the smoke test reads it. */
    static int lastDrawn(boolean verona) {
        return LAST_DRAWN[verona ? 1 : 0];
    }

    @Override
    public ResourceLocation getTextureLocation(EspadaServant servant) {
        return BleachMod.id("textures/entity/" + (servant.isVerona() ? "verona.png" : "lumina.png"));
    }
}
