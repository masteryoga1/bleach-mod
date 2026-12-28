package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.soul.VisoredMask;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * The nine shapes of a Visored's Hollow mask (see {@link VisoredMask}), each on a 64 by 32 texture of its own. Built in
 * head space as {@link HollowMaskModel} is, so it only has to follow the posed head: the wearer's left is +x, the face is
 * at z -4, and what lies on it stands a pixel off, clear of the hat layer.
 *
 * <p>A shape is a middle, which lies across the face, and what it has on either side. The half mask a takeover forms
 * covers the wearer's left alone, so it leaves the right side's parts out, and its texture clears the right of the
 * middle's. Both sides' parts share one patch of the texture.
 */
public final class VisoredMaskModel extends Model {
    private static final String MIDDLE = "middle", LEFT = "left", RIGHT = "right";
    /** How far a face plate grows past its box, as {@link HollowMaskModel}'s does. */
    private static final CubeDeformation PLATE = new CubeDeformation(0.05F);
    /** How far what sits against a plate grows: less, so that no two faces share a plane. */
    private static final CubeDeformation SET_ON = new CubeDeformation(0.03F);

    private final ModelPart root;
    private final Map<VisoredMask, ModelPart> shapes = new EnumMap<>(VisoredMask.class);

    public VisoredMaskModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        for (VisoredMask mask : VisoredMask.values()) {
            shapes.put(mask, root.getChild(mask.getSerializedName()));
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        for (VisoredMask mask : VisoredMask.values()) {
            PartDefinition shape = mesh.getRoot().addOrReplaceChild(mask.getSerializedName(), CubeListBuilder.create(),
                    PartPose.ZERO);
            PartDefinition middle = shape.addOrReplaceChild(MIDDLE, CubeListBuilder.create(), PartPose.ZERO);
            PartDefinition left = shape.addOrReplaceChild(LEFT, CubeListBuilder.create(), PartPose.ZERO);
            PartDefinition right = shape.addOrReplaceChild(RIGHT, CubeListBuilder.create(), PartPose.ZERO);
            switch (mask) {
                case STRIPED -> skull(middle);
                case PHARAOH -> pharaoh(middle, left, right);
                case LOZENGE -> lozenge(middle);
                case GUARD -> guard(middle, left, right);
                case HORNET -> hornet(middle, left, right);
                case HORNED -> horned(middle);
                case DEMON -> demon(middle, left, right);
                case BEAKED -> beaked(middle);
                case ONI -> oni(middle, left, right);
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** The plain skull: {@link HollowMaskModel}'s plate and shut jaw. */
    private static void skull(PartDefinition middle) {
        middle.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 7.0F, 1.0F, PLATE), PartPose.ZERO);
        middle.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-3.5F, -1.5F, -5.0F, 7.0F, 2.0F, 1.0F, SET_ON), PartPose.ZERO);
    }

    /** A whole face, and a hood over the crown that hangs beside it and down the neck behind. */
    private static void pharaoh(PartDefinition middle, PartDefinition left, PartDefinition right) {
        middle.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 9.0F, 1.0F, PLATE), PartPose.ZERO);
        middle.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(20, 0)
                .addBox(-5.5F, -9.6F, -4.4F, 11.0F, 1.0F, 9.0F, SET_ON), PartPose.ZERO);
        middle.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 10)
                .addBox(-5.5F, -9.6F, 4.6F, 11.0F, 12.0F, 1.0F, PLATE), PartPose.ZERO);
        CubeListBuilder lappet = CubeListBuilder.create().texOffs(24, 10)
                .addBox(-0.5F, 0.0F, -4.0F, 1.0F, 10.0F, 8.0F);
        left.addOrReplaceChild("lappet", lappet, PartPose.offsetAndRotation(5.1F, -8.6F, 0.6F, 0.0F, 0.0F, -0.08F));
        right.addOrReplaceChild("lappet", CubeListBuilder.create().texOffs(24, 10).mirror()
                .addBox(-0.5F, 0.0F, -4.0F, 1.0F, 10.0F, 8.0F),
                PartPose.offsetAndRotation(-5.1F, -8.6F, 0.6F, 0.0F, 0.0F, 0.08F));
    }

    /** Rows of a lozenge, wide at the eyes and a point above the brow and under the chin. */
    private static void lozenge(PartDefinition middle) {
        middle.addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -5.5F, -5.0F, 9.0F, 3.0F, 1.0F, PLATE), PartPose.ZERO);
        int[] at = {20, 36, 48, 56};
        for (int row = 0; row < at.length; row++) {
            int width = 7 - 2 * row;
            for (int side = 0; side < 2; side++) {
                float y = side == 0 ? -6.5F - row : -2.5F + row;
                middle.addOrReplaceChild((side == 0 ? "over_" : "under_") + row, CubeListBuilder.create().texOffs(at[row], 0)
                        .addBox(-width / 2.0F, y, -5.0F, width, 1.0F, 1.0F, SET_ON), PartPose.ZERO);
            }
        }
    }

    /** A flat guard over the whole face, and three bands a side round the head and its ears. */
    private static void guard(PartDefinition middle, PartDefinition left, PartDefinition right) {
        middle.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 9.0F, 1.0F, PLATE), PartPose.ZERO);
        for (int band = 0; band < 3; band++) {
            float y = -8.0F + 3.0F * band;
            left.addOrReplaceChild("band_" + band, CubeListBuilder.create().texOffs(20, 0)
                    .addBox(4.0F, y, -4.4F, 1.0F, 2.0F, 9.0F), PartPose.ZERO);
            right.addOrReplaceChild("band_" + band, CubeListBuilder.create().texOffs(20, 0).mirror()
                    .addBox(-5.0F, y, -4.4F, 1.0F, 2.0F, 9.0F), PartPose.ZERO);
            left.addOrReplaceChild("end_" + band, CubeListBuilder.create().texOffs(40, 0)
                    .addBox(1.0F, y, 4.0F, 4.0F, 2.0F, 1.0F, SET_ON), PartPose.ZERO);
            right.addOrReplaceChild("end_" + band, CubeListBuilder.create().texOffs(40, 0).mirror()
                    .addBox(-5.0F, y, 4.0F, 4.0F, 2.0F, 1.0F, SET_ON), PartPose.ZERO);
        }
    }

    /** A hornet's head: a face that narrows to its jaws, great eyes at the sides, and two feelers. */
    private static void hornet(PartDefinition middle, PartDefinition left, PartDefinition right) {
        middle.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 7.0F, 1.0F, PLATE), PartPose.ZERO);
        middle.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-2.5F, -3.0F, -5.8F, 5.0F, 3.0F, 1.0F, SET_ON), PartPose.ZERO);
        for (int side = 0; side < 2; side++) {
            PartDefinition of = side == 0 ? left : right;
            float out = side == 0 ? 1.0F : -1.0F;
            of.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(20, 0).mirror(side == 1)
                            .addBox(-1.5F, -2.5F, -1.0F, 3.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(3.2F * out, -5.6F, -5.0F, 0.0F, -0.35F * out, 0.3F * out));
            of.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(30, 0).mirror(side == 1)
                            .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(1.7F * out, -0.6F, -5.3F, 0.0F, 0.0F, 0.2F * out));
            PartDefinition feeler = of.addOrReplaceChild("feeler", CubeListBuilder.create().texOffs(34, 0).mirror(side == 1)
                            .addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(1.6F * out, -8.2F, -4.6F, 0.3F, 0.0F, 0.35F * out));
            feeler.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(38, 0).mirror(side == 1)
                            .addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, SET_ON),
                    PartPose.offsetAndRotation(0.0F, -3.7F, 0.0F, 0.8F, 0.0F, 0.2F * out));
        }
    }

    /** The skull with one long horn standing from the middle of the brow. */
    private static void horned(PartDefinition middle) {
        skull(middle);
        PartDefinition horn = middle.addOrReplaceChild("horn", CubeListBuilder.create().texOffs(20, 0)
                .addBox(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -7.2F, -4.6F, 0.75F, 0.0F, 0.0F));
        horn.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(30, 0)
                .addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.8F, 0.0F, -0.25F, 0.0F, 0.0F));
    }

    /** A demon's face as Bali carves it: round eyes that stand out, a broad nose, tusks, and spikes along the top. */
    private static void demon(PartDefinition middle, PartDefinition left, PartDefinition right) {
        middle.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 7.0F, 1.0F, PLATE), PartPose.ZERO);
        middle.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-4.5F, -2.0F, -6.0F, 9.0F, 3.0F, 2.0F, SET_ON), PartPose.ZERO);
        middle.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(28, 0)
                .addBox(-1.5F, -4.0F, -6.5F, 3.0F, 2.0F, 2.0F), PartPose.ZERO);
        middle.addOrReplaceChild("spike", CubeListBuilder.create().texOffs(42, 0)
                .addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(0.0F, -8.4F, -4.5F));
        for (int side = 0; side < 2; side++) {
            PartDefinition of = side == 0 ? left : right;
            float out = side == 0 ? 1.0F : -1.0F;
            of.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(20, 0).mirror(side == 1)
                    .addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F), PartPose.offset(2.5F * out, -5.5F, -5.4F));
            of.addOrReplaceChild("tusk", CubeListBuilder.create().texOffs(38, 0).mirror(side == 1)
                            .addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(3.4F * out, -0.6F, -6.3F, 0.0F, 0.0F, 0.3F * out));
            of.addOrReplaceChild("spike_near", CubeListBuilder.create().texOffs(42, 0).mirror(side == 1)
                            .addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(2.0F * out, -8.4F, -4.5F, 0.0F, 0.0F, 0.2F * out));
            of.addOrReplaceChild("spike_far", CubeListBuilder.create().texOffs(42, 0).mirror(side == 1)
                            .addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(4.0F * out, -8.0F, -4.5F, 0.0F, 0.0F, 0.45F * out));
        }
    }

    /** A whole face with a long beak that bends down, as plague doctors wore. */
    private static void beaked(PartDefinition middle) {
        middle.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 9.0F, 1.0F, PLATE), PartPose.ZERO);
        PartDefinition root = middle.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(20, 0)
                .addBox(-2.5F, -2.0F, -2.0F, 5.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -2.6F, -4.9F, 0.1F, 0.0F, 0.0F));
        PartDefinition length = root.addOrReplaceChild("length", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -1.9F, 0.2F, 0.0F, 0.0F));
        length.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(46, 0)
                .addBox(-0.5F, -1.0F, -3.0F, 1.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.2F, -2.9F, 0.25F, 0.0F, 0.0F));
    }

    /** An oni's face: a heavy brow, a broad jaw with two fangs standing up from it, and two horns. */
    private static void oni(PartDefinition middle, PartDefinition left, PartDefinition right) {
        middle.addOrReplaceChild("face", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -8.5F, -5.0F, 9.0F, 7.0F, 1.0F, PLATE), PartPose.ZERO);
        middle.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 8)
                .addBox(-4.5F, -2.0F, -6.0F, 9.0F, 3.0F, 2.0F, SET_ON), PartPose.ZERO);
        middle.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(20, 0)
                .addBox(-4.5F, -7.6F, -6.0F, 9.0F, 2.0F, 1.0F, SET_ON), PartPose.ZERO);
        middle.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-1.5F, -4.4F, -6.0F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
        for (int side = 0; side < 2; side++) {
            PartDefinition of = side == 0 ? left : right;
            float out = side == 0 ? 1.0F : -1.0F;
            PartDefinition horn = of.addOrReplaceChild("horn", CubeListBuilder.create().texOffs(48, 0).mirror(side == 1)
                            .addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                    PartPose.offsetAndRotation(3.0F * out, -8.0F, -4.4F, 0.1F, 0.0F, 0.5F * out));
            horn.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(56, 0).mirror(side == 1)
                            .addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, 0.0F, 0.0F, -0.45F * out));
            of.addOrReplaceChild("fang", CubeListBuilder.create().texOffs(60, 0).mirror(side == 1)
                    .addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offset(2.6F * out, -1.6F, -6.2F));
        }
    }

    /** Shows this shape alone: whole, or the wearer's left half of it, whose texture clears the right of its middle. */
    public void setup(VisoredMask mask, boolean half) {
        shapes.forEach((shape, part) -> part.visible = shape == mask);
        shapes.get(mask).getChild(RIGHT).visible = !half;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               int colour) {
        root.render(poseStack, buffer, packedLight, packedOverlay, colour);
    }
}
