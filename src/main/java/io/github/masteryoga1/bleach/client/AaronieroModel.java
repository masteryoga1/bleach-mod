package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.Aaroniero;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Aaroniero's own look over an NPC's: a frilled collar about his neck, and the head he shows ({@link Aaroniero#head}): a
 * tall white mask over all his own, a narrower crown on it, its eight holes in two columns down its face; the face
 * painted on his skin, bare, its black hair standing in spikes; or, in its place, a glass capsule of red liquid with two
 * small round heads in it, one over the other, and then his left hand, its glove off, is a bundle of tentacles. Built in
 * head, body and arm space as {@link GrimmjowModel}'s parts are, each box clear of the head, the hat and the jacket's
 * shell, or turned so that it shares no plane with them, so no face flickers.
 *
 * <p>Released he has no legs: his top stands {@link #LIFT} blocks up, sunk to the waist in a mass of purple flesh on the
 * ground with eight tentacles about it, still here. It is hung from no part of his, so his swings do not turn it.
 */
final class AaronieroModel extends NamedEspadaRenderer.LookModel {
    static final String MASK = "mask", HAIR = "hair", CAPSULE = "capsule", LIQUID = "liquid", COLLAR = "collar",
            HAND = "hand", MASS = "mass", TENTACLE = "tentacle_", JOINT = "joint";
    /** How far up his top stands released, in blocks: his drawn eyes, 1.75 up on his feet, come to where his box's are. */
    static final float LIFT = Aaroniero.GREAT_EYES - 1.75F;
    /** How many tentacles the mass has, and how many times the size of its boxes it is drawn, to keep its texture small. */
    static final int TENTACLES_ROUND = 8;
    private static final float MASS_SCALE = 2.0F;
    /**
     * The tentacles' two poses, low over the ground and raised, by turns: how far out and up each one's foot is, then how
     * far it leans out from straight up, then each of its two joints from the piece before, in radians.
     */
    private static final float[][] COILS = {{6.0F, 3.1F, 0.8F, 1.4F, 0.7F}, {4.0F, 9.0F, 0.6F, 1.1F, 0.9F}};
    /**
     * His hair's spikes, from over his brow back to his nape, then two locks down his brow: each one's foot in head space,
     * then its lean forward, then to his left, in radians.
     */
    private static final float[][] SPIKES = {
            {-2.4F, -7.4F, -2.2F, 0.5F, -0.5F}, {0.4F, -7.6F, -2.4F, 0.6F, 0.15F},
            {2.6F, -7.4F, -2.0F, 0.4F, 0.6F}, {-1.8F, -7.6F, 1.0F, -0.3F, -0.35F},
            {1.8F, -7.6F, 1.0F, -0.4F, 0.3F}, {-3.4F, -5.0F, 1.0F, -0.4F, -1.3F},
            {3.4F, -5.0F, 1.0F, -0.4F, 1.3F}, {-2.0F, -5.6F, 3.3F, -1.3F, -0.4F},
            {2.0F, -5.6F, 3.3F, -1.3F, 0.4F}, {0.0F, -3.6F, 3.3F, -1.9F, 0.0F},
            {-2.6F, -8.0F, -3.6F, 2.8F, 0.15F}, {0.4F, -8.0F, -3.6F, 2.7F, -0.2F}};
    /** His hand's tentacles likewise, in his left arm's space, each turned over to hang and splayed from the others. */
    private static final float[][] TENTACLES = {
            {-0.6F, 10.8F, -1.6F, 2.8F, 0.25F}, {2.6F, 10.8F, -1.6F, 2.9F, -0.35F}, {1.0F, 11.2F, 0.0F, 3.1F, 0.05F},
            {-0.6F, 10.8F, 1.6F, 3.5F, 0.2F}, {2.6F, 10.8F, 1.6F, 3.4F, -0.3F}};

    private final ModelPart mask, hair, capsule, liquid, hand, mass;

    AaronieroModel(ModelPart root) {
        super(root);
        mask = head.getChild(MASK);
        hair = head.getChild(HAIR);
        capsule = head.getChild(CAPSULE);
        liquid = root.getChild(LIQUID);
        hand = leftArm.getChild(HAND);
        mass = root.getChild(MASS);
        mass.xScale = mass.yScale = mass.zScale = MASS_SCALE;
    }

    /**
     * The mask 4.7 pixels out from his head's middle, past the hat's 4.5 and short of the jacket's 5, from a fifth of a
     * pixel under his chin to 6 over his head, and its crown 2 more; the collar 6 out all round, past the mask. The capsule
     * stands in the collar from just over his neck, 4 over where his head was, a head in each half of it, each a cube with
     * a flat on every side but its face and the back. The liquid, a part by itself since it is drawn by itself
     * ({@link #glaze}), is within the glass: 0.3 at its sides, 0.5 at its top, 0.1 at its foot. The hand's wrist is 0.2 out
     * from the glove's, which it hides. The mass stands on the ground under his lifted feet, in steps each sunk in the one
     * below, the last about his waist.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -14.0F, -4.5F, 9.0F, 14.0F, 9.0F, new CubeDeformation(0.2F))
                .texOffs(36, 0).addBox(-3.5F, -16.0F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.ZERO);
        spikes(head.addOrReplaceChild(HAIR, CubeListBuilder.create(), PartPose.ZERO), SPIKES, 24, 2.0F, 2.0F);
        head.addOrReplaceChild(CAPSULE, CubeListBuilder.create()
                .texOffs(0, 38).addBox(-3.5F, -12.3F, -3.5F, 7.0F, 12.0F, 7.0F)
                .texOffs(28, 38).addBox(-1.9F, -10.6F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(52, 38).addBox(-2.4F, -10.1F, -1.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(52, 42).addBox(-1.4F, -11.1F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(40, 38).addBox(-1.1F, -6.1F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(52, 38).addBox(-1.6F, -5.6F, -1.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(52, 42).addBox(-0.6F, -6.6F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild(LIQUID, CubeListBuilder.create().texOffs(28, 44)
                .addBox(-3.0F, -11.6F, -3.0F, 6.0F, 11.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        root.getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 24)
                .addBox(-6.0F, -1.6F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.ZERO);
        spikes(root.getChild("left_arm").addOrReplaceChild(HAND, CubeListBuilder.create().texOffs(36, 9)
                .addBox(-2.0F, 7.4F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.2F)), PartPose.ZERO),
                TENTACLES, 30, 4.0F, 3.0F);
        PartDefinition mass = root.addOrReplaceChild(MASS, CubeListBuilder.create()
                .texOffs(64, 0).addBox(-8.0F, -7.0F, -8.0F, 16.0F, 7.0F, 16.0F)
                .texOffs(64, 23).addBox(-5.0F, -16.0F, -5.0F, 10.0F, 10.0F, 10.0F)
                .texOffs(104, 23).addBox(-3.0F, -20.5F, -2.5F, 6.0F, 5.0F, 5.0F),
                PartPose.offset(0.0F, 24.0F + LIFT * 16.0F, 0.0F));
        for (int i = 0; i < TENTACLES_ROUND; i++) {
            float[] coil = COILS[i % 2];
            float way = (i + 0.5F) * Mth.TWO_PI / TENTACLES_ROUND;
            mass.addOrReplaceChild(TENTACLE + i, CubeListBuilder.create().texOffs(104, 33)
                            .addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(
                            -Mth.sin(way) * coil[0], -coil[1], -Mth.cos(way) * coil[0], coil[2], way, 0.0F))
                    .addOrReplaceChild(JOINT, CubeListBuilder.create().texOffs(116, 33)
                            .addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                            PartPose.offsetAndRotation(0.0F, -4.5F, 0.0F, coil[3], 0.0F, 0.0F))
                    .addOrReplaceChild(JOINT, CubeListBuilder.create().texOffs(124, 33)
                            .addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                            PartPose.offsetAndRotation(0.0F, -3.7F, 0.0F, coil[4], 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Stands a tapering spike on this part for each row, of two boxes this long, its texture from (48, {@code v}). */
    private static void spikes(PartDefinition part, float[][] rows, int v, float base, float tip) {
        CubeListBuilder spike = CubeListBuilder.create()
                .texOffs(48, v).addBox(-1.0F, -base, -1.0F, 2.0F, base, 2.0F)
                .texOffs(56, v).addBox(-0.5F, -base - tip, -0.5F, 1.0F, tip, 1.0F);
        for (int i = 0; i < rows.length; i++) {
            float[] row = rows[i];
            part.addOrReplaceChild("spike_" + i, spike,
                    PartPose.offsetAndRotation(row[0], row[1], row[2], row[3], 0.0F, row[4]));
        }
    }

    /**
     * The head he shows, or none of the three with anything worn on it (a helmet or a skull given by command), which takes
     * its place as it takes Grimmjow's jaw's.
     */
    private static byte headOf(NamedEspada npc) {
        return npc instanceof Aaroniero his && npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? his.head() : -1;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        byte shows = headOf(npc);
        mask.visible = shows == Aaroniero.MASK;
        hair.visible = shows == Aaroniero.FACE;
        capsule.visible = hand.visible = shows == Aaroniero.CAPSULE;
        mass.visible = npc.isReleased();
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), List.of(mass));
    }

    /** The capsule stands in his head's place, so the head and its hat layer are not drawn; released, nor are his legs. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.head.visible = his.hat.visible = headOf(npc) != Aaroniero.CAPSULE;
        his.rightLeg.visible = his.leftLeg.visible = !npc.isReleased();
        his.rightPants.visible = his.leftPants.visible = !npc.isReleased();
    }

    /** His sealed katana or the trident, in either form. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return true;
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() ? LIFT : 0.0F;
    }

    /** The capsule's liquid, once the heads in it are drawn, posed as his head is. */
    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (capsule.visible) {
            liquid.copyFrom(head);
            liquid.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture(npc))), light, overlay);
        }
    }

    /** None with the mask on; his hair with his face bare; the capsule and the hand in the day; released, the mass too. */
    @Override
    protected int shown() {
        return (hair.visible ? 1 : 0) + (capsule.visible ? 1 : 0) + (hand.visible ? 1 : 0) + (mass.visible ? 1 : 0);
    }
}
