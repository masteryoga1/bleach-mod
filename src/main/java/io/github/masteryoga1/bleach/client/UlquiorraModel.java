package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Ulquiorra's own look over an NPC's: his face, short, untidy hair, half a white helmet with one horn, his coat's high
 * collar and two long tails, his sash's ends and wide hakama. Built in head, body and leg space as {@link GrimmjowModel}'s
 * parts are, no face of theirs in the plane of one it lies over, on him or on his uniform's shells, so none flickers.
 */
final class UlquiorraModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", HELMET = "helmet", HORN = "horn", COLLAR = "collar", LEG = "leg";
    /** The size his face is drawn at: a pixel of its texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his limbs and his body are beside an NPC's, no shorter. */
    private static final float THIN = 0.86F;
    /** His right arm with its hand in his pocket, forward and in to his hip; his left raised, out past his horn: radians. */
    private static final float POCKET_FORWARD = 0.2F, POCKET_IN = 0.14F, RAISED_OUT = 0.4F;
    /** His hair's tufts, clear of the helmet: where each grows from, then how far it leans forward and to his left. */
    private static final float[][] TUFTS = {{-3.0F, -8.1F, -2.4F, 0.5F, -0.7F}, {-3.6F, -8.0F, 1.4F, -0.4F, -0.9F},
            {-1.0F, -8.3F, 1.0F, -0.6F, -0.2F}, {-2.4F, -6.6F, 4.1F, -1.3F, -0.4F}, {1.8F, -5.4F, 4.1F, -1.5F, 0.4F}};
    /** The horn's three pieces, each 4 long from the end of the one before: how thick it is and how far it turns out. */
    private static final float[][] HORNS = {{3.0F, 1.2F, 38.0F}, {2.0F, -0.5F, 50.0F}, {1.0F, -0.6F, 58.0F}};

    UlquiorraModel(ModelPart root) {
        super(root);
        ModelPart face = head.getChild(FACE), collar = body.getChild(COLLAR);
        face.xScale = face.yScale = face.zScale = FINE_SCALE;
        // It hangs from his body, drawn thin: so much wider, it stands clear of his head.
        collar.xScale = collar.zScale = 1.0F / THIN;
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it. The collar's four planes stand past the corners of a
     * turned head but for a sliver, clear before his mouth and his throat. Each half of his hakama hangs from its own leg,
     * and with it one of his coat's tails, behind, and an end of his sash, before, so that he strides through no cloth.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(FACE, CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(16, 12).addBox(-4.5F, -5.5F, 0.5F, 9.0F, 4.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder tuft = CubeListBuilder.create().texOffs(52, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F);
        for (float[] at : TUFTS) {
            hair.addOrReplaceChild(HAIR + at[0], tuft, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        PartDefinition helmet = head.addOrReplaceChild(HELMET, CubeListBuilder.create()
                .texOffs(0, 20).addBox(0.2F, -9.2F, -5.1F, 5.0F, 4.0F, 8.0F)
                .texOffs(26, 20).addBox(4.3F, -5.4F, -2.6F, 1.0F, 3.0F, 5.0F), PartPose.ZERO);
        PartDefinition horn = helmet;
        for (float[] piece : HORNS) {
            horn = horn.addOrReplaceChild(HORN, CubeListBuilder.create().texOffs((int) piece[2], 20)
                    .addBox(-piece[0] / 2.0F, -4.0F, -piece[0] / 2.0F, piece[0], 4.0F, piece[0]), horn == helmet
                    ? PartPose.offsetAndRotation(4.4F, -7.4F, -1.2F, 0.3F, 0.0F, piece[1])
                    : PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.0F, 0.0F, piece[1]));
        }
        root.getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 32)
                .addBox(-6.0F, -3.6F, -5.5F, 12.0F, 4.0F, 11.0F, EnumSet.of(Direction.NORTH, Direction.EAST,
                        Direction.SOUTH, Direction.WEST)), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(LEG, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 47).addBox(left ? -2.3F : -4.7F, 0.9F, -3.5F, 7.0F, 9.0F, 7.0F, open)
                    .texOffs(28, 47).addBox(left ? -1.2F : -2.8F, 0.3F, 3.3F, 4.0F, 10.0F, 1.0F)
                    .texOffs(38, 47).addBox(left ? -1.4F : 0.4F, -1.5F, -4.2F, 1.0F, 5.0F, 1.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Thin, in all he wears and holds: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = THIN;
        }
    }

    /** Until he draws his sword his hand is empty. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && npc instanceof Ulquiorra his && his.hasDrawn();
    }

    /** Until he draws, his right hand is in his pocket but as it strikes; and his left points where he looks for his Cero. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        if (!(npc instanceof Ulquiorra espada)) {
            return;
        }
        if (!espada.hasDrawn() && (his.attackTime <= 0.0F || npc.swingingArm != InteractionHand.MAIN_HAND)) {
            his.rightArm.setRotation(-POCKET_FORWARD, 0.0F, -POCKET_IN);
        }
        if (espada.winds() == Ulquiorra.HAND) {
            his.leftArm.zRot = RAISED_OUT;
        } else if (espada.winds() == Ulquiorra.FINGER) {
            his.leftArm.setRotation(his.head.xRot - Mth.HALF_PI, his.head.yRot, 0.0F);
        }
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** No part of a release: he has none to show. */
    @Override
    protected int shown() {
        return 0;
    }
}
