package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.Abirama;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Abirama's own look over an NPC's: hair the red of rust standing back from his brow, an eagle's beak of bone over his face,
 * and a sword. Released, two great wings in two pieces each, a tail of feathers, a crest, and talons, his feet off the ground.
 */
final class AbiramaModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", BEAK = "beak", CREST = "crest", SWORD = "sword", WING = "wing", TAIL = "tail",
            TALON = "talon";
    /** How far over the ground he hangs in the air, in blocks. */
    private static final float HANGS = 0.4F;

    AbiramaModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.8F, 0.5F, 9.0F, 5.0F, 4.0F), PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            hair.addOrReplaceChild(HAIR + i, CubeListBuilder.create().texOffs(26, 12).addBox(-3.0F, -6.0F, -0.5F, 6.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -8.0F, -3.0F + 3.5F * i, -0.5F - 0.35F * i, 0.0F, 0.0F));
        }
        head.addOrReplaceChild(BEAK, CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.6F, -7.6F, -5.2F, 9.2F, 3.0F, 5.0F)
                .texOffs(66, 0).addBox(-1.5F, -6.6F, -8.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(78, 0).addBox(-1.0F, -4.0F, -8.0F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(CREST, CubeListBuilder.create().texOffs(84, 0).addBox(-0.5F, -15.0F, -4.0F, 1.0F, 7.0F, 10.0F),
                PartPose.ZERO);
        body.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(108, 0).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 13.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 10.5F, 1.5F, 0.6F, 0.0F, 0.0F));
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition wing = body.addOrReplaceChild(WING + side, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 66).addBox(left ? 0.0F : -13.0F, -1.5F, -1.0F, 13.0F, 3.0F, 2.0F)
                    .texOffs(0, 72).addBox(left ? 0.0F : -13.0F, 1.5F, 0.0F, 13.0F, 11.0F, 1.0F),
                    PartPose.offset(side * 2.5F, 2.0F, 2.5F));
            wing.addOrReplaceChild(WING, CubeListBuilder.create().mirror(left)
                    .texOffs(32, 66).addBox(left ? 0.0F : -14.0F, -1.0F, -0.5F, 14.0F, 2.0F, 1.0F)
                    .texOffs(32, 72).addBox(left ? 0.0F : -14.0F, 1.0F, 0.0F, 14.0F, 16.0F, 1.0F),
                    PartPose.offset(side * 12.5F, 0.0F, 0.2F));
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(TALON, CubeListBuilder.create().mirror(left)
                    .texOffs(66, 66).addBox(-2.6F, 0.0F, -2.6F, 5.2F, 6.0F, 5.2F)
                    .texOffs(88, 66).addBox(-2.5F, 10.5F, -5.0F, 5.0F, 2.0F, 8.0F), PartPose.ZERO);
        }
        root.getChild("right_arm").addOrReplaceChild(SWORD, FraccionPoses.sword(0, 46, 3.0F, 15.0F), PartPose.offset(-1.0F, 9.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Abirama him ? him.art() : null;
        // How high his wings are raised, and how far forward they are folded.
        float up = 0.25F + Mth.sin(age * 0.25F) * 0.35F, on = 0.35F;
        if (art != null) {
            Abirama him = (Abirama) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            float out = strikes ? Mth.clamp(since / 3.0F, 0.0F, 1.0F) : 0.0F;
            if (art == Abirama.TAJO) {
                FraccionPoses.cuts(his, strikes, since, told);
            } else if (art == Abirama.EMBESTIDA) {
                FraccionPoses.rushes(his, strikes ? 1.0F : told);
            } else if (art == Abirama.PICADO) {
                boolean air = strikes && !him.onGround();
                FraccionPoses.leaps(his, strikes, air, told);
                up = air ? him.getDeltaMovement().y > 0.0 ? -0.5F : 1.0F : 0.6F * told;
                on = 0.2F;
            } else { // Thrown wide back, then beaten forward, once a volley.
                float beat = art == Abirama.PLUMA && strikes ? Mth.clamp(1.0F - since % Abirama.VOLLEY / Abirama.VOLLEY, 0.0F, 1.0F) : out;
                up = 0.35F * told;
                on = Mth.lerp(beat, -0.5F * told, 1.15F);
                his.rightArm.setRotation(-0.4F * told, 0.0F, 0.6F * told);
                his.leftArm.setRotation(-0.4F * told, 0.0F, -0.6F * told);
            }
        }
        if (npc.isCrouching()) { // Beaten, his wings hang.
            up = -0.7F;
            on = 0.5F;
        } else if (npc.isReleased() && art == null) {
            his.rightLeg.xRot = his.leftLeg.xRot = 0.25F;
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelPart wing = body.getChild(WING + side);
            wing.setRotation(0.15F, side * on, -side * up);
            wing.getChild(WING).setRotation(0.0F, side * on * 0.5F, side * (0.35F - up * 0.8F));
        }
        body.getChild(TAIL).xRot = 0.6F + Mth.sin(age * 0.1F) * 0.08F;
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() && npc.onGround() && !npc.isCrouching() ? HANGS : 0.0F;
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean released = npc.isReleased();
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        rightArm.getChild(SWORD).visible = !released;
        FraccionPoses.show(released, head.getChild(CREST), body.getChild(TAIL), body.getChild(WING + -1), body.getChild(WING + 1),
                rightLeg.getChild(TALON), leftLeg.getChild(TALON));
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(TAIL).visible ? 2 : 0;
    }
}
