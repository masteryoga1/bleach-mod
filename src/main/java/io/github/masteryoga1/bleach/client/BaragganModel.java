package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Baraggan;
import io.github.masteryoga1.bleach.entity.NamedEspada;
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
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Baraggan's own look over an NPC's: the crown of bone on his brow, his face and his moustache, his hair swept back, the dark
 * fur on his shoulders, a sun on a chain at his belt, a gold band on each arm and his long coat's skirts. Built in head,
 * body, arm and leg space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane of one it lies over, on him or
 * on his uniform's shells, so none flickers. He is drawn broader than an NPC ({@link #dress}).
 */
final class BaragganModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", CROWN = "crown", HAIR = "hair", FUR = "fur", BELT = "belt", BAND = "band",
            SKIRT = "skirt", AXE = "axe";
    /** The size his face and his crown are drawn at: a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his body and his limbs are beside an NPC's, no taller. */
    private static final float BROAD = 1.1F;
    /** The crown's five points, fine: where each stands on its band, how long it is and how far it turns about his head. */
    private static final float[][] POINTS = {{-9.6F, -4.4F, 3.0F, 1.1F}, {-5.6F, -9.6F, 4.0F, 0.2F},
            {0.0F, -10.0F, 6.0F, 0.0F}, {5.6F, -9.6F, 4.0F, -0.2F}, {9.6F, -4.4F, 3.0F, -1.1F}};
    /** His hair's locks at his nape: where each grows from, then how far it leans back and to his right. */
    private static final float[][] LOCKS = {{-2.9F, -4.2F, 4.9F, 0.5F, 0.25F}, {0.0F, -4.8F, 5.1F, 0.6F, 0.0F},
            {2.9F, -4.2F, 4.9F, 0.5F, -0.25F}};
    private final ModelPart axe;

    BaragganModel(ModelPart root) {
        super(root);
        for (ModelPart fine : List.of(head.getChild(FACE), head.getChild(CROWN))) {
            fine.xScale = fine.yScale = fine.zScale = FINE_SCALE;
        }
        axe = body.getChild(AXE);
        axe.xScale = axe.yScale = 1.0F / BROAD;
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it, and the moustache stands off it, an end hanging at each
     * side of his chin. The crown is a band about the front of his head, its points up from that. The fur lies behind his
     * neck, on each shoulder and down each side of his chest. Each half of his coat's skirts hangs from its own leg, open
     * before on his hakama, so that he strides through no cloth.
     * The axe, which held in a hand would point up, is turned straight out of his chest, 1.1 blocks up, to 3.9 from his
     * middle; its blades, half rolled, fill half a block over and under it.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH))
                .texOffs(32, 0).addBox(-6.0F, -5.4F, -10.6F, 12.0F, 3.0F, 3.0F)
                .texOffs(32, 6).addBox(-8.0F, -4.8F, -10.2F, 4.0F, 7.0F, 2.0F)
                .mirror().addBox(4.0F, -4.8F, -10.2F, 4.0F, 7.0F, 2.0F), PartPose.ZERO);
        PartDefinition crown = head.addOrReplaceChild(CROWN, CubeListBuilder.create()
                .texOffs(0, 16).addBox(-10.0F, -16.4F, -10.4F, 20.0F, 4.0F, 12.0F), PartPose.ZERO);
        for (float[] at : POINTS) {
            crown.addOrReplaceChild(CROWN + at[0], CubeListBuilder.create()
                    .texOffs(44, 6).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F)
                    .texOffs(52, 6).addBox(-0.5F, -3.0F - at[2], -0.5F, 1.0F, at[2], 1.0F),
                    PartPose.offsetAndRotation(at[0], -16.2F, at[1], 0.0F, at[3], 0.0F));
        }
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, -8.6F, -3.4F, 9.0F, 4.0F, 8.0F)
                .texOffs(34, 32).addBox(-3.5F, -8.1F, 3.3F, 7.0F, 7.0F, 2.0F), PartPose.ZERO);
        CubeListBuilder lock = CubeListBuilder.create().texOffs(54, 32).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F);
        for (float[] at : LOCKS) {
            hair.addOrReplaceChild(HAIR + at[0], lock, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        body.addOrReplaceChild(FUR, CubeListBuilder.create()
                .texOffs(0, 45).addBox(-5.5F, -1.6F, 1.4F, 11.0F, 5.0F, 3.0F)
                .texOffs(28, 45).addBox(-6.5F, -1.3F, -3.7F, 4.0F, 3.0F, 6.0F)
                .texOffs(48, 45).addBox(-5.1F, 1.2F, -3.9F, 3.0F, 6.0F, 1.0F)
                .mirror().addBox(2.1F, 1.2F, -3.9F, 3.0F, 6.0F, 1.0F)
                .texOffs(28, 45).addBox(2.5F, -1.3F, -3.7F, 4.0F, 3.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild(BELT, CubeListBuilder.create()
                .texOffs(0, 54).addBox(-5.5F, 8.6F, -3.5F, 11.0F, 1.0F, 7.0F)
                .texOffs(36, 54).addBox(-2.5F, 6.6F, -4.0F, 5.0F, 5.0F, 1.0F), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(BAND, CubeListBuilder.create()
                    .texOffs(28, 62).addBox(left ? -2.5F : -4.5F, 3.5F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(SKIRT, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 62).addBox(left ? -2.2F : -4.8F, -0.6F, -3.5F, 7.0F, 11.0F, 7.0F, open), PartPose.ZERO);
        }
        body.addOrReplaceChild(AXE, CubeListBuilder.create().texOffs(64, 0).addBox(-1.0F, 5.0F, -1.0F, 2.0F, 56.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 6.4F, 0.0F, -Mth.HALF_PI, 0.0F, 0.0F))
                .addOrReplaceChild("blades", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-5.0F, 50.0F, -0.5F, 10.0F, 9.0F, 1.0F)
                        .texOffs(72, 10).addBox(5.0F, 46.4F, -0.5F, 6.0F, 16.0F, 1.0F)
                        .mirror().addBox(-11.0F, 46.4F, -0.5F, 6.0F, 16.0F, 1.0F),
                        PartPose.rotation(0.0F, Mth.HALF_PI / 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 96, 80);
    }

    /** Broad, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = BROAD;
        }
    }

    private static boolean does(NamedEspada npc, byte act) {
        return npc instanceof Baraggan his && his.act() == act;
    }

    /** Whether his axe is held straight out. */
    private static boolean out(NamedEspada npc) {
        return does(npc, Baraggan.BACK) || does(npc, Baraggan.TURNS);
    }

    /** Both arms straight out, his hands on the haft; his free one, its hand open; or, choking, bent low, both hands in. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (out(npc)) {
            his.rightArm.setRotation(-1.2F, -0.45F, 0.0F);
            his.leftArm.setRotation(-1.2F, 0.45F, 0.0F);
        } else if (does(npc, Baraggan.TOUCHES)) {
            his.leftArm.setRotation(his.head.xRot - Mth.HALF_PI, his.head.yRot, 0.0F);
        } else if (does(npc, Baraggan.CHOKES)) {
            his.head.xRot = his.body.xRot = 0.5F;
            his.head.y = 4.2F;
            his.body.y = 3.2F;
            his.rightArm.y = his.leftArm.y = 5.2F;
            his.rightLeg.z = his.leftLeg.z = 4.0F;
            his.rightArm.setRotation(-0.9F, -0.65F, 0.0F);
            his.leftArm.setRotation(-0.9F, 0.65F, 0.0F);
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && !out(npc) && !does(npc, Baraggan.CHOKES);
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        axe.visible = out(npc);
    }

    /** His axe, held out. */
    @Override
    protected int shown() {
        return axe.visible ? 1 : 0;
    }
}
