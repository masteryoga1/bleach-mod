package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Kushanada;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A warden of Hell, at a quarter of its size: a barrel of ribs on four legs, a chest of ribs standing up from its front
 * with a great horned skull before it, two long arms, an iron collar with broken chains and iron on its right shoulder.
 */
public final class KushanadaModel extends HierarchicalModel<Kushanada> {
    /** How much larger than its mesh it is drawn. */
    static final float SCALE = 4.0F;
    /** Ticks its jaws and its foot take to come down. */
    private static final float STRIKE_TICKS = 3.0F;

    private final ModelPart root, frame, torso, head, jaw, rightArm, leftArm, tail;
    private final ModelPart[] legs = new ModelPart[4], shins = new ModelPart[4];

    public KushanadaModel(ModelPart root) {
        this.root = root;
        frame = root.getChild("frame");
        torso = frame.getChild("torso");
        head = torso.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = torso.getChild("right_arm");
        leftArm = torso.getChild("left_arm");
        tail = frame.getChild("tail");
        for (int i = 0; i < 4; i++) {
            legs[i] = frame.getChild("leg_" + i);
            shins[i] = legs[i].getChild("shin");
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition frame = mesh.getRoot().addOrReplaceChild("frame", CubeListBuilder.create(), PartPose.ZERO);
        frame.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 2.0F, -8.0F, 10.0F, 7.0F, 16.0F)
                .texOffs(66, 39).addBox(-0.5F, -1.5F, -2.0F, 1.0F, 4.0F, 2.0F).addBox(-0.5F, -1.0F, 2.0F, 1.0F, 4.0F, 2.0F)
                .addBox(-0.5F, -0.5F, 6.0F, 1.0F, 4.0F, 2.0F), PartPose.ZERO);
        frame.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(72, 39)
                .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 12.0F), PartPose.offset(0.0F, 4.0F, 7.5F));
        // The front pair first, the right leg of each pair first.
        for (int i = 0; i < 4; i++) {
            PartDefinition leg = frame.addOrReplaceChild("leg_" + i, CubeListBuilder.create().texOffs(56, 23)
                            .addBox(-2.0F, -1.5F, -2.0F, 4.0F, 8.0F, 4.0F),
                    PartPose.offset(i % 2 == 0 ? -5.0F : 5.0F, 9.0F, i < 2 ? -5.5F : 6.0F));
            leg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(72, 23).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F)
                    .texOffs(98, 23).addBox(-1.5F, -1.5F, -1.7F, 3.0F, 3.0F, 3.0F)
                    .texOffs(80, 23).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 7.0F, 0.0F));
        }
        PartDefinition torso = frame.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(52, 0)
                .addBox(-5.0F, -10.0F, -3.0F, 10.0F, 9.0F, 6.0F, new CubeDeformation(0.0F, 0.5F, 0.0F)),
                PartPose.offset(0.0F, 4.0F, -6.0F));
        torso.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 51).addBox(-4.5F, -11.5F, -3.5F, 9.0F, 2.0F, 7.0F)
                .texOffs(32, 51).addBox(-3.0F, -10.0F, -4.2F, 1.0F, 12.0F, 1.0F).addBox(2.5F, -10.0F, -4.2F, 1.0F, 9.0F, 1.0F),
                PartPose.ZERO);
        torso.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(40, 39).addBox(-3.5F, -3.0F, -3.5F, 6.0F, 4.0F, 7.0F)
                .texOffs(66, 39).addBox(-2.5F, -6.5F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.offset(-6.0F, -8.5F, 0.0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 23)
                .addBox(-4.0F, -7.5F, -7.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -11.0F, -1.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(32, 23).addBox(-3.0F, 0.0F, -5.5F, 6.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 0.5F, -1.0F));
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            // Horns sweep out and back from the brow, their tips up.
            PartDefinition horn = head.addOrReplaceChild(i == 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                    .texOffs(100, 39).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 3.5F, -6.0F, -1.0F, -0.55F, 0.0F, side * 1.0F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(108, 39).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -4.7F, 0.0F, 0.2F, 0.0F, side * -0.9F));
            PartDefinition arm = torso.addOrReplaceChild(i == 0 ? "right_arm" : "left_arm", CubeListBuilder.create()
                    .texOffs(98, 23).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F)
                    .texOffs(0, 39).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offset(side * 6.5F, -8.0F, 0.0F));
            PartDefinition forearm = arm.addOrReplaceChild("forearm", CubeListBuilder.create()
                    .texOffs(8, 39).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F)
                    .texOffs(16, 39).addBox(-1.5F, 8.5F, -1.5F, 3.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 7.5F, 0.0F, -0.35F, 0.0F, 0.0F));
            for (int claw = 0; claw < 3; claw++) {
                forearm.addOrReplaceChild("claw_" + claw, CubeListBuilder.create().texOffs(28, 39)
                        .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                        PartPose.offsetAndRotation(claw * 1.2F - 1.2F, 10.2F, claw == 1 ? -1.2F : -0.6F, -0.3F, 0.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Kushanada warden, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float stride = limbSwing * 0.22F, reach = Math.min(1.0F, limbSwingAmount * 1.6F) * 0.5F;
        for (int i = 0; i < 4; i++) {
            // Each foot with the one across from it.
            float beat = Mth.cos(stride + (i == 0 || i == 3 ? 0.0F : Mth.PI));
            float lift = Math.max(0.0F, -Mth.sin(stride + (i == 0 || i == 3 ? 0.0F : Mth.PI)));
            legs[i].xRot = beat * reach - (i < 2 ? 0.12F : -0.12F);
            shins[i].xRot = lift * reach * 1.4F + (i < 2 ? 0.12F : -0.12F);
        }
        float breath = Mth.sin(ageInTicks * 0.06F);
        head.yRot = Mth.clamp(netHeadYaw, -50.0F, 50.0F) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(headPitch, -20.0F, 40.0F) * Mth.DEG_TO_RAD * 0.7F;
        jaw.xRot = 0.12F + breath * 0.05F;
        torso.xRot = 0.1F + breath * 0.02F;
        rightArm.xRot = -0.2F + breath * 0.05F + Mth.cos(stride) * reach * 0.5F;
        leftArm.xRot = -0.2F - breath * 0.05F - Mth.cos(stride) * reach * 0.5F;
        rightArm.zRot = 0.12F;
        leftArm.zRot = -0.12F;
        tail.xRot = -0.35F;
        tail.yRot = Mth.sin(ageInTicks * 0.05F) * 0.25F;

        Kushanada.Act act = warden.act();
        float age = warden.actAge() + ageInTicks - (int) ageInTicks;
        // How far its blow is drawn back, then how far it has come down, easing off to the act's end.
        float drawn = act.strikes == 0 ? 0.0F : ease(age / (act.strikes * 0.6F)) * (1.0F - ease((age - act.strikes) / STRIKE_TICKS));
        float down = act.strikes == 0 ? 0.0F : ease((age - act.strikes) / STRIKE_TICKS)
                * (1.0F - ease((age - act.strikes - STRIKE_TICKS) / (act.ticks - act.strikes - STRIKE_TICKS)));
        switch (act) {
            case STOMP -> {
                legs[0].xRot += -1.5F * drawn - 0.2F * down;
                shins[0].xRot += 1.1F * drawn;
                torso.xRot -= 0.25F * drawn;
                frame.zRot = 0.06F * drawn;
            }
            case BITE -> {
                torso.xRot += -0.45F * drawn + 0.95F * down;
                head.xRot += -0.35F * drawn + 0.35F * down;
                jaw.xRot += 0.75F * drawn;
                rightArm.xRot += -0.9F * drawn;
                leftArm.xRot += -0.9F * drawn;
            }
            case KNEEL -> {
                float low = ease(age / 8.0F) * (1.0F - ease((age - act.ticks + 12.0F) / 12.0F));
                frame.y += 6.5F * low;
                for (int i = 0; i < 4; i++) {
                    legs[i].xRot = Mth.lerp(low, legs[i].xRot, i < 2 ? -1.15F : 0.95F);
                    shins[i].xRot = Mth.lerp(low, shins[i].xRot, i < 2 ? 2.2F : -1.7F);
                }
                torso.xRot += 0.55F * low;
                head.xRot += 0.25F * low;
                jaw.xRot += 0.3F * low;
                rightArm.xRot -= 0.9F * low;
                leftArm.xRot -= 0.9F * low;
            }
            default -> { }
        }
    }

    private static float ease(float part) {
        float at = Mth.clamp(part, 0.0F, 1.0F);
        return at * at * (3.0F - 2.0F * at);
    }
}
