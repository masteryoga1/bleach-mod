package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Harribel;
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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Harribel's own look over an NPC's: short, untidy hair and three thin braids, her jacket's very high collar, open in front,
 * and the piece of bone along her jaw that shows there. Built in head and body space as {@link GrimmjowModel}'s parts are,
 * no face of theirs in the plane of one it lies over, on her or on her uniform's shells, so none flickers.
 *
 * <p>Released, the bone, the collar and the braids are gone. A blue mark is under each eye; over her armour are a plate about
 * her neck, a plate and a fin on each shoulder, a skirt of plate and two ribbons behind; and the great blade is over her
 * right hand and forearm. While her release holds her, water stands about her ({@link Harribel#shell}).
 */
final class HarribelModel extends NamedEspadaRenderer.LookModel {
    static final String JAW = "jaw", HAIR = "hair", COLLAR = "collar", BRAIDS = "braids", END = "end", MARKS = "marks",
            PLATE = "plate", FIN = "fin", BLADE = "blade", SKIRT = "skirt", TAIL = "tail", SHELL = "shell";
    /** The size the bone and her marks are drawn at: a pixel of their texture is half one of her skin, so they are fine. */
    private static final float FINE_SCALE = 0.5F;
    /** Her hair's tufts: where each grows from, then how far it leans forward and to her left. */
    private static final float[][] TUFTS = {{-2.6F, -7.2F, -2.4F, 0.8F, -0.8F}, {1.4F, -7.4F, -2.6F, 0.9F, 0.4F},
            {3.0F, -7.0F, 1.2F, -0.4F, 1.1F}, {-0.6F, -7.4F, 2.6F, -1.0F, -0.3F}, {-2.4F, -5.6F, 3.6F, -1.7F, -0.6F}};
    /** Her braids: the point in her hair each grows from, then how far it leans, back or forward, over the collar's rim. */
    private static final float[][] ROOTS = {{-4.3F, -6.2F, -2.6F, -1.2F}, {4.3F, -6.2F, -2.6F, -1.2F},
            {0.0F, -6.2F, 2.6F, 1.2F}};
    /** How far forward the great blade's arm is carried, and the least, so that its point clears the ground: radians. */
    private static final float CARRIED = 0.55F, LEAST = 0.45F;
    /** How fast her ribbons stir a tick, and how far, in radians; and how many sides her shell of water has. */
    private static final float PACE = 0.07F, STIR = 0.08F;
    private static final int SIDES = 8;

    private final ModelPart braids, shell;
    /** What she shows only sealed, and only released. */
    private final List<ModelPart> sealed, released;

    HarribelModel(ModelPart root) {
        super(root);
        braids = body.getChild(BRAIDS);
        shell = root.getChild(SHELL);
        ModelPart jaw = head.getChild(JAW), marks = head.getChild(MARKS);
        jaw.xScale = jaw.yScale = jaw.zScale = marks.xScale = marks.yScale = marks.zScale = FINE_SCALE;
        sealed = List.of(jaw, body.getChild(COLLAR));
        released = List.of(marks, body.getChild(PLATE), body.getChild(FIN + -1), body.getChild(FIN + 1),
                rightArm.getChild(BLADE), rightLeg.getChild(SKIRT), leftLeg.getChild(SKIRT), body.getChild(TAIL + -1),
                body.getChild(TAIL + 1));
    }

    /**
     * The collar's four planes stand past the corners of a turned head but for a sliver. Her braids hang from her body, over
     * its rim, each from so deep in her hair that none leaves it as she turns, its end a tenth aside of its root's planes.
     *
     * <p>Of her release: the plate stands half a pixel out from the armour under it, below her chin; a shoulder's fin is two
     * steps of plate, the upper set back; the blade's sleeve is half a pixel out from her glove, shut over the hand from the
     * elbow down, and the blade, a pixel into it, narrows to a point 24 below her shoulder, a block and a fifth from its top;
     * and each half of the skirt hangs from its own leg, so that she strides through no plate. The shell, a part by itself
     * since it is drawn by itself ({@link #glaze}), is eight upright sides, a leaf leaning in over her from the top of each.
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
        head.addOrReplaceChild(MARKS, CubeListBuilder.create().texOffs(64, 57)
                .addBox(-8.0F, -6.0F, -8.6F, 16.0F, 4.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        body.addOrReplaceChild(PLATE, CubeListBuilder.create().texOffs(64, 0)
                .addBox(-5.5F, -1.3F, -3.5F, 11.0F, 5.0F, 7.0F), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            body.addOrReplaceChild(FIN + side, CubeListBuilder.create().mirror(left)
                    .texOffs(100, 0).addBox(left ? -2.0F : -4.0F, -1.0F, -3.6F, 6.0F, 2.0F, 7.0F)
                    .texOffs(64, 12).addBox(-0.5F, -4.0F, -2.5F, 1.0F, 3.0F, 6.0F)
                    .texOffs(78, 12).addBox(-0.5F, -6.0F, 0.5F, 1.0F, 2.0F, 4.0F),
                    PartPose.offsetAndRotation(side * 6.5F, -2.2F, 0.0F, 0.0F, 0.0F, side * 0.2F));
            body.addOrReplaceChild(TAIL + side, CubeListBuilder.create().mirror(left).texOffs(92, 44)
                    .addBox(-1.0F, 0.0F, 0.0F, 2.0F, 12.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                    PartPose.offset(side * 1.6F, 11.0F, 3.8F));
            mesh.getRoot().getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(SKIRT, CubeListBuilder.create()
                    .mirror(left).texOffs(64, 43).addBox(left ? -2.3F : -4.7F, -0.7F, -3.6F, 7.0F, 7.0F, 7.0F, open),
                    PartPose.ZERO);
        }
        mesh.getRoot().getChild("right_arm").addOrReplaceChild(BLADE, CubeListBuilder.create()
                .texOffs(92, 11).addBox(-4.5F, 4.0F, -3.5F, 7.0F, 8.0F, 7.0F)
                .texOffs(64, 26).addBox(-2.0F, 11.0F, -4.5F, 2.0F, 8.0F, 9.0F)
                .texOffs(86, 26).addBox(-1.5F, 18.0F, -3.0F, 1.0F, 4.0F, 6.0F)
                .texOffs(102, 26).addBox(-1.5F, 22.0F, -1.5F, 1.0F, 2.0F, 3.0F), PartPose.ZERO);
        PartDefinition shell = mesh.getRoot().addOrReplaceChild(SHELL, CubeListBuilder.create(),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        for (int i = 0; i < SIDES; i++) {
            shell.addOrReplaceChild(SHELL + i, CubeListBuilder.create().texOffs(64, 64)
                    .addBox(-5.5F, -33.0F, -13.0F, 11.0F, 33.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                    PartPose.rotation(0.0F, i * Mth.TWO_PI / SIDES, 0.0F))
                    .addOrReplaceChild(SHELL, CubeListBuilder.create().texOffs(75, 64)
                    .addBox(-5.5F, -14.0F, 0.0F, 11.0F, 14.0F, 0.0F, EnumSet.of(Direction.NORTH)),
                    PartPose.offsetAndRotation(0.0F, -33.0F, -13.0F, -1.1F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /**
     * To throw, her blade is drawn back low behind her; spent, it hangs by her side once its stroke is over. The great blade
     * is carried a little forward, held out where she looks as a Cero gathers at its point, drawn back for La Gota, and for
     * Hirviendo set upright before her, its point in the ground and her other hand to it.
     * For Cascada both arms go straight up, then bring the blade down before her, in vanilla's own crouch.
     */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Harribel her)) {
            return;
        }
        if (her.act() == Harribel.AIMED) {
            his.rightArm.setRotation(his.head.xRot - Mth.HALF_PI, his.head.yRot, 0.0F);
        } else if (her.act() == Harribel.GOTA && his.attackTime <= 0.0F) {
            his.rightArm.setRotation(1.0F, 0.0F, 0.7F);
        } else if (her.act() == Harribel.POINT_DOWN) {
            his.rightArm.setRotation(-0.25F, -0.6F, 0.0F);
            his.leftArm.setRotation(-0.75F, 0.7F, 0.0F);
        } else if (her.act() == Harribel.OVERHEAD) {
            his.rightArm.setRotation(-Mth.PI, 0.0F, 0.25F);
            his.leftArm.setRotation(-Mth.PI, 0.0F, -0.45F);
        } else if (her.act() == Harribel.FALLING) {
            his.body.xRot = 0.5F;
            his.body.y = 3.2F;
            his.head.y = 4.2F;
            his.rightArm.y = his.leftArm.y = 5.2F;
            his.rightLeg.z = his.leftLeg.z = 4.0F;
            his.rightArm.setRotation(-1.0F, -0.3F, 0.0F);
            his.leftArm.setRotation(-1.0F, 0.5F, 0.0F);
        } else if (her.isReleased()) {
            his.rightArm.xRot = Math.min(his.rightArm.xRot - CARRIED, -LEAST);
        } else if (her.act() == Harribel.DRAWN || her.act() == Harribel.SPENT && his.attackTime <= 0.0F) {
            his.rightArm.setRotation(her.act() == Harribel.DRAWN ? 1.0F : 0.15F, 0.0F, 0.2F);
        }
    }

    /** Anything worn on her head (a helmet or a skull given by command) hides all she has on it, and her braids with it. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        braids.visible = head.visible && !npc.isReleased();
        sealed.forEach(part -> part.visible = !npc.isReleased());
        released.forEach(part -> part.visible = npc.isReleased());
        for (int side = -1; side <= 1; side += 2) {
            body.getChild(TAIL + side).xRot = 0.3F + Mth.sin(ageInTicks * PACE + side) * STIR;
        }
        shell.yScale = npc instanceof Harribel her ? her.shell(ageInTicks) : 0.0F;
    }

    /** The water about her, rising from the ground till it meets over her head, and gone as it bursts. */
    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (shell.yScale > 0.0F) {
            shell.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(texture(npc))), light, overlay);
        }
    }

    /** None sealed; released, each part of it, but for the water. */
    @Override
    protected int shown() {
        return (int) released.stream().filter(part -> part.visible).count();
    }
}
