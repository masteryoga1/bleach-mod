package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Harribel;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.EnumSet;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Harribel's own look over an NPC's: short, untidy hair and three thin braids, her jacket's very high collar, open in front,
 * and the piece of bone along her jaw that shows there. Built in head and body space as {@link GrimmjowModel}'s parts are,
 * no face of theirs in the plane of one it lies over, on her or on her uniform's shells, so none flickers.
 */
final class HarribelModel extends NamedEspadaRenderer.LookModel {
    static final String JAW = "jaw", HAIR = "hair", COLLAR = "collar", BRAIDS = "braids", END = "end";
    /** The size the bone is drawn at: a pixel of its texture is half one of her skin, so its teeth are fine. */
    private static final float FINE_SCALE = 0.5F;
    /** Her hair's tufts: where each grows from, then how far it leans forward and to her left. */
    private static final float[][] TUFTS = {{-2.6F, -7.2F, -2.4F, 0.8F, -0.8F}, {1.4F, -7.4F, -2.6F, 0.9F, 0.4F},
            {3.0F, -7.0F, 1.2F, -0.4F, 1.1F}, {-0.6F, -7.4F, 2.6F, -1.0F, -0.3F}, {-2.4F, -5.6F, 3.6F, -1.7F, -0.6F}};
    /** Her braids: the point in her hair each grows from, then how far it leans, back or forward, over the collar's rim. */
    private static final float[][] ROOTS = {{-4.3F, -6.2F, -2.6F, -1.2F}, {4.3F, -6.2F, -2.6F, -1.2F},
            {0.0F, -6.2F, 2.6F, 1.2F}};

    private final ModelPart braids;

    HarribelModel(ModelPart root) {
        super(root);
        braids = body.getChild(BRAIDS);
        ModelPart jaw = head.getChild(JAW);
        jaw.xScale = jaw.yScale = jaw.zScale = FINE_SCALE;
    }

    /**
     * The collar's four planes stand past the corners of a turned head but for a sliver. Her braids hang from her body, over
     * its rim, each from so deep in her hair that none leaves it as she turns, its end a tenth aside of its root's planes.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition head = mesh.getRoot().getChild("head"), body = mesh.getRoot().getChild("body");
        head.addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(0, 20)
                .addBox(-9.0F, -5.2F, -9.4F, 18.0F, 6.0F, 10.0F), PartPose.ZERO);
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.5F, 0.5F, 9.0F, 4.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder tuft = CubeListBuilder.create().texOffs(36, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F);
        for (float[] at : TUFTS) {
            hair.addOrReplaceChild(HAIR + at[0], tuft, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 36)
                .addBox(-6.0F, -4.6F, -5.5F, 12.0F, 5.0F, 11.0F, EnumSet.of(Direction.NORTH, Direction.EAST,
                        Direction.SOUTH, Direction.WEST)), PartPose.ZERO);
        PartDefinition braids = body.addOrReplaceChild(BRAIDS, CubeListBuilder.create(), PartPose.ZERO);
        for (float[] at : ROOTS) {
            braids.addOrReplaceChild(BRAIDS + at[0], CubeListBuilder.create().texOffs(42, 0)
                    .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, 0.0F))
                    .addOrReplaceChild(END, CubeListBuilder.create().texOffs(42, 0)
                    .addBox(-0.5F, -0.5F, -0.5F, 1.0F, 8.0F, 1.0F),
                    PartPose.offsetAndRotation(0.1F, 4.0F, 0.0F, -at[3], 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** To throw, her blade is drawn back low behind her; spent, it hangs by her side once its stroke is over. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (npc instanceof Harribel her && (her.act() == Harribel.DRAWN
                || her.act() == Harribel.SPENT && his.attackTime <= 0.0F)) {
            his.rightArm.setRotation(her.act() == Harribel.DRAWN ? 1.0F : 0.15F, 0.0F, 0.2F);
        }
    }

    /** Anything worn on her head (a helmet or a skull given by command) hides all she has on it, and her braids with it. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = braids.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** No part of a release: she has none to show. */
    @Override
    protected int shown() {
        return 0;
    }
}
