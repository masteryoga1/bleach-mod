package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.Apacci;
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
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Apacci's own look over an NPC's: short, ragged hair, a band of bone with one horn on her brow, and a ring of steel over
 * each wrist. Released, a deer's antlers and ears, a thick ruff of fur, hooves and a short tail. The ring she throws is
 * drawn by itself.
 */
final class ApacciModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", HORN = "horn", RING = "ring", ANTLER = "antler", RUFF = "ruff", HOOF = "hoof",
            TINE = "tine";

    private final ModelPart thrown;

    ApacciModel(ModelPart root) {
        super(root);
        thrown = root.getChild(RING);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.5F, 9.0F, 4.0F, 9.0F)
                .texOffs(0, 13).addBox(-4.5F, -4.8F, 0.0F, 9.0F, 4.0F, 4.5F), PartPose.ZERO);
        PartDefinition horn = head.addOrReplaceChild(HORN, CubeListBuilder.create()
                .texOffs(36, 0).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 2.0F, 10.0F), PartPose.ZERO);
        horn.addOrReplaceChild(HORN, CubeListBuilder.create().texOffs(76, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.4F, -4.6F, 0.5F, 0.0F, 0.0F));
        PartDefinition antlers = head.addOrReplaceChild(ANTLER, CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild(RUFF, CubeListBuilder.create()
                .texOffs(52, 22).addBox(-5.5F, -1.2F, -3.5F, 11.0F, 5.0F, 7.0F)
                .texOffs(0, 34).addBox(-1.5F, 9.5F, 2.0F, 3.0F, 5.0F, 2.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            // Up and out, then up and in, two tines before it and one at its bend.
            PartDefinition stem = antlers.addOrReplaceChild(ANTLER + side, CubeListBuilder.create().mirror(left)
                            .texOffs(40, 22).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F)
                            .texOffs(32, 34).addBox(left ? 0.5F : -4.5F, -0.6F, 0.0F, 4.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.6F, -8.4F, -1.0F, 0.15F, 0.0F, side * 0.75F));
            stem.addOrReplaceChild(TINE, CubeListBuilder.create().texOffs(46, 22).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.2F, 0.0F, 0.9F, 0.0F, side * -0.4F));
            PartDefinition top = stem.addOrReplaceChild(ANTLER, CubeListBuilder.create().texOffs(40, 22)
                            .addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, -0.1F, 0.0F, side * -0.85F));
            top.addOrReplaceChild(TINE, CubeListBuilder.create().texOffs(46, 22).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -1.5F, 0.0F, 0.8F, 0.0F, side * 0.3F));
            top.addOrReplaceChild(TINE + TINE, CubeListBuilder.create().texOffs(46, 22).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -0.5F, 0.0F, -0.2F, 0.0F, side * 0.8F));
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(RING, ring(),
                    PartPose.offset(side, 7.5F, 0.0F));
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(HOOF, CubeListBuilder.create().mirror(left)
                    .texOffs(84, 0).addBox(-2.5F, 9.2F, -3.5F, 5.0F, 3.0F, 6.0F)
                    .texOffs(10, 34).addBox(-2.7F, 4.0F, -2.7F, 5.4F, 5.0F, 5.4F), PartPose.ZERO);
        }
        root.addOrReplaceChild(RING, ring(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A flat ring, about its middle. */
    private static CubeListBuilder ring() {
        return CubeListBuilder.create().texOffs(0, 22).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 0.0F, 10.0F);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof Apacci her ? her.art() : null;
        thrown.visible = false;
        if (art == null) {
            return;
        }
        Apacci her = (Apacci) npc;
        boolean strikes = her.striking();
        float since = her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        if (art == Apacci.ARO) {
            his.rightArm.setRotation(strikes ? his.head.xRot - Mth.HALF_PI : -1.2F * told, strikes ? his.head.yRot : 0.9F * told, 0.0F);
            float out = her.span() * 16.0F * (since < Apacci.RETURN ? Math.min(1.0F, since / 3.0F)
                    : Mth.clamp((art.lasts() - since) / (art.lasts() - Apacci.RETURN), 0.0F, 1.0F));
            thrown.visible = strikes;
            thrown.setPos(-4.0F, 4.0F + Mth.sin(his.head.xRot) * out, -8.0F - Mth.cos(his.head.xRot) * out);
            thrown.setRotation(his.head.xRot, age * 1.7F, 0.0F);
        } else if (art == Apacci.CORNADA) {
            // Her head down, her arms swept back.
            float down = strikes ? 1.0F : told;
            his.head.xRot = 1.1F * down;
            his.rightArm.setRotation(1.1F * down, 0.0F, 0.35F * down);
            his.leftArm.setRotation(1.1F * down, 0.0F, -0.35F * down);
        } else {
            float out = strikes ? Mth.clamp(1.0F - since / 8.0F, 0.0F, 1.0F) : 0.0F;
            his.rightLeg.xRot = strikes ? -1.7F * out : 0.7F * told;
            his.rightArm.setRotation(0.5F, 0.0F, 0.7F);
            his.leftArm.setRotation(-0.5F, 0.0F, -0.7F);
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        head.getChild(HORN).visible = !released;
        head.getChild(ANTLER).visible = body.getChild(RUFF).visible = released;
        rightLeg.getChild(HOOF).visible = leftLeg.getChild(HOOF).visible = released;
        leftArm.getChild(RING).visible = !released;
        rightArm.getChild(RING).visible = !released && !thrown.visible;
    }

    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        thrown.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(npc))), light, overlay);
    }

    /** Her rings are drawn over her wrists, not in her hand. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return head.getChild(ANTLER).visible ? 2 : 0;
    }
}
