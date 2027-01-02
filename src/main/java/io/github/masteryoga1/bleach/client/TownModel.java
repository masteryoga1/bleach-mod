package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.SparringShinigami;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.entity.TownLook.Part;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/** Somebody of Karakura Town: a player's body on a sheet of 128 by 96, with the hair and clothes of their {@link TownLook}. */
public final class TownModel<T extends Mob & TownLook.Wearer> extends PlayerModel<T> {
    /** Whether the one drawn last danced, which the next must not keep. */
    private boolean danced;

    public TownModel(ModelPart root) {
        super(root, false);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        PartDefinition head = mesh.getRoot().getChild("head"), body = mesh.getRoot().getChild("body");
        add(head, Part.HAIR, cubes().texOffs(64, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 5.0F, 9.0F), PartPose.ZERO);
        add(head, Part.LONG, cubes().texOffs(64, 14).addBox(-4.5F, 0.0F, 0.0F, 9.0F, 10.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 3.0F, 0.08F, 0.0F, 0.0F));
        add(head, Part.TAIL, cubes().texOffs(88, 14).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, 4.6F, 0.35F, 0.0F, 0.0F));
        add(head, Part.SPIKES, cubes().texOffs(64, 28).addBox(-3.5F, -11.4F, -3.6F, 7.0F, 4.0F, 7.0F), PartPose.ZERO);
        add(head, Part.AFRO, cubes().texOffs(0, 64).addBox(-6.5F, -13.0F, -5.4F, 13.0F, 9.0F, 13.0F), PartPose.ZERO);
        add(head, Part.BRIM, cubes().texOffs(64, 72).addBox(-6.5F, -5.9F, -6.5F, 13.0F, 1.0F, 13.0F), PartPose.ZERO);
        add(head, Part.GLASSES, cubes().texOffs(100, 0).addBox(-4.0F, -4.6F, -4.7F, 8.0F, 2.0F, 1.0F), PartPose.ZERO);
        add(body, Part.SKIRT, cubes().texOffs(64, 40).addBox(-5.0F, 9.5F, -3.0F, 10.0F, 7.0F, 6.0F), PartPose.ZERO);
        add(body, Part.COAT, cubes().texOffs(64, 54).addBox(-4.5F, 11.0F, -2.5F, 9.0F, 10.0F, 5.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static void add(PartDefinition to, Part part, CubeListBuilder cubes, PartPose pose) {
        to.addOrReplaceChild(part.key(), cubes, pose);
    }

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create();
    }

    @Override
    public void setupAnim(T one, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        if (danced) {
            EmotePose.rest(this);
        }
        super.setupAnim(one, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (Part part : Part.values()) {
            (part == Part.SKIRT || part == Part.COAT ? body : head).getChild(part.key()).visible = one.look().has(part);
        }
        switch (one.look().stance()) {
            case FOLDED -> arms(-0.95F, 0.75F, 0.0F);
            // His arms crossed before his chest, his hands at his shoulders: the spirits are always with him.
            case CROSSED -> arms(-1.75F, 0.85F, -0.25F);
            case POCKETS -> arms(-0.12F, 0.0F, -0.16F);
            // One hand about the rod, out over the water.
            case FISHES -> {
                rightArm.xRot = -0.9F + 0.04F * Mth.sin(ageInTicks * 0.05F);
                rightArm.yRot = -0.1F;
                rightArm.zRot = 0.0F;
            }
            default -> {
            }
        }
        if (one instanceof SparringShinigami fighter && fighter.telling()) {
            // An art is on its way: one arm up, the other held out before them.
            rightArm.xRot = -2.7F + 0.08F * Mth.sin(ageInTicks * 0.9F);
            leftArm.xRot = -1.2F;
        }
        danced = DanceGuests.pose(this, one, Mth.frac(ageInTicks));
        EmotePose.follow(this);
    }

    /** Both arms, raised so far, turned inwards and held away from the body. */
    private void arms(float raised, float inwards, float away) {
        rightArm.xRot = raised;
        leftArm.xRot = raised;
        rightArm.yRot = -inwards;
        leftArm.yRot = inwards;
        rightArm.zRot = -away;
        leftArm.zRot = away;
    }
}
