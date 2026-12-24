package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Szayelaporro;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Szayelaporro's own look over an NPC's: hair to his shoulders, the spectacle frame his mask left him, a high collar and
 * his coat's tails. Built in head, body and leg space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane
 * of one it lies over, on him or on his uniform's shells, so none flickers.
 *
 * <p>Released he has no legs and no tails, but a skirt of pale strands from his waist to the ground, four long fingers on
 * each hand, and four wings like bare branches from his back: folded round before him while his release holds him, then
 * open ({@link Szayelaporro#unfolded}). For his Teatro de Títere the upper right one draws back, then falls round before
 * him and opens again. The strands and the wings sway a little, by his age alone.
 */
final class SzayelaporroModel extends NamedEspadaRenderer.LookModel {
    static final String HAIR = "hair", FRAME = "frame", COLLAR = "collar", TAILS = "tails",
            FINGERS = "fingers", SKIRT = "skirt", STRAND = "strand_", WING = "wing_", JOINT = "joint";
    /** How far up he stands released, in blocks: his drawn eyes, 1.75 up on his feet, come to where his box's are. */
    static final float LIFT = Szayelaporro.RELEASED_EYES - 1.75F;
    /** How many strands his skirt has, and how far each leans out from hanging, by turns, in radians. */
    private static final int STRANDS = 16;
    private static final float[] LEANS = {0.12F, 0.28F};
    /**
     * An upper wing's poses and a lower's, folded and open: for each of its three pieces, from his back out, how far it
     * turns forward and then outward from the piece before, in radians. Folded, the first goes straight out, the next
     * forward and the last back across him.
     */
    private static final float[][] FOLDED = {{0.0F, 1.45F, 1.5F, 0.0F, 1.5F, 0.0F}, {0.0F, 1.75F, 1.5F, 0.0F, 1.5F, 0.0F}},
            OPEN = {{-0.4F, 0.95F, 0.1F, -0.5F, 0.2F, 0.65F}, {-0.3F, 2.0F, 0.1F, -0.6F, 0.2F, 0.5F}};
    /** The upper right wing's third: raised behind him, its tip bent forward over his head. */
    private static final float[] DRAWN = {-1.1F, 0.7F, 0.5F, 0.2F, 0.9F, -0.3F};
    /** How fast the strands and the wings sway a tick, and how far each way, in radians. */
    private static final float PACE = 0.07F, SWAY = 0.05F;

    private final ModelPart skirt;
    /** His four wings, and all that his release gives him. */
    private final List<ModelPart> wings, all;

    SzayelaporroModel(ModelPart root) {
        super(root);
        skirt = body.getChild(SKIRT);
        wings = IntStream.range(0, 4).mapToObj(i -> body.getChild(WING + i)).toList();
        all = Stream.concat(Stream.of(skirt, rightArm.getChild(FINGERS), leftArm.getChild(FINGERS)), wings.stream()).toList();
    }

    /**
     * The hair down the back of his head to 2 pixels under his shoulders, behind the jacket's shell, and down each side
     * into it, the left mirrored, a fifth of a pixel off his head and each back a tenth from the next; the frame one plane
     * before his eyes, clear where a lens would be, its arms lost under the hair; the collar three planes standing from the
     * jacket about his chin, open at the back, where the hair falls. Each half of his coat's tails hangs from its own leg,
     * two planes outside the boot's shell, so that he strides through no cloth and the coat parts in front and behind.
     *
     * <p>Of his release: the strands stand in a ring about his waist, their tops under the robe's hem as the fingers' are in
     * its cuffs; the wings, the right ones even and the upper two first, grow from within its back, no piece as thick as
     * the one it comes from.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-4.5F, -8.0F, 4.2F, 9.0F, 10.0F, 1.0F)
                .texOffs(36, 0).addBox(-5.2F, -7.9F, -3.9F, 1.0F, 7.0F, 9.0F)
                .mirror().addBox(4.2F, -7.9F, -3.9F, 1.0F, 7.0F, 9.0F), PartPose.ZERO);
        head.addOrReplaceChild(FRAME, CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -5.0F, -4.3F, 8.0F, 3.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        PartDefinition body = root.getChild("body");
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 16)
                .addBox(-5.5F, -2.0F, -5.0F, 11.0F, 2.0F, 10.0F,
                        EnumSet.of(Direction.NORTH, Direction.EAST, Direction.WEST)), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild(TAILS, CubeListBuilder.create().texOffs(42, 16)
                .addBox(-3.2F, 0.0F, -2.8F, 5.0F, 8.0F, 6.0F, EnumSet.of(Direction.WEST, Direction.SOUTH)), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild(TAILS, CubeListBuilder.create().texOffs(42, 16)
                .addBox(-1.8F, 0.0F, -2.8F, 5.0F, 8.0F, 6.0F, EnumSet.of(Direction.EAST, Direction.SOUTH)), PartPose.ZERO);
        PartDefinition skirt = body.addOrReplaceChild(SKIRT, CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 0.0F));
        CubeListBuilder strand = CubeListBuilder.create().texOffs(0, 32).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 17.0F, 1.0F);
        for (int i = 0; i < STRANDS; i++) {
            float way = i * Mth.TWO_PI / STRANDS;
            skirt.addOrReplaceChild(STRAND + i, strand, PartPose.offsetAndRotation(
                    -Mth.sin(way) * 4.0F, 0.0F, -Mth.cos(way) * 2.0F, -LEANS[i % 2], way, 0.0F));
        }
        for (String arm : new String[] {"right_arm", "left_arm"}) {
            PartDefinition fingers = root.getChild(arm).addOrReplaceChild(FINGERS, CubeListBuilder.create(),
                    PartPose.offset(arm.equals("right_arm") ? -1.0F : 1.0F, 9.5F, 0.0F));
            for (int i = 0; i < 4; i++) {
                fingers.addOrReplaceChild("finger_" + i, CubeListBuilder.create().texOffs(8, 32)
                                .addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(-0.15F)),
                        PartPose.offsetAndRotation(0.0F, 0.0F, i * 1.1F - 1.65F, i * 0.1F - 0.15F, 0.0F, 0.0F));
            }
        }
        for (int i = 0; i < 4; i++) {
            float side = i % 2 == 0 ? -1.0F : 1.0F;
            PartDefinition wing = body.addOrReplaceChild(WING + i, CubeListBuilder.create().texOffs(12, 32)
                    .addBox(-1.0F, -13.0F, -1.0F, 2.0F, 13.0F, 2.0F),
                    PartPose.offset(side * 1.5F, i < 2 ? 2.0F : 6.0F, 2.6F));
            PartDefinition joint = wing.addOrReplaceChild(JOINT, CubeListBuilder.create().texOffs(20, 32)
                    .addBox(-0.5F, -12.0F, -0.5F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.1F)),
                    PartPose.offset(0.0F, -12.5F, 0.0F));
            joint.addOrReplaceChild(JOINT, CubeListBuilder.create().texOffs(24, 32)
                    .addBox(-0.5F, -11.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offset(0.0F, -11.5F, 0.0F));
            twig(wing, -7.0F, side * 0.8F);
            twig(joint, -4.0F, side * -0.8F);
            twig(joint, -8.0F, side * 0.8F);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Grows a twig from this piece of a wing, this far along it and leaning this far from its way. */
    private static void twig(PartDefinition piece, float y, float lean) {
        piece.addOrReplaceChild("twig" + y, CubeListBuilder.create().texOffs(28, 32)
                .addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, y, 0.0F, 0.0F, 0.0F, lean));
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides his hair and his frame, as Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        rightLeg.visible = leftLeg.visible = !released;
        all.forEach(part -> part.visible = released);
        for (int i = 0; i < STRANDS; i++) {
            skirt.getChild(STRAND + i).xRot = -LEANS[i % 2] + Mth.sin(ageInTicks * PACE - i * 2.0F) * SWAY;
        }
        for (int i = 0; i < wings.size(); i++) {
            ModelPart piece = wings.get(i);
            boolean draws = i == 0 && npc instanceof Szayelaporro his && his.winds() == Szayelaporro.TITERE;
            float[] folded = draws ? OPEN[0] : FOLDED[i / 2], opened = draws ? DRAWN : OPEN[i / 2];
            float open = npc instanceof Szayelaporro espada ? espada.unfolded(ageInTicks, i) : 1.0F;
            float side = i % 2 == 0 ? -1.0F : 1.0F, sway = Mth.sin(ageInTicks * PACE - i / 2) * SWAY;
            for (int turn = 0; turn < folded.length; turn += 2) {
                piece = turn == 0 ? piece : piece.getChild(JOINT);
                piece.xRot = Mth.lerp(open, folded[turn], opened[turn]) + sway;
                piece.zRot = side * Mth.lerp(open, folded[turn + 1], opened[turn + 1]);
            }
        }
    }

    /** Released, his skirt is in his legs' place. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.rightLeg.visible = his.leftLeg.visible = !npc.isReleased();
        his.rightPants.visible = his.leftPants.visible = !npc.isReleased();
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() ? LIFT : 0.0F;
    }

    /** None sealed; released, his skirt, each hand's fingers and each wing. */
    @Override
    protected int shown() {
        return (int) all.stream().filter(part -> part.visible).count();
    }
}
