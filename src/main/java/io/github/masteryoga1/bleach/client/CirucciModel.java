package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Cirucci;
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
 * Cirucci's own look over an NPC's: short hair, a pin of bone spikes in it, a bow, puffed sleeves and a frilled skirt.
 * Released, a claw on each hand, two wings of five blades shaped like moons and a tail; the wings shed, the tail's one long
 * blade. What leaves her hands is drawn by itself: the disc on its thread, and the ten blades thrown.
 */
final class CirucciModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", PIN = "pin", DRESS = "dress", SLEEVE = "sleeve", CLAW = "claw", WING = "wing",
            BLADE = "blade", TAIL = "tail", EDGE = "edge", OUT = "out", THREAD = "thread", DISC = "disc", FEATHER = "feather";
    private static final int BLADES = Cirucci.FEATHERS / 2;
    private static final float LIFT = 0.25F;

    private final ModelPart out;

    CirucciModel(ModelPart root) {
        super(root);
        out = root.getChild(OUT);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.6F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.6F, -0.5F, 9.0F, 5.0F, 5.0F), PartPose.ZERO);
        PartDefinition pin = head.addOrReplaceChild(PIN, CubeListBuilder.create().texOffs(36, 0)
                .addBox(4.4F, -8.4F, -3.5F, 1.0F, 2.0F, 6.0F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            pin.addOrReplaceChild(PIN + i, CubeListBuilder.create().texOffs(50, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(4.9F, -7.6F, -3.0F + 1.7F * i, 0.3F - 0.25F * i, 0.0F, 0.9F));
        }
        body.addOrReplaceChild(DRESS, CubeListBuilder.create()
                .texOffs(0, 24).addBox(-5.0F, 9.0F, -3.5F, 10.0F, 4.0F, 7.0F)
                .texOffs(0, 36).addBox(-6.0F, 12.6F, -4.5F, 12.0F, 4.0F, 9.0F)
                .texOffs(56, 0).addBox(-2.5F, 0.6F, -3.2F, 5.0F, 2.0F, 1.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            float across = left ? 1.0F : -1.0F;
            PartDefinition arm = root.getChild(left ? "left_arm" : "right_arm");
            arm.addOrReplaceChild(SLEEVE, CubeListBuilder.create().mirror(left).texOffs(36, 12)
                    .addBox(across - 3.0F, -2.8F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.ZERO);
            PartDefinition claw = arm.addOrReplaceChild(CLAW, CubeListBuilder.create().mirror(left).texOffs(64, 12)
                    .addBox(across - 2.5F, 3.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.ZERO);
            for (int i = 0; i < 3; i++) {
                claw.addOrReplaceChild(CLAW + i, CubeListBuilder.create().texOffs(50, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                        PartPose.offsetAndRotation(across, 10.8F, -1.6F + 1.6F * i, 0.25F * (i - 1), 0.0F, 0.0F));
            }
            PartDefinition wing = body.addOrReplaceChild(WING + side, CubeListBuilder.create().mirror(left).texOffs(64, 0)
                    .addBox(left ? 0.0F : -14.0F, -1.0F, -1.0F, 14.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 2.0F, 1.5F, 3.0F, 0.0F, side * -0.35F, side * -0.35F));
            for (int i = 0; i < BLADES; i++) {
                wing.addOrReplaceChild(BLADE + i, moon(left), PartPose.offsetAndRotation(side * (4.0F + 2.5F * i), 0.0F, 0.2F * i,
                        0.0F, 0.0F, side * (0.25F - 0.38F * i)));
            }
        }
        PartDefinition tail = body;
        for (int i = 0; i < 4; i++) {
            tail = tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(96, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F),
                    PartPose.offset(0.0F, i == 0 ? 10.5F : 0.0F, i == 0 ? 1.5F : 5.6F));
        }
        tail.addOrReplaceChild(EDGE, CubeListBuilder.create().texOffs(96, 10).addBox(-0.5F, -2.0F, 5.0F, 1.0F, 4.0F, 14.0F),
                PartPose.ZERO);
        PartDefinition out = root.addOrReplaceChild(OUT, CubeListBuilder.create(), PartPose.ZERO);
        out.addOrReplaceChild(THREAD, CubeListBuilder.create().texOffs(0, 92).addBox(-0.25F, -0.25F, -16.0F, 0.5F, 0.5F, 16.0F),
                PartPose.ZERO);
        out.addOrReplaceChild(DISC, CubeListBuilder.create().texOffs(36, 92).addBox(-3.5F, -0.5F, -3.5F, 7.0F, 1.0F, 7.0F),
                PartPose.ZERO);
        for (int i = 0; i < Cirucci.FEATHERS; i++) {
            out.addOrReplaceChild(FEATHER + i, moon(false), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** One blade shaped like a moon, hanging from its middle top. */
    private static CubeListBuilder moon(boolean mirrored) {
        return CubeListBuilder.create().mirror(mirrored).texOffs(0, 64).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 20.0F, 0.0F);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Cirucci her)) {
            return;
        }
        FormerEspada.Art art = her.art();
        float since = art == null ? 0.0F : her.artAge(age - her.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        boolean strikes = art != null && her.striking();
        if (art == Cirucci.DISCO) {
            his.rightArm.setRotation(strikes ? his.head.xRot - Mth.HALF_PI : 0.9F * told, his.head.yRot, 0.2F);
        } else if (art == Cirucci.REMOLINO) {
            his.rightArm.setRotation(-2.9F * (strikes ? 1.0F : told), 0.0F, 0.2F);
        } else if (art == Cirucci.ALA_CORTADORA || art == Cirucci.DISPERSION) {
            his.rightArm.setRotation(strikes ? -1.3F : 0.4F * told, 0.0F, 0.4F);
            his.leftArm.setRotation(strikes ? -1.3F : 0.4F * told, 0.0F, -0.4F);
        } else if (art == Cirucci.GLADIADOR) {
            his.rightArm.setRotation(0.9F, 0.0F, 0.4F);
            his.leftArm.setRotation(0.9F, 0.0F, -0.4F);
        }
        wings(art, strikes, since, told, age);
        thrown(her, art, strikes, since, his.head.xRot, age);
    }

    /** Beats her wings, draws them back and across for their cut, or up as she looses their blades; and curls her tail. */
    private void wings(FormerEspada.Art art, boolean strikes, float since, float told, float age) {
        float beat = Mth.sin(age * 0.12F) * 0.12F, across = 0.0F, up = 0.0F;
        if (art == Cirucci.ALA_CORTADORA) {
            across = strikes ? Mth.lerp(Mth.clamp(since / 5.0F, 0.0F, 1.0F), 0.7F, -1.9F) : 0.7F * told;
        } else if (art == Cirucci.DISPERSION) {
            up = strikes ? 0.5F : 0.7F * told;
        }
        for (int side = -1; side <= 1; side += 2) {
            ModelPart wing = body.getChild(WING + side);
            wing.yRot = side * (-0.35F - across);
            wing.zRot = side * (-0.35F - up + beat);
            for (int i = 0; i < BLADES; i++) {
                // Once loosed, none is left on her till they are called back.
                wing.getChild(BLADE + i).visible = !(art == Cirucci.DISPERSION && strikes);
            }
        }
        boolean stabs = art == Cirucci.GLADIADOR;
        ModelPart tail = body.getChild(TAIL);
        for (int i = 0; i < 4; i++) {
            tail.xRot = stabs ? strikes ? 0.75F : 0.5F * told : (i == 0 ? -0.75F : 0.35F) + Mth.sin(age * 0.1F + i) * 0.05F;
            tail.yRot = stabs ? 0.0F : Mth.sin(age * 0.07F + i) * 0.12F;
            tail = i < 3 ? tail.getChild(TAIL) : tail;
        }
    }

    /** Lays the disc on its thread, and the ten blades, where they are now. */
    private void thrown(Cirucci her, FormerEspada.Art art, boolean strikes, float since, float pitch, float age) {
        ModelPart thread = out.getChild(THREAD), disc = out.getChild(DISC);
        boolean whirls = art == Cirucci.REMOLINO;
        thread.visible = disc.visible = art == Cirucci.DISCO || whirls;
        if (thread.visible) {
            float far = !strikes ? 0.6F : whirls ? 4.5F : her.span() * (since < Cirucci.RETURN ? Math.min(1.0F, since / 3.0F)
                    : Mth.clamp((art.lasts() - since) / (art.lasts() - Cirucci.RETURN), 0.05F, 1.0F));
            float turn = whirls ? age * 1.3F : 0.0F, tilt = whirls || !strikes ? 0.0F : pitch;
            // From her raised hand, or from the one held out.
            thread.setPos(whirls ? 0.0F : -4.0F, whirls && strikes ? 5.0F : 4.0F, 0.0F);
            thread.setRotation(tilt, turn, 0.0F);
            thread.zScale = far;
            disc.setPos(thread.x - Mth.sin(turn) * 16.0F * far, thread.y + Mth.sin(tilt) * 16.0F * far,
                    -Mth.cos(turn) * Mth.cos(tilt) * 16.0F * far);
            disc.setRotation(tilt, age * 1.7F, 0.0F);
        }
        boolean loosed = art == Cirucci.DISPERSION && strikes;
        float far = Mth.clamp(since / 4.0F, 0.0F, 1.0F) * Mth.clamp((art == null ? 0.0F : art.lasts() - 2 - since) / 5.0F, 0.0F, 1.0F);
        for (int i = 0; i < Cirucci.FEATHERS; i++) {
            ModelPart feather = out.getChild(FEATHER + i);
            float way = Cirucci.aside(i) * Mth.DEG_TO_RAD, reach = 16.0F * her.flown(i) * far;
            feather.visible = loosed;
            feather.setPos(Mth.sin(way) * reach, 6.0F, -Mth.cos(way) * reach);
            // They fly point first and spinning, and stand in the ground till they are called.
            boolean stuck = far >= 1.0F;
            feather.setRotation(stuck ? 0.35F : -Mth.HALF_PI, way + (stuck ? 0.0F : age * 1.5F), 0.0F);
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased(), shed = npc instanceof Cirucci her && her.state() == Cirucci.SHED;
        rightArm.getChild(CLAW).visible = leftArm.getChild(CLAW).visible = released;
        rightArm.getChild(SLEEVE).visible = leftArm.getChild(SLEEVE).visible = !released;
        body.getChild(WING + -1).visible = body.getChild(WING + 1).visible = released && !shed;
        body.getChild(TAIL).visible = released;
        body.getChild(TAIL).getChild(TAIL).getChild(TAIL).getChild(TAIL).getChild(EDGE).visible = shed;
    }

    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        out.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture(npc))), light, overlay);
    }

    /** While she has wings she hangs a little over the ground. */
    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() && npc instanceof Cirucci her && her.state() != Cirucci.SHED ? LIFT : 0.0F;
    }

    @Override
    protected int shown() {
        return body.getChild(TAIL).visible ? 2 : 0;
    }
}
