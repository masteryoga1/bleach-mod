package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Gantenbainne;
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
 * Gantenbainne's own look over an NPC's: a great round head of hair, sideburns, the visor of his mask on his brow, frills at
 * his neck and thighs, and a dagger of two prongs over each wrist. Released, each arm is a dragon in plates, its head past
 * his hand, its jaw open as it breathes; and shut, the plates of both stand before him as one wall.
 */
final class GantenbainneModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", VISOR = "visor", FRILL = "frill", DAGGER = "dagger", DRAGON = "dragon",
            JAW = "jaw", PLATE = "plate";

    GantenbainneModel(ModelPart root) {
        super(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -13.5F, -5.5F, 12.0F, 7.0F, 12.0F)
                .texOffs(0, 20).addBox(-4.5F, -15.0F, -4.0F, 9.0F, 2.0F, 9.0F)
                .texOffs(0, 32).addBox(-6.0F, -6.5F, -1.5F, 12.0F, 4.0F, 8.0F)
                .texOffs(50, 0).addBox(-4.6F, -4.5F, -3.6F, 1.0F, 5.0F, 2.0F)
                .texOffs(50, 0).mirror().addBox(3.6F, -4.5F, -3.6F, 1.0F, 5.0F, 2.0F), PartPose.ZERO);
        head.addOrReplaceChild(VISOR, CubeListBuilder.create().texOffs(58, 0).addBox(-5.0F, -8.4F, -6.2F, 10.0F, 4.0F, 1.0F),
                PartPose.ZERO);
        body.addOrReplaceChild(FRILL, CubeListBuilder.create().texOffs(42, 20).addBox(-5.5F, -1.2F, -3.5F, 11.0F, 3.0F, 7.0F),
                PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            float across = left ? 1.0F : -1.0F;
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(FRILL, CubeListBuilder.create().mirror(left)
                    .texOffs(82, 0).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 3.0F, 6.0F), PartPose.ZERO);
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            PartDefinition dagger = arm.addOrReplaceChild(DAGGER, CubeListBuilder.create().mirror(left)
                    .texOffs(82, 10).addBox(across - 2.5F, 5.5F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.ZERO);
            for (int prong = -1; prong <= 1; prong += 2) {
                dagger.addOrReplaceChild(DAGGER + prong, CubeListBuilder.create().texOffs(104, 10)
                        .addBox(-0.5F, 0.0F, -1.0F, 1.0F, 9.0F, 2.0F), PartPose.offset(across * 3.4F, 7.0F, 1.4F * prong));
            }
            PartDefinition dragon = arm.addOrReplaceChild(DRAGON, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 46).addBox(across - 4.5F, -4.5F, -4.5F, 9.0F, 6.0F, 9.0F)
                    .texOffs(38, 46).addBox(across - 3.5F, 1.5F, -3.5F, 7.0F, 9.0F, 7.0F)
                    .texOffs(68, 46).addBox(across - 3.0F, 10.5F, -3.5F, 6.0F, 8.0F, 4.0F), PartPose.ZERO);
            dragon.addOrReplaceChild(JAW, CubeListBuilder.create().mirror(left).texOffs(90, 46)
                    .addBox(-2.5F, 0.0F, -1.0F, 5.0F, 7.0F, 2.0F), PartPose.offset(across, 10.5F, 2.2F));
            for (int horn = -1; horn <= 1; horn += 2) {
                dragon.addOrReplaceChild(DRAGON + horn, CubeListBuilder.create().texOffs(106, 46)
                                .addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                        PartPose.offsetAndRotation(across + 2.2F * horn, 11.5F, -3.2F, 0.6F, 0.0F, 0.3F * horn));
            }
            body.addOrReplaceChild(PLATE + side, CubeListBuilder.create().mirror(left).texOffs(0, 64)
                            .addBox(left ? 0.0F : -9.0F, -13.0F, -1.0F, 9.0F, 25.0F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 8.0F, -11.0F, 0.0F, side * -0.45F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Gantenbainne him ? him.art() : null;
        float jaw = npc.isReleased() ? 0.1F + Mth.sin(age * 0.08F) * 0.04F : 0.0F;
        if (art != null) {
            Gantenbainne him = (Gantenbainne) npc;
            boolean strikes = him.striking();
            float since = him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            if (art == Gantenbainne.CIENTOS) {
                // One fist, the other, and the first again; both held up before him as he waits.
                int blow = strikes ? (int) (since / Gantenbainne.CIENTOS_EVERY) : -1;
                float out = strikes ? Mth.clamp(1.0F - (since % Gantenbainne.CIENTOS_EVERY) / 8.0F, 0.0F, 1.0F) : 0.0F;
                boolean right = blow % 2 == 0;
                fist(his.rightArm, right ? out : 0.0F, -1.0F, told);
                fist(his.leftArm, strikes && !right ? out : 0.0F, 1.0F, told);
            } else if (art == Gantenbainne.CAPARAZON) {
                boolean open = strikes && since >= Gantenbainne.SHUT;
                float in = strikes ? 1.0F : told;
                his.rightArm.setRotation(-1.45F * in, open ? 0.7F : -0.45F * in, 0.0F);
                his.leftArm.setRotation(-1.45F * in, open ? -0.7F : 0.45F * in, 0.0F);
            } else {
                // Both arms level at what he aims at, their jaws wide.
                float up = (his.head.xRot - Mth.HALF_PI) * (strikes ? 1.0F : told);
                his.rightArm.setRotation(up, his.head.yRot - 0.12F, 0.0F);
                his.leftArm.setRotation(up, his.head.yRot + 0.12F, 0.0F);
                jaw = strikes ? 0.9F : 0.1F + 0.5F * told;
            }
        }
        rightArm.getChild(DRAGON).getChild(JAW).xRot = jaw;
        leftArm.getChild(DRAGON).getChild(JAW).xRot = jaw;
    }

    /** Raises this arm, bent back beside him, or straight out as far as this. */
    private static void fist(ModelPart arm, float out, float side, float told) {
        arm.setRotation(Mth.lerp(out, -0.9F * told, -Mth.HALF_PI), Mth.lerp(out, 0.0F, side * 0.15F),
                Mth.lerp(out, -side * 0.15F, 0.0F));
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            arm.getChild(DAGGER).visible = !released;
            arm.getChild(DRAGON).visible = released;
        }
        boolean shut = npc instanceof Gantenbainne him && him.art() == Gantenbainne.CAPARAZON && him.striking()
                && him.artAge(ageInTicks - him.tickCount) < Gantenbainne.SHUT;
        body.getChild(PLATE + -1).visible = body.getChild(PLATE + 1).visible = shut;
    }

    /** What is over his wrists is drawn there, not in his hand. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return rightArm.getChild(DRAGON).visible ? 2 : 0;
    }
}
