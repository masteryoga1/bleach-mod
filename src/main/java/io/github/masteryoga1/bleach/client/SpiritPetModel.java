package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.pet.PetKind;
import io.github.masteryoga1.bleach.pet.PetKind.Gait;
import java.util.stream.Stream;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A little spirit's body: all head and eyes, as the young are. Each kind has a mesh of its own on a 64 by 32 sheet
 * ({@code tools/art/pets.py} draws them), with its parts named alike, so that one way of moving does for all. The ribbon is a
 * part by itself, drawn in the colour it was dyed.
 */
public final class SpiritPetModel extends HierarchicalModel<SpiritPet> {
    private static final float STRIDE = 1.3F, SWING = 1.1F;
    private static final String[] LEGS = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};

    private final PetKind kind;
    private final ModelPart root, body, head, tail;
    private final ModelPart[] ribbons;

    public SpiritPetModel(ModelPart root, PetKind kind) {
        this.kind = kind;
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = body.getChild("tail");
        this.ribbons = Stream.of(head, body).filter(part -> part.hasChild("ribbon")).map(part -> part.getChild("ribbon")).toArray(ModelPart[]::new);
    }

    public static LayerDefinition createLayer(PetKind kind) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        switch (kind) {
            case CAT -> beast(root, 2, 2, 1);
            case FOX -> beast(root, 2, 3, 3);
            case PUP -> beast(root, 1, 2, 2);
            case WISP -> wisp(root);
            case SPARROW -> sparrow(root);
            case TOAD -> toad(root);
            case BAKU -> {
                MugiModel.baku(root);
                bow(root.getChild("head"), 1.9F, -3.2F, -3.9F);
            }
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** One on four paws, with ears of this size and a tail this thick. */
    private static void beast(PartDefinition root, int earWide, int earHigh, int tailThick) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 19.0F, 1.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 5.0F, 5.0F)
                .texOffs(28, 0).addBox(-1.0F, -1.0F, tailThick == 1 ? -4.5F : -5.5F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 18.0F, -2.0F));
        float out = earWide == 1 ? 3.4F : 3.0F;
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(22, 0).addBox(-earWide, -earHigh, -0.5F, earWide, earHigh, 1.0F), PartPose.offset(-out + earWide, -3.6F, -1.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(22, 0).mirror().addBox(0.0F, -earHigh, -0.5F, earWide, earHigh, 1.0F), PartPose.offset(out - earWide, -3.6F, -1.0F));
        float half = tailThick / 2.0F;
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(20, 10).addBox(-half, -half, 0.0F, tailThick, tailThick, 6.0F), PartPose.offset(0.0F, -1.0F, 2.6F));
        body.addOrReplaceChild("ribbon", CubeListBuilder.create().texOffs(40, 0).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -2.4F));
        bow(head, 1.9F, -3.6F, -3.9F);
        if (tailThick == 1) {
            // The kitten's bell, under its chin.
            body.addOrReplaceChild("bell", CubeListBuilder.create().texOffs(40, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.3F, -3.4F));
        }
        for (int leg = 0; leg < LEGS.length; leg++) {
            root.addOrReplaceChild(LEGS[leg], CubeListBuilder.create().texOffs(22, 4).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                    PartPose.offset(leg % 2 == 0 ? -1.05F : 1.05F, 21.0F, leg < 2 ? -0.9F : 2.9F));
        }
    }

    private static void wisp(PartDefinition root) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 12).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 1.8F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition flame = head.addOrReplaceChild("flame", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 3.0F, 4.0F), PartPose.offset(0.0F, -2.8F, 0.0F));
        flame.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(24, 7).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -2.6F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "right_wing" : "left_wing", CubeListBuilder.create().texOffs(32, 7).mirror(side > 0).addBox(side < 0 ? -1.0F : 0.0F, 0.0F, -1.0F, 1.0F, 2.0F, 2.0F),
                    PartPose.offset(side * 3.0F, 0.5F, 0.0F));
        }
        bow(head, 1.9F, -2.6F, -2.9F);
    }

    private static void sparrow(PartDefinition root) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 20.0F, 0.5F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(18, 10).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 4.0F), PartPose.offset(0.0F, -0.8F, 2.0F));
        for (int side = -1; side <= 1; side += 2) {
            body.addOrReplaceChild(side < 0 ? "right_wing" : "left_wing", CubeListBuilder.create().texOffs(0, 20).mirror(side > 0).addBox(side < 0 ? -1.0F : 0.0F, 0.0F, -1.5F, 1.0F, 3.0F, 5.0F),
                    PartPose.offset(side * 1.9F, -1.6F, -0.5F));
        }
        body.addOrReplaceChild("ribbon", CubeListBuilder.create().texOffs(40, 0).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 1.0F), PartPose.offset(0.0F, -0.4F, -2.2F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -4.0F, -3.0F, 5.0F, 5.0F, 5.0F)
                .texOffs(28, 0).addBox(-1.0F, -1.5F, -4.4F, 2.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 17.8F, -1.5F));
        bow(head, 1.5F, -3.7F, -2.9F);
        for (int leg = 0; leg < 2; leg++) {
            root.addOrReplaceChild(LEGS[leg], CubeListBuilder.create().texOffs(22, 4).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(leg == 0 ? -1.0F : 1.0F, 22.0F, 0.6F));
        }
    }

    private static void toad(PartDefinition root) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -1.5F, -2.0F, 6.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 21.3F, 0.6F));
        body.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.0F, -4.0F, 7.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 20.6F, -0.6F));
        for (int side = -1; side <= 1; side += 2) {
            head.addOrReplaceChild(side < 0 ? "right_eye" : "left_eye", CubeListBuilder.create().texOffs(28, 4).mirror(side > 0).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.1F)),
                    PartPose.offset(side * 2.2F, -2.8F, -2.0F));
        }
        bow(head, 0.0F, -3.9F, -0.4F);
        for (int leg = 0; leg < LEGS.length; leg++) {
            boolean front = leg < 2;
            root.addOrReplaceChild(LEGS[leg], CubeListBuilder.create().texOffs(front ? 24 : 24, front ? 11 : 16).mirror(leg % 2 != 0)
                            .addBox(-1.0F, 0.0F, front ? -1.5F : -2.5F, 2.0F, front ? 2.0F : 3.0F, front ? 2.0F : 4.0F),
                    PartPose.offset(leg % 2 == 0 ? -3.1F : 3.1F, front ? 22.0F : 21.0F, front ? -1.6F : 3.4F));
        }
    }

    /** A bow on its head, here: two loops and a knot. */
    private static void bow(PartDefinition head, float x, float y, float z) {
        PartDefinition ribbon = head.addOrReplaceChild("ribbon", CubeListBuilder.create(), PartPose.offset(x, y, z));
        ribbon.addOrReplaceChild("right_loop", CubeListBuilder.create().texOffs(40, 6).addBox(-2.4F, -1.5F, -0.5F, 2.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -0.1F, 0.0F, 0.0F, 0.0F, 0.35F));
        ribbon.addOrReplaceChild("left_loop", CubeListBuilder.create().texOffs(40, 6).mirror().addBox(0.4F, -1.5F, -0.5F, 2.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -0.1F, 0.0F, 0.0F, 0.0F, -0.35F));
        ribbon.addOrReplaceChild("knot", CubeListBuilder.create().texOffs(48, 6).addBox(-0.5F, -1.5F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** All but the ribbon, or the ribbon alone. */
    void show(boolean ribbon) {
        for (ModelPart part : ribbons) {
            part.visible = ribbon;
        }
        root.getAllParts().forEach(part -> part.skipDraw = ribbon);
        if (ribbon) {
            for (ModelPart part : ribbons) {
                part.getAllParts().forEach(piece -> piece.skipDraw = false);
            }
        }
    }

    /** The head's turn and tilt come in degrees, as a mob's do. */
    @Override
    public void setupAnim(SpiritPet pet, float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - Mth.floor(ageInTicks), sits = Mth.lerp(partial, pet.sittingO, pet.sitting);
        pose(ageInTicks, limbSwing, limbSwingAmount, headYaw, headPitch, sits, pet.isAsleep(), !pet.onGround() && kind.gait() == Gait.FLY && !pet.isSitting());
    }

    private void pose(float age, float walked, float pace, float headYaw, float headPitch, float sits, boolean asleep, boolean airborne) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        switch (kind.gait()) {
            case WALK -> {
                step(walked, pace);
                tail.xRot = kind == PetKind.CAT ? 0.9F : 0.5F;
                tail.yRot = Mth.cos(age * (kind == PetKind.PUP ? 0.9F : 0.25F)) * (kind == PetKind.PUP ? 0.5F : 0.3F);
                sit(sits, asleep);
                if (kind == PetKind.BAKU) {
                    ModelPart trunk = head.getChild("trunk");
                    trunk.xRot = -0.1F + Mth.sin(age * 0.13F) * 0.14F;
                    trunk.zRot = Mth.sin(age * 0.09F) * 0.1F;
                }
            }
            case HOP -> {
                float breath = Mth.sin(age * 0.12F) * 0.25F;
                head.y += breath;
                legs(pace > 0.1F ? 0.7F * pace : 0.0F);
                head.y += sits * 0.4F;
            }
            case FLY -> {
                float beat = airborne ? Mth.cos(age * 1.6F) * 1.1F + 1.0F : 0.08F;
                body.getChild("right_wing").zRot = beat;
                body.getChild("left_wing").zRot = -beat;
                body.xRot = airborne ? 0.2F : -0.25F;
                legs(airborne ? 0.9F : 0.0F);
                tail.xRot = 0.15F + (airborne ? 0.0F : Mth.cos(age * 0.2F) * 0.08F);
                float down = asleep ? 1.5F : sits;
                body.y += down;
                head.y += down * 1.3F;
            }
            case FLOAT -> {
                float bob = Mth.sin(age * 0.1F);
                head.y += bob * 0.8F;
                body.y += bob * 0.6F;
                ModelPart flame = head.getChild("flame");
                flame.zRot = Mth.sin(age * 0.2F) * 0.18F;
                flame.xRot = -0.25F * pace + Mth.cos(age * 0.17F) * 0.1F;
                flame.getChild("tip").zRot = Mth.sin(age * 0.2F - 0.9F) * 0.35F;
                tail.zRot = Mth.sin(age * 0.2F + 2.0F) * 0.4F;
                body.xRot = 0.5F * pace;
                head.getChild("right_wing").zRot = 0.5F + Mth.sin(age * 0.25F) * 0.3F;
                head.getChild("left_wing").zRot = -0.5F - Mth.sin(age * 0.25F) * 0.3F;
            }
        }
        if (asleep) {
            head.xRot = 0.35F;
            head.zRot = 0.18F + Mth.sin(age * 0.06F) * 0.04F;
        }
    }

    private void step(float walked, float pace) {
        for (int leg = 0; leg < LEGS.length; leg++) {
            root.getChild(LEGS[leg]).xRot = Mth.cos(walked * STRIDE + (leg == 0 || leg == 3 ? 0.0F : Mth.PI)) * SWING * pace;
        }
    }

    private void legs(float bent) {
        for (String leg : LEGS) {
            if (root.hasChild(leg)) {
                root.getChild(leg).xRot = bent;
            }
        }
    }

    /** Down on its haunches, or, asleep, flat on its belly with its paws out. */
    private void sit(float sits, boolean asleep) {
        ModelPart rightHind = root.getChild(LEGS[2]), leftHind = root.getChild(LEGS[3]);
        if (asleep) {
            float down = 2.0F * sits;
            body.y += down;
            head.y += down + 0.8F * sits;
            for (int leg = 0; leg < LEGS.length; leg++) {
                ModelPart paw = root.getChild(LEGS[leg]);
                paw.xRot = Mth.lerp(sits, paw.xRot, leg < 2 ? -1.4F : 1.4F);
                paw.y += 1.9F * sits;
            }
            tail.yRot = 0.9F * sits;
            tail.xRot = -0.2F;
            return;
        }
        body.xRot = -0.55F * sits;
        body.y += 0.9F * sits;
        head.y -= 0.3F * sits;
        for (ModelPart paw : new ModelPart[] {rightHind, leftHind}) {
            paw.xRot = Mth.lerp(sits, paw.xRot, -1.35F);
            paw.y += 1.9F * sits;
            paw.z += 0.4F * sits;
        }
        rightHind.yRot = 0.3F * sits;
        leftHind.yRot = -0.3F * sits;
        tail.xRot += 0.4F * sits;
    }
}
