package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.soul.HollowDesign;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/**
 * What a Hollow that somebody made up is put together from ({@link HollowDesign}): the masks, the horns and other bones, and what
 * hangs behind, each on a sheet of its own that {@code tools/art/own_hollow.py} draws in greys. What the head wears is built in
 * head space, as {@link HollowMaskModel} is, with the same plate and jaw; the rest is measured from the top of the body. The
 * wearer's left is +x; a box that leans by a positive turn about z tips its top to the left, and by one about x forward.
 */
final class OwnHollowModel {
    private static final float JAW_SHUT_Y = -1.5F, JAW_OPEN_Y = 0.0F, JAW_OPEN_X_ROT = -0.35F;
    private static final CubeDeformation PLATE_GROWTH = new CubeDeformation(0.05F), JAW_GROWTH = new CubeDeformation(0.03F);
    private static final Set<Direction> ONE_SIDE = EnumSet.of(Direction.NORTH);

    /** The masks, with a group named as each for what only that one has; the plate they share, all that is painted or cracked; the rest. */
    final ModelPart mask, plate, bones, behind;

    OwnHollowModel(EntityModelSet models) {
        mask = models.bakeLayer(BleachModelLayers.OWN_HOLLOW_MASK);
        plate = mask.getChild("plate");
        bones = models.bakeLayer(BleachModelLayers.OWN_HOLLOW_BONES);
        behind = models.bakeLayer(BleachModelLayers.OWN_HOLLOW_BEHIND);
    }

    static String name(Enum<?> part) {
        return part.name().toLowerCase(Locale.ROOT);
    }

    /** Shows the whole mask of this shape, its jaw hanging open or shut. */
    void setMask(HollowDesign.Mask shape, boolean jawOpen) {
        mask.getAllParts().skip(1).forEach(part -> part.visible = true);
        mask.getChild("side").visible = false;
        ModelPart jaw = mask.getChild("jaw");
        for (HollowDesign.Mask other : HollowDesign.Mask.values()) {
            mask.getChild(name(other)).visible = other == shape;
            jaw.getChild(name(other)).visible = other == shape;
        }
        jaw.y = jawOpen ? JAW_OPEN_Y : JAW_SHUT_Y;
        jaw.xRot = jawOpen ? JAW_OPEN_X_ROT : 0.0F;
    }

    /** Shows only what an Arrancar keeps of this mask: its jaw, or the left side of it. */
    void setRest(HollowDesign.Mask shape, boolean jaw) {
        setMask(shape, false);
        mask.getChild("plate").visible = false;
        mask.getChild(name(shape)).visible = false;
        mask.getChild("jaw").visible = jaw;
        mask.getChild("side").visible = !jaw;
    }

    // ---- The masks, on a sheet of 64 by 32 ----

    static LayerDefinition createMasks() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("plate", box(0, 0, -4.5F, -8.5F, -5.0F, 9.0F, 7.0F, 1.0F, PLATE_GROWTH), PartPose.ZERO);
        // The left third of the same plate, with what is carved there.
        root.addOrReplaceChild("side", box(6, 0, 1.5F, -8.5F, -5.0F, 3.0F, 7.0F, 1.0F, PLATE_GROWTH), PartPose.ZERO);
        PartDefinition jaw = root.addOrReplaceChild("jaw", box(0, 8, -3.5F, 0.0F, -1.0F, 7.0F, 2.0F, 1.0F, JAW_GROWTH),
                PartPose.offset(0.0F, JAW_SHUT_Y, -4.0F));
        for (HollowDesign.Mask shape : HollowDesign.Mask.values()) {
            PartDefinition own = root.addOrReplaceChild(name(shape), CubeListBuilder.create(), PartPose.ZERO);
            PartDefinition under = jaw.addOrReplaceChild(name(shape), CubeListBuilder.create(), PartPose.ZERO);
            switch (shape) {
                case FANG -> pair(own, "tusk", 20, 0, -0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F, 3.4F, -2.6F, -5.3F, -0.2F, -0.12F);
                case BEAK -> own.addOrReplaceChild("beak", box(20, 0, -1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 4.0F),
                                PartPose.offsetAndRotation(0.0F, -3.6F, -4.8F, 0.2F, 0.0F, 0.0F))
                        .addOrReplaceChild("tip", box(36, 0, -1.0F, -0.9F, -3.0F, 2.0F, 2.0F, 3.0F),
                                PartPose.offsetAndRotation(0.0F, -0.4F, -3.6F, 0.5F, 0.0F, 0.0F));
                case CAT -> {
                    pair(own, "ear", 20, 0, -1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F, 3.0F, -8.1F, -4.2F, 0.0F, 0.2F);
                    own.addOrReplaceChild("muzzle", box(20, 6, -2.0F, 0.0F, -1.0F, 4.0F, 2.0F, 1.0F), PartPose.offset(0.0F, -3.6F, -5.0F));
                }
                case DRAGON -> {
                    own.addOrReplaceChild("snout", box(20, 0, -2.5F, -1.5F, -4.0F, 5.0F, 3.0F, 4.0F),
                            PartPose.offsetAndRotation(0.0F, -3.2F, -4.9F, 0.12F, 0.0F, 0.0F));
                    under.addOrReplaceChild("chin", box(20, 8, -2.0F, 0.1F, -4.5F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
                }
                case BUG -> {
                    pair(own, "mandible", 20, 0, -0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, 2.4F, -1.8F, -5.3F, -0.3F, 0.45F);
                    pair(own, "dome", 26, 0, -1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 1.0F, 2.6F, -5.9F, -5.3F, 0.0F, 0.15F);
                }
                case KNIGHT -> own.addOrReplaceChild("ridge", box(20, 0, -0.5F, -9.0F, -5.7F, 1.0F, 8.0F, 2.0F), PartPose.ZERO);
                default -> {
                }
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    // ---- The bones, on a sheet of 64 by 32 that is bone all over ----

    static LayerDefinition createBones() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (HollowDesign.Horns kind : HollowDesign.Horns.values()) {
            PartDefinition own = root.addOrReplaceChild("horns_" + name(kind), CubeListBuilder.create(), PartPose.ZERO);
            for (int side = -1; side <= 1; side += 2) {
                String name = side < 0 ? "right" : "left";
                switch (kind) {
                    case BULL -> horn(own, name, side, 3.4F, -6.6F, -2.0F, new float[][]{{2.6F, 2.6F, 1.4F, 0.1F}, {2.1F, 2.6F, -0.3F, 0.0F},
                            {1.5F, 2.4F, -0.7F, 0.0F}, {0.9F, 2.0F, -0.4F, 0.0F}});
                    case RAM -> horn(own, name, side, 3.2F, -7.4F, -1.5F, new float[][]{{3.0F, 2.4F, 0.9F, -0.3F}, {2.7F, 2.4F, 0.2F, -1.0F},
                            {2.3F, 2.4F, 0.1F, -1.1F}, {1.9F, 2.2F, 0.1F, -1.1F}, {1.3F, 2.0F, 0.1F, -1.0F}});
                    case DEER -> {
                        PartDefinition stem = horn(own, name, side, 2.4F, -7.8F, -1.5F, new float[][]{{1.3F, 4.0F, 0.6F, -0.2F}});
                        horn(stem, "brow", side, 0.0F, -1.6F, -0.3F, new float[][]{{0.8F, 2.4F, -0.1F, 1.0F}});
                        PartDefinition top = horn(stem, "top", side, 0.0F, -3.6F, 0.0F, new float[][]{{1.1F, 3.6F, -0.35F, -0.1F}});
                        horn(top, "side", side, 0.0F, -1.2F, 0.0F, new float[][]{{0.8F, 2.6F, 0.95F, 0.1F}});
                        horn(top, "tip", side, 0.0F, -3.2F, 0.0F, new float[][]{{0.8F, 2.6F, -0.45F, 0.2F}});
                    }
                    case DEVIL -> horn(own, name, side, 2.5F, -8.0F, -3.6F, new float[][]{{1.7F, 1.8F, 0.45F, 0.1F}, {1.2F, 1.8F, -0.4F, -0.1F},
                            {0.7F, 1.6F, -0.4F, -0.1F}});
                    default -> {
                    }
                }
            }
            switch (kind) {
                case UNICORN -> horn(own, "one", 1, 0.0F, -7.4F, -4.6F, new float[][]{{1.8F, 2.6F, 0.0F, 0.75F}, {1.3F, 2.8F, 0.0F, -0.12F},
                        {0.8F, 2.8F, 0.0F, -0.1F}});
                case CROWN -> {
                    for (int i = -2; i <= 2; i++) {
                        horn(own, "point" + i, 1, i * 1.9F, -8.2F, -4.4F, new float[][]{{1.2F, 2.6F - 0.5F * Math.abs(i), i * 0.1F, 0.0F},
                                {0.6F, 1.6F - 0.2F * Math.abs(i), 0.0F, 0.0F}});
                    }
                }
                case CREST -> {
                    for (int i = 0; i < 5; i++) {
                        own.addOrReplaceChild("fin" + i, box(4 * i, 0, -0.5F, -3.6F + 0.45F * i, -1.0F, 1.0F, 4.0F - 0.45F * i, 2.0F),
                                PartPose.offsetAndRotation(0.0F, -8.0F, -3.8F + 1.9F * i, -0.35F, 0.0F, 0.0F));
                    }
                }
                default -> {
                }
            }
        }
        // What an Arrancar may keep besides: a band about the brow, teeth about the neck, and the frames before the eyes.
        PartDefinition band = root.addOrReplaceChild("rest_crown", box(0, 0, -4.7F, -7.6F, -4.8F, 9.4F, 1.1F, 0.8F)
                .texOffs(0, 8).addBox(-4.8F, -7.6F, -4.2F, 0.6F, 1.1F, 5.0F).texOffs(0, 8).addBox(4.2F, -7.6F, -4.2F, 0.6F, 1.1F, 5.0F), PartPose.ZERO);
        for (int i = -1; i <= 1; i++) {
            horn(band, "point" + i, 1, i * 2.6F, -7.4F, -4.4F, new float[][]{{1.0F, i == 0 ? 2.4F : 1.6F, i * 0.12F, 0.1F}});
        }
        PartDefinition collar = root.addOrReplaceChild("rest_collar", box(0, 16, -4.4F, -0.6F, -2.9F, 8.8F, 1.2F, 5.8F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            collar.addOrReplaceChild("tooth" + i, box(4 * i, 4, -0.5F, 0.0F, -0.4F, 1.0F, 1.8F, 0.8F),
                    PartPose.offsetAndRotation(-3.3F + 2.2F * i, 0.4F, -2.7F, -0.15F, 0.0F, 0.0F));
        }
        root.addOrReplaceChild("rest_glasses", sheet(40, 20, -4.5F, -5.0F, -4.75F, 9.0F, 3.0F)
                .texOffs(0, 8).addBox(-4.75F, -4.8F, -4.75F, 0.5F, 0.6F, 5.0F).texOffs(0, 8).addBox(4.25F, -4.8F, -4.75F, 0.5F, 0.6F, 5.0F), PartPose.ZERO);
        PartDefinition spine = root.addOrReplaceChild("spikes", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            horn(spine, "spike" + i, 1, 0.0F, 1.2F + 2.9F * i, 1.8F, new float[][]{{2.4F - 0.25F * i, 2.8F - 0.3F * i, 0.0F, -1.1F},
                    {1.4F - 0.15F * i, 2.8F - 0.4F * i, 0.0F, 0.25F}});
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    // ---- What hangs behind, on a sheet of 64 by 64 ----

    static LayerDefinition createBehind() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition wings = root.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            wings.addOrReplaceChild(side < 0 ? "right" : "left", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(32, 0).addBox(side < 0 ? -16.0F : 0.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F)
                    .texOffs(0, 0).addBox(side < 0 ? -16.0F : 0.0F, 0.0F, 0.0F, 16.0F, 10.0F, 0.0F, ONE_SIDE), PartPose.offset(side * 1.5F, 1.5F, 2.8F));
        }
        root.addOrReplaceChild("collar", box(30, 34, -5.0F, -1.0F, -3.0F, 10.0F, 2.0F, 6.0F), PartPose.ZERO);
        root.addOrReplaceChild("cloak", sheet(0, 12, -5.0F, 0.0F, 0.0F, 10.0F, 19.0F), PartPose.offset(0.0F, 0.6F, 2.9F));
        root.addOrReplaceChild("hair", box(0, 34, -4.5F, -9.0F, -1.3F, 9.0F, 9.0F, 6.0F, new CubeDeformation(0.25F)), PartPose.ZERO);
        PartDefinition locks = root.addOrReplaceChild("locks", sheet(24, 12, -5.0F, 0.0F, 0.0F, 10.0F, 12.0F), PartPose.offset(0.0F, -3.4F, 5.1F));
        locks.addOrReplaceChild("under", sheet(24, 12, -4.6F, 0.0F, 0.0F, 10.0F, 12.0F),
                PartPose.offset(0.0F, 2.0F, -0.6F));
        root.addOrReplaceChild("tail", box(44, 12, -1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 6.0F), PartPose.rotation(-0.8F, 0.0F, 0.0F))
                .addOrReplaceChild("mid", box(44, 22, -1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.5F, 0.0F, 0.0F))
                .addOrReplaceChild("tuft", box(44, 31, -1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.6F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float wide, float high, float deep) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, wide, high, deep);
    }

    /** A sheet with no thickness: one face, seen from both sides, as two would flicker through each other. */
    private static CubeListBuilder sheet(int u, int v, float x, float y, float z, float wide, float high) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, wide, high, 0.0F, ONE_SIDE);
    }

    private static CubeListBuilder box(int u, int v, float x, float y, float z, float wide, float high, float deep, CubeDeformation growth) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, wide, high, deep, growth);
    }

    /** The same box on both sides, each the other in a mirror, turned by these about x and, outwards, about z. */
    private static void pair(PartDefinition parent, String name, int u, int v, float x, float y, float z, float wide, float high, float deep,
                             float outX, float atY, float atZ, float pitch, float lean) {
        for (int side = -1; side <= 1; side += 2) {
            parent.addOrReplaceChild(name + side, CubeListBuilder.create().texOffs(u, v).mirror(side > 0).addBox(x, y, z, wide, high, deep),
                    PartPose.offsetAndRotation(side * outX, atY, atZ, pitch, 0.0F, side * lean));
        }
    }

    /**
     * A horn of boxes, each of which grows from the tip of the one before and is bent from it.
     *
     * @param steps for each box how thick and how long it is, and how far it leans outwards and forwards from the last
     * @return the last of them
     */
    private static PartDefinition horn(PartDefinition parent, String name, int side, float outX, float atY, float atZ, float[][] steps) {
        PartDefinition part = parent;
        float long0 = 0.0F;
        for (int i = 0; i < steps.length; i++) {
            float thick = steps[i][0], high = steps[i][1];
            PartPose at = i == 0 ? PartPose.offsetAndRotation(side * outX, atY, atZ, steps[i][3], 0.0F, side * steps[i][2])
                    : PartPose.offsetAndRotation(0.0F, 0.3F * thick - long0, 0.0F, steps[i][3], 0.0F, side * steps[i][2]);
            part = part.addOrReplaceChild(i == 0 ? name : "next", box(8 * i, 4 * (i % 2), -thick / 2.0F, -high, -thick / 2.0F, thick, high, thick), at);
            long0 = high;
        }
        return part;
    }
}
