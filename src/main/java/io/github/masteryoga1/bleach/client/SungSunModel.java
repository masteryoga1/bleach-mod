package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.SungSun;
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
 * Sung-Sun's own look over an NPC's: long straight hair, a clasp of bone in it, and wide sleeves past her hands. Released,
 * she has a long snake's body in the legs' place, a hood of scales behind her, and a snake's head in each sleeve. What
 * leaves her sleeves, her sai or a snake on its neck, is drawn by itself.
 */
final class SungSunModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", CLASP = "clasp", SLEEVE = "sleeve", SNAKE = "snake", COIL = "coil", OUT = "out",
            NECK = "neck", SAI = "sai";
    private static final int COILS = 7;

    private final ModelPart out;

    SungSunModel(ModelPart root) {
        super(root);
        out = root.getChild(OUT);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.7F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.7F, 0.5F, 9.0F, 6.0F, 4.0F), PartPose.ZERO);
        head.addOrReplaceChild(CLASP, CubeListBuilder.create().texOffs(36, 0).addBox(-5.2F, -9.2F, -4.0F, 3.0F, 3.0F, 6.0F),
                PartPose.ZERO);
        body.addOrReplaceChild(HAIR, CubeListBuilder.create().texOffs(26, 12).addBox(-4.5F, -0.5F, 2.1F, 9.0F, 11.0F, 1.0F),
                PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(SLEEVE, CubeListBuilder.create().mirror(left)
                    .texOffs(54, 0).addBox(side - 3.0F, 2.0F, -3.5F, 6.0F, 10.0F, 7.0F), PartPose.ZERO);
            arm.addOrReplaceChild(SNAKE, snake(), PartPose.offsetAndRotation(side, 11.0F, 0.0F, Mth.HALF_PI, 0.0F, 0.0F));
        }
        PartDefinition coil = body;
        for (int i = 0; i < COILS; i++) {
            float wide = i < 4 ? 7.0F : 11.0F - i, deep = i < 4 ? 5.0F : wide;
            coil = coil.addOrReplaceChild(COIL, CubeListBuilder.create().texOffs(i < 4 ? 0 : 26, i < 4 ? 30 : 24 + 10 * (i - 4))
                            .addBox(-wide / 2.0F, 0.0F, -deep / 2.0F, wide, 6.0F, deep),
                    PartPose.offset(0.0F, i == 0 ? 10.5F : 5.4F, 0.0F));
        }
        PartDefinition out = root.addOrReplaceChild(OUT, CubeListBuilder.create(), PartPose.ZERO);
        out.addOrReplaceChild(NECK, CubeListBuilder.create().texOffs(80, 0).addBox(-1.5F, -1.5F, -16.0F, 3.0F, 3.0F, 16.0F), PartPose.ZERO);
        out.addOrReplaceChild(SNAKE, snake(), PartPose.ZERO);
        out.addOrReplaceChild(SAI, CubeListBuilder.create()
                .texOffs(80, 20).addBox(-0.5F, -0.5F, -12.0F, 1.0F, 1.0F, 12.0F)
                .texOffs(106, 20).addBox(-2.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(106, 20).addBox(1.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(80, 34).addBox(-2.5F, -0.5F, 0.0F, 5.0F, 1.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A snake's head, its jaws open, looking ahead. */
    private static CubeListBuilder snake() {
        return CubeListBuilder.create().texOffs(54, 18).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 2.0F, 6.0F)
                .texOffs(54, 27).addBox(-1.5F, 0.6F, -4.0F, 3.0F, 1.0F, 5.0F);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        FormerEspada.Art art = npc instanceof SungSun her ? her.art() : null;
        out.visible = false;
        boolean right = true;
        if (art == null) {
            // Her hands together before her, in her sleeves.
            if (!npc.isReleased() && his.attackTime <= 0.0F) {
                his.rightArm.setRotation(-1.75F, -0.6F, 0.0F);
                his.leftArm.setRotation(-0.8F, 0.6F, 0.0F);
            }
        } else {
            SungSun her = (SungSun) npc;
            boolean strikes = her.striking();
            float since = her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
            float ahead = his.head.xRot - Mth.HALF_PI;
            if (art == SungSun.ABRAZO) {
                float round = strikes ? Mth.clamp(since / 4.0F, 0.0F, 1.0F) : 0.0F;
                his.rightArm.setRotation(-1.5F * told, Mth.lerp(round, 0.9F, -0.7F) * told, 0.0F);
                his.leftArm.setRotation(-1.5F * told, Mth.lerp(round, -0.9F, 0.7F) * told, 0.0F);
            } else {
                boolean twice = art == SungSun.SERPIENTES;
                right = !twice || since < SungSun.SECOND - 2;
                float at = right ? since : since - SungSun.SECOND, last = twice ? 9.0F : art.lasts();
                his.rightArm.setRotation(strikes ? ahead : Mth.lerp(told, 0.0F, -0.7F), strikes ? his.head.yRot : 0.0F, 0.0F);
                his.leftArm.setRotation(twice ? strikes ? ahead : Mth.lerp(told, 0.0F, -0.7F) : -0.5F, 0.0F, 0.0F);
                out.visible = strikes && at >= 0.0F && at < last && (right || !her.armless());
                float far = her.span() * Mth.clamp(Math.min(at / 2.0F, (last - at) / 4.0F), 0.05F, 1.0F);
                thrust(right ? -5.0F : 5.0F, his.head.xRot, far, twice);
            }
        }
        thrown = !out.visible ? 0 : right ? -1 : 1;
        coils(npc, age);
    }

    /** Which sleeve's snake is out: below 0 her right, over 0 her left, 0 none. */
    private int thrown;

    /** Lays what left this sleeve so far out: her sai, or a snake's head on its neck. */
    private void thrust(float side, float pitch, float far, boolean snake) {
        ModelPart neck = out.getChild(NECK), head = out.getChild(SNAKE), sai = out.getChild(SAI);
        neck.visible = head.visible = snake;
        sai.visible = !snake;
        float y = 4.0F, z = -8.0F, reach = 16.0F * Math.max(0.0F, far - 0.5F);
        neck.setPos(side, y, z);
        neck.setRotation(pitch, 0.0F, 0.0F);
        neck.zScale = reach / 16.0F;
        for (ModelPart tip : new ModelPart[] {head, sai}) {
            float to = snake ? reach : Math.max(0.0F, reach - 8.0F);
            tip.setPos(side, y + Mth.sin(pitch) * to, z - Mth.cos(pitch) * to);
            tip.setRotation(pitch, 0.0F, 0.0F);
        }
    }

    /** Down from her waist to the ground, and along it behind her, swaying, more as she goes. */
    private void coils(NamedEspada npc, float age) {
        ModelPart coil = body.getChild(COIL);
        float goes = Math.min(1.0F, (float) npc.getDeltaMovement().horizontalDistance() * 8.0F);
        for (int i = 0; i < COILS; i++) {
            coil.xRot = i == 0 ? -0.1F - body.xRot : i < 4 ? i == 1 ? 0.35F : 0.62F : 0.0F;
            coil.zRot = i < 3 ? 0.0F : Mth.sin(age * (0.07F + 0.25F * goes) - i * 0.9F) * (0.3F + 0.2F * goes);
            coil = i < COILS - 1 ? coil.getChild(COIL) : coil;
        }
    }

    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.rightLeg.visible = his.leftLeg.visible = his.rightPants.visible = his.leftPants.visible = !npc.isReleased();
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        boolean bare = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), released = npc.isReleased();
        head.visible = bare;
        head.getChild(CLASP).visible = !released;
        body.getChild(HAIR).visible = bare;
        body.getChild(COIL).visible = released;
        rightArm.getChild(SNAKE).visible = released && thrown >= 0;
        leftArm.getChild(SNAKE).visible = released && thrown <= 0;
    }

    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        out.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(npc))), light, overlay);
    }

    /** Her sai is hidden in her sleeve. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    @Override
    protected int shown() {
        return body.getChild(COIL).visible ? 2 : 0;
    }
}
