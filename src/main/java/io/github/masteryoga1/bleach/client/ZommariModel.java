package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Zommari;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Zommari's own look over an NPC's: the low row of short points his mask left over the crown of his shaved head, the lines
 * on his brow and the marks at his jaw, small white earrings, a string of white beads, and his loose jacket's high collar
 * and wide sleeves. Built in head, body and arm space as {@link GrimmjowModel}'s parts are, no face of theirs in the plane
 * of one it lies over, on him or on his uniform's shells, so none flickers.
 *
 * <p>Released, his face and its marks stay as they were, in a hood shaped as a skull; a collar stands about his neck and a
 * dome over each shoulder; and he has no legs, but a great ribbed bulb on the ground, a pale face low on every other rib.
 * His seven great eyes are parts by themselves, each named as its {@link Zommari.Eye} is and set where that says.
 *
 * <p>In El Embrión the bulb's ribs rise and shut over him. From then on the seven are drawn back to front, as shut lids,
 * and once it is spent eight eyes stand on his brow where the eight lines were.
 */
final class ZommariModel extends NamedEspadaRenderer.LookModel {
    static final String FINE = "fine", COLLAR = "collar", SLEEVE = "sleeve",
            HOOD = "hood", MANTLE = "mantle", BULB = "bulb", RIB = "rib_", JOINT = "joint", FACE = "face";
    /** How far up he stands released, in blocks, and where the ground then is under his body's space, in pixels. */
    static final float LIFT = Zommari.RELEASED_EYES - 1.75F, GROUND = 24.0F + LIFT * 16.0F;
    /** How far his head leans to one side while his hands are folded, in radians. */
    private static final float TILT = 0.2F;
    /**
     * A rib's four pieces from the ground up, each on the end of the one before: how wide, long and deep it is, how far its
     * top leans out from that one's way, in radians, and where its texture starts, at 68 down. The first starts 9 out.
     */
    private static final float[][] PIECES = {{7.0F, 10.0F, 4.0F, 0.52F, 0.0F}, {8.0F, 12.0F, 5.0F, -0.52F, 22.0F},
            {7.0F, 10.0F, 4.0F, -0.42F, 48.0F}, {5.0F, 9.0F, 4.0F, -0.56F, 70.0F}};
    private static final int RIBS = 10;
    /** Shut over him, how wide and how long each rib's two upper pieces are drawn, and how those then lean, in radians. */
    private static final float SHUT_WIDE = 1.4F, SHUT_LONG = 3.1F, SHUT_SIDE = -0.1F, SHUT_TOP = -1.25F;
    /** What the eye he opens ({@link Zommari#eye}) is darkened to, in its own light: all its white, to amber. */
    private static final int OPEN = 0xFFD08A28;
    /** The size his fine parts are drawn at, so that a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** Where his mask's points stand from front to back, and where the beads hang, from the lowest up each side: fine. */
    private static final float[] POINTS = {-6.4F, -3.2F, 0.0F, 3.2F, 6.4F};
    private static final float[][] BEADS = {{0.0F, 9.0F}, {2.1F, 8.4F}, {4.2F, 7.0F}, {5.8F, 4.9F}, {6.8F, 2.7F}};

    private final ModelPart bulb;
    /** What only his sealed look has, and what only his release gives him: three parts, his seven great eyes, his brow's. */
    private final List<ModelPart> before, after;
    private boolean opened;

    ZommariModel(ModelPart root) {
        super(root);
        bulb = root.getChild(BULB);
        before = List.of(body.getChild(FINE), body.getChild(COLLAR), rightArm.getChild(SLEEVE), leftArm.getChild(SLEEVE));
        after = new ArrayList<>(List.of(head.getChild(HOOD), body.getChild(MANTLE), bulb));
        scale(head.getChild(FINE), FINE_SCALE);
        scale(body.getChild(FINE), FINE_SCALE);
        // A little larger than his other fine parts, so that it holds his mask's points and his earrings.
        scale(head.getChild(HOOD), 0.52F);
        for (int i = 0; i < RIBS; i += 2) {
            scale(bulb.getChild(RIB + i).getChild(JOINT).getChild(FACE), FINE_SCALE);
        }
        for (Zommari.Eye eye : Zommari.Eye.values()) {
            ModelPart part = bearer(eye).getChild(eye.name());
            scale(part, eye == Zommari.Eye.BROW ? FINE_SCALE : eye.width * 2.0F);
            after.add(part);
        }
    }

    private static void scale(ModelPart part, float scale) {
        part.xScale = part.yScale = part.zScale = scale;
    }

    /** What bears this eye, and turns it: his head, his bulb or his body. */
    private ModelPart bearer(Zommari.Eye eye) {
        return eye == Zommari.Eye.BROW ? head : onBulb(eye) ? bulb : body;
    }

    private static boolean onBulb(Zommari.Eye eye) {
        return eye == Zommari.Eye.RIGHT_BULB || eye == Zommari.Eye.LEFT_BULB;
    }

    /**
     * Fine, on his head: each point a foot sunk a quarter of a pixel into his crown and a thinner tip; a plane before his
     * whole face, clear but for its lines and marks; an earring under each ear. Fine, on his chest: the beads, sunk into
     * the jacket. The collar's four planes stand about his neck, past the corners of a turned head but for a sliver, open
     * before his throat; each sleeve hangs over the jacket's own from above the elbow to the wrist, open at the hand.
     *
     * <p>Of his release: the hood's front is clear but for its edge about his face, its crown raised over his own with the
     * skull's eyes in it; the collar lies on his shoulders, under his mouth, and each dome over the top of an arm; the
     * ribs stand in a ring, sunk in each other, and close about his waist. Each great eye is 8 by 6 pixels of its own size.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), body = root.getChild("body");
        CubeListBuilder fine = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH));
        for (float z : POINTS) {
            fine.texOffs(32, 16).addBox(-1.0F, -17.5F, z - 1.0F, 2.0F, 2.0F, 2.0F)
                    .texOffs(40, 16).addBox(-0.5F, -19.0F, z - 0.5F, 1.0F, 2.0F, 1.0F);
        }
        fine.addBox(-8.9F, -7.8F, -0.5F, 1.0F, 2.0F, 1.0F).addBox(7.9F, -7.8F, -0.5F, 1.0F, 2.0F, 1.0F);
        root.getChild("head").addOrReplaceChild(FINE, fine, PartPose.ZERO);
        CubeListBuilder beads = CubeListBuilder.create().texOffs(32, 20);
        for (float[] bead : BEADS) {
            beads.addBox(bead[0] - 1.0F, bead[1], -7.4F, 2.0F, 2.0F, 2.0F);
            if (bead[0] > 0.0F) {
                beads.addBox(-bead[0] - 1.0F, bead[1], -7.4F, 2.0F, 2.0F, 2.0F);
            }
        }
        body.addOrReplaceChild(FINE, beads, PartPose.ZERO);
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(16, 0)
                .addBox(-6.0F, -2.7F, -5.5F, 12.0F, 3.0F, 11.0F, EnumSet.of(Direction.NORTH, Direction.EAST,
                        Direction.SOUTH, Direction.WEST)), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        root.getChild("right_arm").addOrReplaceChild(SLEEVE, CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4.7F, 3.0F, -3.5F, 7.0F, 5.0F, 7.0F, open), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild(SLEEVE, CubeListBuilder.create().texOffs(0, 16).mirror()
                .addBox(-2.3F, 3.0F, -3.5F, 7.0F, 5.0F, 7.0F, open), PartPose.ZERO);
        root.getChild("head").addOrReplaceChild(HOOD, CubeListBuilder.create()
                .texOffs(0, 32).addBox(-9.0F, -17.0F, -9.0F, 18.0F, 18.0F, 18.0F)
                .texOffs(64, 0).addBox(-7.0F, -21.0F, -7.0F, 14.0F, 4.0F, 14.0F), PartPose.ZERO);
        CubeListBuilder mantle = CubeListBuilder.create().texOffs(64, 18).addBox(-5.5F, -0.1F, -5.0F, 11.0F, 3.0F, 10.0F);
        for (float side : new float[] {-6.4F, 6.4F}) {
            mantle.mirror(side > 0.0F).texOffs(102, 18).addBox(side - 3.0F, -3.2F, -3.5F, 6.0F, 4.0F, 7.0F)
                    .texOffs(106, 29).addBox(side - 2.0F, -4.2F, -2.5F, 4.0F, 1.0F, 5.0F);
        }
        body.addOrReplaceChild(MANTLE, mantle, PartPose.ZERO);
        PartDefinition bulb = root.addOrReplaceChild(BULB, CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < RIBS; i++) {
            float way = i * Mth.TWO_PI / RIBS;
            PartDefinition piece = bulb;
            for (int j = 0; j < PIECES.length; j++) {
                float[] size = PIECES[j];
                piece = piece.addOrReplaceChild(j == 0 ? RIB + i : JOINT, CubeListBuilder.create().texOffs((int) size[4], 68)
                        .addBox(-size[0] / 2.0F, -size[1], 0.0F, size[0], size[1], size[2]), j == 0
                        ? PartPose.offsetAndRotation(-Mth.sin(way) * 9.0F, GROUND, -Mth.cos(way) * 9.0F, size[3], way, 0.0F)
                        : PartPose.offsetAndRotation(0.0F, -PIECES[j - 1][1], 0.0F, size[3], 0.0F, 0.0F));
                if (j == 1 && i % 2 == 0) {
                    piece.addOrReplaceChild(FACE, CubeListBuilder.create().texOffs(72, 40)
                            .addBox(-6.0F, -7.0F, -1.6F, 12.0F, 14.0F, 2.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
                }
            }
        }
        CubeListBuilder great = CubeListBuilder.create().texOffs(72, 32).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 2.0F);
        for (Zommari.Eye eye : EnumSet.complementOf(EnumSet.of(Zommari.Eye.BROW))) {
            (onBulb(eye) ? bulb : body).addOrReplaceChild(eye.name(), great, PartPose.offsetAndRotation(eye.left * 16.0F,
                    GROUND - eye.up * 16.0F, -eye.ahead * 16.0F, 0.0F, eye.turn, 0.0F));
        }
        root.getChild("head").addOrReplaceChild(Zommari.Eye.BROW.name(), CubeListBuilder.create().texOffs(104, 44)
                .addBox(-8.0F, -16.0F, -8.8F, 16.0F, 6.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 96);
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        before.forEach(part -> part.visible = !npc.isReleased());
        after.forEach(part -> part.visible = npc.isReleased());
        Zommari his = (Zommari) npc;
        float shut = his.shuts(ageInTicks);
        for (int i = 0; i < RIBS; i++) {
            ModelPart side = bulb.getChild(RIB + i).getChild(JOINT).getChild(JOINT), top = side.getChild(JOINT);
            side.xScale = Mth.lerp(shut, 1.0F, SHUT_WIDE);
            side.yScale = Mth.lerp(shut, 1.0F, SHUT_LONG);
            side.xRot = Mth.lerp(shut, PIECES[2][3], SHUT_SIDE);
            top.xRot = Mth.lerp(shut, PIECES[3][3], SHUT_TOP);
        }
        after.subList(3, 10).forEach(eye -> eye.zScale = eye.xScale * (his.embrion() == Zommari.WHOLE ? 1.0F : -0.25F));
        after.getLast().visible = his.embrion() == Zommari.SPENT;
    }

    /** The eye he opens, drawn again over itself, as it now is: a part he shows more. */
    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        opened = npc instanceof Zommari his && his.isReleased() && his.eye() > 0;
        if (opened) {
            Zommari.Eye eye = Zommari.Eye.values()[((Zommari) npc).eye() - 1];
            ModelPart bearer = bearer(eye);
            poseStack.pushPose();
            bearer.translateAndRotate(poseStack);
            bearer.getChild(eye.name()).render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(npc))),
                    LightTexture.FULL_BRIGHT, overlay, OPEN);
            poseStack.popPose();
        }
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), List.of(bulb));
    }

    /** Released, his bulb is in his legs' place; and his head leans while his hands are folded, as nothing else tilts it. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.rightLeg.visible = his.leftLeg.visible = !npc.isReleased();
        his.rightPants.visible = his.leftPants.visible = !npc.isReleased();
        his.head.zRot = folds(npc) ? TILT : 0.0F;
    }

    @Override
    protected boolean folds(NamedEspada npc) {
        return npc instanceof Zommari espada && espada.folded();
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() ? LIFT : 0.0F;
    }

    /** None sealed; released, his hood, his collar with its domes, his bulb and his eyes, the open one twice. */
    @Override
    protected int shown() {
        return (int) after.stream().filter(part -> part.visible).count() + (opened ? 1 : 0);
    }
}
