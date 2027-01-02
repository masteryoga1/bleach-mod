package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.fullbring.FullbringKind;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * Complete Fullbring's armour, grown over whoever drew out the soul of what it cherishes: a dark wrap with a rib cage and
 * a spine of bone about a core of light, a collar open at the throat, plates on the shoulders, forearms and hips, and two
 * strips of cloth from the waist. To it the cherished object adds a part of its own, where it is held or worn: a weapon
 * feathers of bone down the main arm and a horn on its shoulder, boots greaves with feathers swept back from the heels,
 * and a keepsake a dial of eight plates that turns slowly behind the back. It reads two 128x64 textures of one layout, the
 * bone and its light (see {@link CompleteFullbringLayer}). The head carries nothing, so the face and any mask stay seen,
 * and nothing rises over the eyes to hide what its wearer fights from the camera behind it.
 */
final class CompleteFullbringModel<T extends LivingEntity> extends HumanoidModel<T> {
    /** How much larger than the body: over a chestplate's 1.0 and under a Bankai's coat at 1.1. */
    private static final float GROWTH = 1.07F;
    /** That much larger round a limb and no longer, so a plate ends where its box does. */
    private static final CubeDeformation ROUND = new CubeDeformation(GROWTH, 0.0F, GROWTH);
    /** How far the strips hang out behind standing still, and how much of a leg's stride they swing out more. */
    private static final float STRIPS_HANG = 0.1F, STRIPS_SWING = 0.6F;
    /** The plates of a keepsake's dial, how far they stand from its middle, and how far it turns in a tick, in radians. */
    private static final int DIAL_PLATES = 8;
    private static final float DIAL_RADIUS = 6.5F, DIAL_TURN = 0.02F;
    private static final String SUIT = "suit", ARM_FEATHERS = "arm_feathers", GREAVE = "greave", DIAL = "dial",
            RIGHT_STRIP = "right_strip", LEFT_STRIP = "left_strip";

    private final ModelPart bodySuit, rightStrip, leftStrip, dial;

    CompleteFullbringModel(ModelPart root) {
        super(root);
        bodySuit = body.getChild(SUIT);
        rightStrip = bodySuit.getChild(RIGHT_STRIP);
        leftStrip = bodySuit.getChild(LEFT_STRIP);
        dial = body.getChild(DIAL);
    }

    /** The mesh: the seven parts a humanoid model needs, each holding the plates that move with it. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition suit = body.addOrReplaceChild(SUIT, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(GROWTH)), PartPose.ZERO);
        suit.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 3.2F, -0.35F, 0.0F, 0.0F));
        dial(body.addOrReplaceChild(DIAL, CubeListBuilder.create()
                .texOffs(0, 40).addBox(-8.0F, -8.0F, 0.0F, 16.0F, 16.0F, 0.0F), PartPose.offset(0.0F, 6.0F, 6.5F)));
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            suit.addOrReplaceChild(name + "_collar", box(side, 24, 5, -0.5F, -3.0F, -1.5F, 1.0F, 3.0F, 5.0F),
                    PartPose.offsetAndRotation(side * 4.7F, 0.5F, 0.0F, 0.0F, 0.0F, side * 0.3F));
            suit.addOrReplaceChild(side < 0 ? RIGHT_STRIP : LEFT_STRIP,
                    box(side, 112, 0, -2.0F, 0.0F, 0.0F, 4.0F, 11.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.6F, 11.0F, 3.1F, STRIPS_HANG, 0.0F, -side * 0.08F));
            arm(root.addOrReplaceChild(name + "_arm", CubeListBuilder.create(),
                    PartPose.offset(side * 5.0F, 2.0F, 0.0F)), side);
            leg(root.addOrReplaceChild(name + "_leg", CubeListBuilder.create(),
                    PartPose.offset(side * 1.9F, 12.0F, 0.0F)), side);
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** An arm's plates: two on the shoulder and one round the forearm, and what a weapon adds to it. */
    private static void arm(PartDefinition arm, int side) {
        PartDefinition suit = arm.addOrReplaceChild(SUIT, box(side, 84, 0, -1.0F, 4.0F, -2.0F, 4.0F, 5.0F, 4.0F, ROUND),
                PartPose.ZERO);
        suit.addOrReplaceChild("upper_plate", box(side, 48, 0, -1.4F, -3.7F, -3.5F, 6.0F, 2.0F, 7.0F),
                PartPose.rotation(0.0F, 0.0F, -side * 0.18F));
        suit.addOrReplaceChild("lower_plate", box(side, 48, 9, -0.6F, -1.9F, -3.3F, 5.0F, 2.0F, 6.0F),
                PartPose.rotation(0.0F, 0.0F, -side * 0.07F));
        PartDefinition feathers = arm.addOrReplaceChild(ARM_FEATHERS,
                box(side, 64, 20, -1.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F, ROUND), PartPose.ZERO);
        feathers.addOrReplaceChild("horn", box(side, 76, 0, 0.0F, -5.0F, -1.5F, 1.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(side * 3.6F, -3.6F, 0.0F, -0.45F, 0.0F, side * 0.35F));
        for (int i = 0; i < 3; i++) {
            feather(feathers, "feather_" + i, side, 3.9F, 2.5F + 2.4F * i, -1.0F, 0.75F - 0.2F * i);
        }
    }

    /** A leg's plate on the hip, and what boots add to it. */
    private static void leg(PartDefinition leg, int side) {
        leg.addOrReplaceChild(SUIT, box(side, 100, 0, 3.2F, 0.0F, -2.5F, 1.0F, 6.0F, 5.0F),
                PartPose.rotation(0.0F, 0.0F, -side * 0.14F));
        PartDefinition greave = leg.addOrReplaceChild(GREAVE, box(side, 0, 20, -2.0F, 5.0F, -2.0F, 4.0F, 6.0F, 4.0F, ROUND),
                PartPose.ZERO);
        greave.addOrReplaceChild("knee", box(side, 16, 20, -2.0F, -3.0F, -1.0F, 4.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, -3.0F, 0.2F, 0.0F, 0.0F));
        for (int i = 0; i < 2; i++) {
            feather(greave, "feather_" + i, side, 2.9F, 7.0F + 2.4F * i, 0.0F, 0.65F - 0.3F * i);
        }
    }

    /** A feather of bone on a limb's outer side from this place, swept back and lifted by this much, in radians. */
    private static void feather(PartDefinition limb, String name, int side, float x, float y, float z, float lift) {
        limb.addOrReplaceChild(name, CubeListBuilder.create().mirror(side > 0)
                .texOffs(28, 20).addBox(side > 0 ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(28, 28).addBox(side > 0 ? 0.0F : -1.0F, 2.0F, 0.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(38, 28).addBox(side > 0 ? 0.0F : -1.0F, 0.0F, 6.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(side * x, y, z, lift, side * 0.2F, 0.0F));
    }

    /** The plates that stand round a keepsake's dial, each turned to its middle. */
    private static void dial(PartDefinition dial) {
        for (int i = 0; i < DIAL_PLATES; i++) {
            float turn = (float) Math.TAU * i / DIAL_PLATES;
            dial.addOrReplaceChild("plate_" + i, CubeListBuilder.create()
                    .texOffs(84, 20).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(DIAL_RADIUS * (float) Math.sin(turn), -DIAL_RADIUS * (float) Math.cos(turn),
                            0.0F, 0.0F, 0.0F, turn));
        }
    }

    /** A box given as the left side has it, x growing outward, and turned over for the right ({@code side} -1). */
    private static CubeListBuilder box(int side, int u, int v, float x, float y, float z, float w, float h, float d,
                                       CubeDeformation growth) {
        return CubeListBuilder.create().mirror(side > 0).texOffs(u, v).addBox(side > 0 ? x : -x - w, y, z, w, h, d, growth);
    }

    private static CubeListBuilder box(int side, int u, int v, float x, float y, float z, float w, float h, float d) {
        return box(side, u, v, x, y, z, w, h, d, CubeDeformation.NONE);
    }

    /**
     * Readies the armour for this moment, once it has been posed as the wearer's own model is this frame
     * ({@link HumanoidModel#copyPropertiesTo}): only this kind of object's own part shows, a weapon's on the main arm, and
     * under a Bankai's coat nothing else, as the coat is worn over it.
     */
    void ready(FullbringKind kind, HumanoidArm mainArm, boolean coated, float ageInTicks) {
        for (ModelPart limb : new ModelPart[] {body, rightArm, leftArm, rightLeg, leftLeg}) {
            limb.getChild(SUIT).visible = !coated;
        }
        rightArm.getChild(ARM_FEATHERS).visible = kind == FullbringKind.WEAPON && mainArm == HumanoidArm.RIGHT;
        leftArm.getChild(ARM_FEATHERS).visible = kind == FullbringKind.WEAPON && mainArm == HumanoidArm.LEFT;
        rightLeg.getChild(GREAVE).visible = kind == FullbringKind.FOOTWEAR;
        leftLeg.getChild(GREAVE).visible = kind == FullbringKind.FOOTWEAR;
        dial.visible = kind == FullbringKind.KEEPSAKE;
        dial.zRot = ageInTicks * DIAL_TURN;
        // Each strip swings out behind with its own leg, and hangs down as its wearer bends forward to sneak.
        rightStrip.xRot = STRIPS_HANG - body.xRot + STRIPS_SWING * Math.max(0.0F, rightLeg.xRot);
        leftStrip.xRot = STRIPS_HANG - body.xRot + STRIPS_SWING * Math.max(0.0F, leftLeg.xRot);
    }

    /** Hides what boots add to it. */
    void noGreaves() {
        rightLeg.getChild(GREAVE).visible = false;
        leftLeg.getChild(GREAVE).visible = false;
    }
}
