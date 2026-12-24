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
 * ground with eight tentacles about it. It is hung from no part of his, so his swings do not turn it. The tentacles sway
 * and coil, the faces of Hollows he ate come up in the flesh and sink, and the capsule's two heads bob, by his age alone
 * ({@link #move}).
 */
final class AaronieroModel extends NamedEspadaRenderer.LookModel {
    static final String MASK = "mask", HAIR = "hair", CAPSULE = "capsule", LIQUID = "liquid", COLLAR = "collar",
            HAND = "hand", MASS = "mass", TENTACLE = "tentacle_", JOINT = "joint", EATEN = "eaten_", UPPER = "upper",
            LOWER = "lower";
    /** How far up his top stands released, in blocks: his drawn eyes, 1.75 up on his feet, come to where his box's are. */
    static final float LIFT = Aaroniero.GREAT_EYES - 1.75F;
    /** How many tentacles the mass has, and how many times the size of its boxes it is drawn, to keep its texture small. */
    static final int TENTACLES_ROUND = 8;
    private static final float MASS_SCALE = 2.0F;
    /**
     * The tentacles' two poses, low over the ground and raised, by turns: how far out and up each one's foot is, then how
     * far it leans out from straight up, then each of its two joints from the piece before, in radians. The low ones are
     * as low as {@link #CURL} and {@link #TIP_CURL} let them be: at the bottom of their sway they all but touch the ground.
     */
    private static final float[][] COILS = {{6.0F, 3.9F, 0.8F, 1.4F, 0.7F}, {4.0F, 9.0F, 0.6F, 1.1F, 0.9F}};
    /**
     * How fast a tentacle moves a tick, how far each way it sways about its foot and its joints coil, how far each piece
     * comes behind the one it hangs from and each tentacle behind the last, in radians.
     */
    private static final float PACE = 0.08F, SWAY = 0.3F, CURL = 0.3F, TIP_CURL = 0.45F, LAG = 1.0F, NEXT = 2.0F;
    /** The tentacles raised for a lash: how far each piece leans out from the one before, how fast and far it trembles. */
    private static final float RAISED = 0.3F, TREMBLE_PACE = 1.5F, TREMBLE = 0.12F;
    /**
     * The eaten faces' two places, on the mass's lowest step and the next by turns, two to a side: how far along it, up and
     * out from the mass's middle each one's middle is as it breaks the flesh; clear of the tentacles however they sway,
     * though the low ones brush them while raised.
     */
    private static final float[][] SIDES = {{3.5F, 3.5F, 8.0F}, {-2.5F, 11.0F, 5.0F}};
    private static final int EATEN_ROUND = 8;
    /**
     * How far a face leans out, so it comes up brow first and lies in no plane of the flesh; how fast it moves a tick; and
     * how far each way: enough to sink from sight, and less than its own depth, so its back never shows.
     */
    private static final float EATEN_LEAN = 0.2F, EATEN_PACE = 0.04F, EATEN_RISE = 1.1F;
    /** How fast the capsule's two heads bob a tick, and how far the upper rises from its place and the lower sinks. */
    private static final float BOB_PACE = 0.06F, RISES = 0.6F, SINKS = 1.2F;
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

    private final ModelPart mask, hair, capsule, upper, lower, liquid, hand, mass;

    AaronieroModel(ModelPart root) {
        super(root);
        mask = head.getChild(MASK);
        hair = head.getChild(HAIR);
        capsule = head.getChild(CAPSULE);
        upper = capsule.getChild(UPPER);
        lower = capsule.getChild(LOWER);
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
     * below, the last about his waist, an eaten Hollow's mask in each side of the lower two.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(MASK, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -14.0F, -4.5F, 9.0F, 14.0F, 9.0F, new CubeDeformation(0.2F))
                .texOffs(36, 0).addBox(-3.5F, -16.0F, -3.5F, 7.0F, 2.0F, 7.0F), PartPose.ZERO);
        spikes(head.addOrReplaceChild(HAIR, CubeListBuilder.create(), PartPose.ZERO), SPIKES, 24, 2.0F, 2.0F);
        PartDefinition capsule = head.addOrReplaceChild(CAPSULE, CubeListBuilder.create()
                .texOffs(0, 38).addBox(-3.5F, -12.3F, -3.5F, 7.0F, 12.0F, 7.0F), PartPose.ZERO);
        capsule.addOrReplaceChild(UPPER, small(28), PartPose.offset(-0.4F, -9.1F, 0.0F));
        capsule.addOrReplaceChild(LOWER, small(40), PartPose.offset(0.4F, -4.6F, 0.0F));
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
        CubeListBuilder eaten = CubeListBuilder.create().texOffs(64, 44).addBox(-2.0F, -2.5F, 0.0F, 4.0F, 5.0F, 2.0F);
        for (int i = 0; i < EATEN_ROUND; i++) {
            float[] at = SIDES[i % 2];
            float way = (i / 2) * Mth.HALF_PI, sin = Mth.sin(way), cos = Mth.cos(way);
            mass.addOrReplaceChild(EATEN + i, eaten, PartPose.offsetAndRotation(cos * at[0] - sin * at[2], -at[1],
                    -sin * at[0] - cos * at[2], EATEN_LEAN, way, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** One of the capsule's two heads about its own middle, a cube and its flats, its face's texture from ({@code u}, 38). */
    private static CubeListBuilder small(int u) {
        return CubeListBuilder.create()
                .texOffs(u, 38).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F)
                .texOffs(52, 38).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F)
                .texOffs(52, 42).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F);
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
        // Dead, he is held as he was at his last living tick, for a body lies dying for a second and still ages.
        move(npc.deathTime > 0 ? npc.tickCount - npc.deathTime + 1 : ageInTicks,
                npc instanceof Aaroniero his && his.winds() == Aaroniero.LASH);
    }

    /**
     * Poses all of him that moves by itself, afresh for each body, since they share these parts. His age stands still while
     * the game is paused, and so does he.
     */
    private void move(float age, boolean raised) {
        for (int i = 0; i < TENTACLES_ROUND; i++) {
            ModelPart tentacle = mass.getChild(TENTACLE + i), joint = tentacle.getChild(JOINT), tip = joint.getChild(JOINT);
            float beat = age * PACE - i * NEXT;
            float lean = RAISED + Mth.sin(age * TREMBLE_PACE - i * NEXT) * TREMBLE;
            tentacle.xRot = raised ? lean : tentacle.getInitialPose().xRot;
            tentacle.yRot = tentacle.getInitialPose().yRot + Mth.sin(beat) * SWAY;
            joint.xRot = raised ? lean : joint.getInitialPose().xRot + Mth.sin(beat - LAG) * CURL;
            tip.xRot = raised ? lean : tip.getInitialPose().xRot + Mth.sin(beat - 2.0F * LAG) * TIP_CURL;
        }
        for (int i = 0; i < EATEN_ROUND; i++) {
            ModelPart eaten = mass.getChild(EATEN + i);
            float rise = Mth.sin(age * EATEN_PACE - i * NEXT) * EATEN_RISE;
            eaten.x = eaten.getInitialPose().x - Mth.sin(eaten.yRot) * rise;
            eaten.z = eaten.getInitialPose().z - Mth.cos(eaten.yRot) * rise;
        }
        // Each only away from the other, so they never meet, and never as far as the glass.
        upper.y = upper.getInitialPose().y - (0.5F + 0.5F * Mth.sin(age * BOB_PACE)) * RISES;
        lower.y = lower.getInitialPose().y + (0.5F + 0.5F * Mth.sin(age * BOB_PACE - LAG)) * SINKS;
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
