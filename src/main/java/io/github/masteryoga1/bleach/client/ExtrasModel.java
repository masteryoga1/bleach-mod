package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.closet.Extra;
import java.util.List;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * The boxes of what a closet puts on with clothes ({@link Extra}), all but the coat, a part each under its name: a hat's and what is on the
 * face in the head's space, the scarf's in the body's. {@code tools/art/extras.py} lays the same nets out, two pixels to one of these.
 */
final class ExtrasModel {
    static final int SHEET_WIDE = 128, SHEET_HIGH = 64;
    /** The scarf's two ends, which swing down the back. */
    static final String TAILS = "scarf_tails";
    /** Where the ends hang from, just behind a coat. */
    private static final float TAILS_Y = 0.9F, TAILS_Z = 3.4F;

    /** A box of an extra: where its net begins, its size, its corner, and how much it is grown on each side. */
    record Box(Extra extra, boolean tail, int u, int v, int wide, int high, int deep, float x, float y, float z, float grown) {
        /** The front of its net, on the sheet. */
        int frontU() {
            return u + deep;
        }

        int frontV() {
            return v + deep;
        }
    }

    static final List<Box> BOXES = List.of(
            new Box(Extra.STRAW_HAT, false, 0, 0, 14, 1, 14, -7.0F, -7.4F, -7.0F, 0.0F),
            new Box(Extra.STRAW_HAT, false, 56, 0, 9, 3, 9, -4.5F, -10.4F, -4.5F, 0.15F),
            new Box(Extra.STRIPED_HAT, false, 0, 15, 11, 1, 11, -5.5F, -6.8F, -5.5F, 0.1F),
            new Box(Extra.STRIPED_HAT, false, 56, 12, 9, 4, 9, -4.5F, -10.6F, -4.5F, 0.15F),
            new Box(Extra.CAT_EARS, false, 44, 15, 4, 4, 1, -5.0F, -12.2F, -1.0F, 0.0F),
            new Box(Extra.CAT_EARS, false, 44, 15, 4, 4, 1, 1.0F, -12.2F, -1.0F, 0.0F),
            new Box(Extra.BOW, false, 0, 27, 10, 5, 1, -5.0F, -11.6F, 2.5F, 0.0F),
            new Box(Extra.GLASSES, false, 92, 0, 8, 4, 8, -4.0F, -6.0F, -4.0F, 0.62F),
            new Box(Extra.VISOR, false, 92, 12, 8, 4, 8, -4.0F, -6.0F, -4.0F, 0.62F),
            new Box(Extra.EYEPATCH, false, 92, 24, 8, 4, 8, -4.0F, -6.0F, -4.0F, 0.62F),
            new Box(Extra.SCARF, false, 0, 33, 9, 3, 7, -4.5F, -1.3F, -3.5F, 0.2F),
            new Box(Extra.SCARF, true, 32, 33, 3, 9, 1, 0.3F, 0.0F, 0.0F, 0.0F),
            new Box(Extra.SCARF, true, 40, 33, 3, 6, 1, -2.9F, 0.0F, 0.1F, 0.0F));

    private ExtrasModel() {
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        for (Extra extra : Extra.values()) {
            for (boolean tail : new boolean[] {false, true}) {
                CubeListBuilder cubes = CubeListBuilder.create();
                for (Box box : BOXES) {
                    if (box.extra == extra && box.tail == tail) {
                        cubes.texOffs(box.u, box.v).addBox(box.x, box.y, box.z, box.wide, box.high, box.deep, new CubeDeformation(box.grown));
                    }
                }
                if (!tail || extra == Extra.SCARF) {
                    mesh.getRoot().addOrReplaceChild(tail ? TAILS : extra.getSerializedName(), cubes, tail ? PartPose.offset(0.0F, TAILS_Y, TAILS_Z) : PartPose.ZERO);
                }
            }
        }
        return LayerDefinition.create(mesh, SHEET_WIDE, SHEET_HIGH);
    }
}
