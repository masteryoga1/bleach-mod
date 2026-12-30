package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A Visored's Hollow whole, worn over the player model: a chalk-white head under two long horns that bend forward, a bare
 * white chest with a hole through it, white hands, and tufts of red fur at the neck, wrists and ankles, as Ichigo's had.
 * Its long hair is a model of its own ({@link #createMane}), on a texture of its own, so that it alone takes a colour.
 */
final class FullHollowModel extends Model {
    private static final String[] LIMBS = {"right_arm", "left_arm", "right_leg", "left_leg"};
    /** A horn's piece from the one before it: how wide, how long, how far it bends forward and turns out, its texture. */
    private static final float[][] HORN = {{3.0F, 4.0F, 0.55F, 1.05F, 32.0F}, {2.0F, 5.0F, 0.75F, -0.1F, 44.0F},
            {2.0F, 5.0F, 0.3F, -0.5F, 52.0F}, {1.0F, 4.0F, -0.35F, -0.3F, 60.0F}};
    /** Over a Bankai's coat, which is over a chestplate. */
    private static final CubeDeformation OVER = new CubeDeformation(1.15F), HEAD = new CubeDeformation(0.55F),
            HAND = new CubeDeformation(0.3F), CUFF = new CubeDeformation(1.2F, 0.3F, 1.2F),
            ANKLE = new CubeDeformation(1.12F, 0.3F, 1.12F), HAIR = new CubeDeformation(0.8F);
    /** How the hair sways and how far it swings out behind a runner. */
    private static final float PACE = 0.09F, SWAY = 0.04F, HANG = 0.12F, STREAM = 0.55F;

    private final ModelPart root;

    FullHollowModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
    }

    /** All but the hair, on its 64 by 64 texture; every part in the frame of the body's part it goes with. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, HEAD), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head;
            for (float[] piece : HORN) {
                float wide = piece[0], back = horn == head ? 0.0F : 0.4F;
                horn = horn.addOrReplaceChild("horn" + side, CubeListBuilder.create().mirror(side > 0)
                                .texOffs((int) piece[4], 0).addBox(-wide / 2.0F, -piece[1], -wide / 2.0F, wide, piece[1], wide),
                        PartPose.offsetAndRotation(horn == head ? side * 3.6F : 0.0F, horn == head ? -6.6F : -piece[1] + back,
                                horn == head ? -1.0F : 0.0F, piece[2], 0.0F, side * piece[3]));
            }
        }
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 7.0F, 4.0F, OVER)
                .texOffs(0, 28).addBox(-5.0F, -1.2F, -3.0F, 10.0F, 3.0F, 6.0F, new CubeDeformation(0.9F)), PartPose.ZERO);
        for (int i = 0; i < LIMBS.length; i++) {
            boolean arm = i < 2;
            // A wide arm is not centred on its shoulder; setup moves these for a slim one.
            float x = !arm ? -2.0F : i == 0 ? -3.0F : -1.0F;
            CubeListBuilder limb = CubeListBuilder.create().mirror(i % 2 == 1).texOffs(32, 28)
                    .addBox(x, arm ? 6.0F : 9.0F, -2.0F, 4.0F, 2.0F, 4.0F, arm ? CUFF : ANKLE);
            if (arm) {
                limb.texOffs(24, 16).addBox(x, 7.0F, -2.0F, 4.0F, 3.0F, 4.0F, HAND);
            }
            root.addOrReplaceChild(LIMBS[i], limb, PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The hair, on its own 64 by 64 texture: over the head, down the back to the hips, and before each shoulder. */
    static LayerDefinition createMane() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, HAIR), PartPose.ZERO);
        head.addOrReplaceChild("back0", CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-4.5F, 0.0F, -0.5F, 9.0F, 8.0F, 2.0F, new CubeDeformation(0.3F)), PartPose.offset(0.0F, -5.0F, 4.6F))
                .addOrReplaceChild("back1", CubeListBuilder.create().texOffs(22, 16)
                        .addBox(-5.0F, 0.0F, -0.5F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 7.4F, 0.2F))
                .addOrReplaceChild("back2", CubeListBuilder.create().texOffs(0, 27)
                        .addBox(-4.5F, 0.0F, 0.0F, 9.0F, 8.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 8.6F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild("lock" + side, CubeListBuilder.create().mirror(side > 0).texOffs(46, 16)
                    .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.15F)),
                    PartPose.offset(side * 4.4F, -3.5F, -2.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Poses all but the hair on the body's model as that stands now; no head nor horns under a helmet. */
    void setup(PlayerModel<?> parent, boolean bareHead, boolean slim) {
        root.getChild("head").copyFrom(parent.head);
        root.getChild("head").visible = bareHead;
        root.getChild("body").copyFrom(parent.body);
        ModelPart[] limbs = {parent.rightArm, parent.leftArm, parent.rightLeg, parent.leftLeg};
        for (int i = 0; i < limbs.length; i++) {
            root.getChild(LIMBS[i]).copyFrom(limbs[i]);
        }
        if (slim) {
            root.getChild(LIMBS[0]).x += 0.5F;
            root.getChild(LIMBS[1]).x -= 0.5F;
        }
    }

    /** Poses the hair: it hangs down whichever way the head looks, sways, and streams out behind a runner. */
    void setupMane(PlayerModel<?> parent, float age, float stride) {
        ModelPart head = root.getChild("head");
        head.copyFrom(parent.head);
        float down = -parent.head.xRot, stream = HANG + STREAM * Mth.clamp(stride, 0.0F, 1.0F);
        ModelPart piece = head;
        for (int i = 0; i < 3; i++) {
            piece = piece.getChild("back" + i);
            // Never into the back, however far up the head looks.
            piece.xRot = i == 0 ? Math.max(down * 0.9F, -0.1F) + stream + Mth.sin(age * PACE) * SWAY
                    : (i == 1 ? -0.05F : 0.06F) + Mth.sin(age * PACE - i) * SWAY;
            piece.zRot = Mth.sin(age * PACE * 0.7F - i) * SWAY;
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelPart lock = head.getChild("lock" + side);
            lock.xRot = down + stream * 0.4F + Mth.sin(age * PACE + side) * SWAY;
            lock.zRot = -side * 0.06F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int colour) {
        root.render(poseStack, buffer, light, overlay, colour);
    }
}
