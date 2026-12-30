package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumSet;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * An Arrancar's second release on the player model: two great wings of two planes each from behind the shoulders, folded
 * back on the ground and beating in the air, a pair of horns that curve out and up, and a long thin tail that sways.
 */
public final class SegundaModel extends Model {
    private static final String JOINT = "joint";
    private static final int TAIL_PIECES = 5;
    /** A horn's piece from the one before it: how wide, how far out it turns, and its place on the texture. */
    private static final float[][] HORN = {{3.0F, 0.95F, 40.0F}, {2.0F, -0.45F, 52.0F}, {1.0F, -0.45F, 60.0F}};
    /** How far back a wing's two pieces are swept when shut, how far it lifts open, how it beats and stirs,
     * and how far its end droops. */
    private static final float SWEEP = 1.05F, BEND = -0.65F, LIFT = 0.25F, BEAT = 0.3F, BEAT_PACE = 0.3F, STIR = 0.05F,
            PACE = 0.07F, DROOP = 0.08F;
    /** How far each piece of the tail bends from the last, the first from hanging. */
    private static final float[] TRAIL = {0.95F, 0.3F, 0.35F, 0.25F, 0.3F};
    private static final float SWAY = 0.06F, LAG = 0.7F, STRIDE = 0.6F, TAPER = 0.88F;

    private final ModelPart horns, back, tail;

    public SegundaModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        horns = root.getChild("horns");
        back = root.getChild("back");
        tail = back.getChild("tail0");
    }

    /** The mesh on its 64 by 32 texture: the horns in the head's frame, the wings and the tail in the body's. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition horns = mesh.getRoot().addOrReplaceChild("horns", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition back = mesh.getRoot().addOrReplaceChild("back", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = horns;
            for (float[] piece : HORN) {
                horn = horn.addOrReplaceChild("horn" + side, CubeListBuilder.create().mirror(side > 0)
                                .texOffs((int) piece[2], 0).addBox(-piece[0] / 2.0F, -5.0F, -piece[0] / 2.0F, piece[0], 5.0F, piece[0]),
                        horn == horns ? PartPose.offsetAndRotation(side * 3.0F, -6.4F, -1.5F, -0.25F, 0.0F, side * piece[1])
                                : PartPose.offsetAndRotation(0.0F, -4.5F, 0.0F, -0.1F, 0.0F, side * piece[1]));
            }
            back.addOrReplaceChild("wing" + side, wing(side, 0, 16.0F), PartPose.offset(side * 1.5F, 2.0F, 2.6F))
                    .addOrReplaceChild(JOINT, wing(side, 16, 20.0F), PartPose.offset(side * 16.0F, 0.0F, 0.0F));
        }
        PartDefinition piece = back;
        for (int i = 0; i < TAIL_PIECES; i++) {
            piece = piece.addOrReplaceChild("tail" + i, CubeListBuilder.create().texOffs(40, 10)
                            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                    i == 0 ? PartPose.offset(0.0F, 10.5F, 1.8F) : PartPose.offset(0.0F, 8.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static CubeListBuilder wing(int side, int u, float wide) {
        return CubeListBuilder.create().mirror(side > 0).texOffs(u, 0)
                .addBox(side > 0 ? 0.0F : -wide, -9.0F, 0.0F, wide, 24.0F, 0.0F, EnumSet.of(Direction.NORTH));
    }

    /**
     * Poses it on the player model as that stands now.
     *
     * @param open  how far the wings are open, from 0 to 1
     * @param horns whether the horns show: not under a helmet
     * @param tail  whether the tail does: not beside one the body has grown
     */
    public void setup(PlayerModel<?> parent, float age, float open, boolean horns, boolean tail) {
        this.horns.copyFrom(parent.head);
        this.horns.visible = horns;
        back.copyFrom(parent.body);
        this.tail.visible = tail;
        float stir = Mth.sin(age * PACE) * STIR, beat = open * BEAT * Mth.sin(age * BEAT_PACE);
        for (int side = -1; side <= 1; side += 2) {
            ModelPart wing = back.getChild("wing" + side), joint = wing.getChild(JOINT);
            wing.resetPose();
            wing.yRot = -side * (SWEEP * (1.0F - open) + 0.2F * open + stir);
            wing.zRot = -side * (open * LIFT + beat);
            joint.resetPose();
            joint.yRot = -side * (BEND * (1.0F - open) + stir);
            // Its end only ever droops, so no gap opens between the two.
            joint.zRot = side * open * DROOP * (1.0F + Mth.sin(age * BEAT_PACE));
        }
        ModelPart piece = this.tail;
        for (int i = 0; i < TAIL_PIECES; i++) {
            piece.xRot = TRAIL[i];
            piece.zRot = i == 0 ? -Mth.sin(parent.rightLeg.xRot * 1.4F) * STRIDE * 0.3F
                    : -Mth.sin(age * PACE - i * LAG) * SWAY * i;
            piece.xScale = piece.zScale = i == 0 ? 1.0F : TAPER;
            piece = i + 1 < TAIL_PIECES ? piece.getChild("tail" + (i + 1)) : piece;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int colour) {
        horns.render(poseStack, buffer, light, overlay, colour);
        back.render(poseStack, buffer, light, overlay, colour);
    }
}
