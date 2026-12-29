package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.FormerEspada;
import io.github.masteryoga1.bleach.entity.Luppi;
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
import org.joml.Vector3f;

/**
 * Luppi's own look over an NPC's: untidy short hair, a shard of his mask with its teeth on the left of it, and sleeves far
 * too long for him. Released, a cowl of bone and an eight-sided plate on his back, from which eight tentacles writhe: they
 * whirl about him, spear one by one at the spot he sends, or go down into the ground and come up about his foe as a cage,
 * which is drawn by itself.
 */
final class LuppiModel extends NamedEspadaRenderer.LookModel {
    private static final String HAIR = "hair", SHARD = "shard", COWL = "cowl", SLEEVE = "sleeve", PLATE = "plate",
            LIMB = "limb", NEXT = "next", SPIKE = "spike", OUT = "out";
    private static final int LIMBS = 8, JOINTS = 6;
    /** One tentacle's length as it is made, in the model's sixteenths of a block. */
    private static final float LENGTH = JOINTS * 8.0F;

    private final ModelPart out;

    LuppiModel(ModelPart root) {
        super(root);
        out = root.getChild(OUT);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition hair = head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.8F, -4.6F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.6F, -5.8F, -1.0F, 9.2F, 5.0F, 5.6F), PartPose.ZERO);
        float[][] tufts = {{-3.0F, -8.6F, 2.0F, -0.5F, -0.5F}, {0.5F, -8.8F, 3.0F, -0.7F, 0.1F}, {3.2F, -8.4F, 1.0F, -0.3F, 0.7F},
                {-4.2F, -4.0F, 1.0F, 0.0F, -2.2F}, {4.2F, -3.0F, 2.0F, 0.0F, 2.2F}};
        for (int i = 0; i < tufts.length; i++) {
            hair.addOrReplaceChild(HAIR + i, CubeListBuilder.create().texOffs(36, 0).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                    PartPose.offsetAndRotation(tufts[i][0], tufts[i][1], tufts[i][2], tufts[i][3], 0.0F, tufts[i][4]));
        }
        head.addOrReplaceChild(SHARD, CubeListBuilder.create().texOffs(46, 0).addBox(3.9F, -8.0F, -4.0F, 1.0F, 5.0F, 5.0F),
                PartPose.ZERO);
        head.addOrReplaceChild(COWL, CubeListBuilder.create()
                .texOffs(0, 24).addBox(-5.0F, -9.4F, -4.0F, 10.0F, 4.0F, 9.0F)
                .texOffs(40, 24).addBox(-5.4F, -5.4F, -2.0F, 1.0F, 5.0F, 7.0F)
                .texOffs(40, 24).mirror().addBox(4.4F, -5.4F, -2.0F, 1.0F, 5.0F, 7.0F), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(SLEEVE, CubeListBuilder.create().mirror(left)
                    .texOffs(60, 0).addBox((left ? 1.0F : -1.0F) - 2.8F, 4.0F, -2.8F, 5.6F, 9.0F, 5.6F), PartPose.ZERO);
        }
        PartDefinition plate = body.addOrReplaceChild(PLATE, CubeListBuilder.create().texOffs(0, 40)
                .addBox(-5.0F, -5.0F, 0.0F, 10.0F, 10.0F, 2.0F), PartPose.offset(0.0F, 4.0F, 2.4F));
        plate.addOrReplaceChild(PLATE, CubeListBuilder.create().texOffs(0, 40).addBox(-5.0F, -5.0F, 0.1F, 10.0F, 10.0F, 2.0F),
                PartPose.rotation(0.0F, 0.0F, Mth.PI / 4.0F));
        PartDefinition out = root.addOrReplaceChild(OUT, CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < LIMBS; i++) {
            limb(plate, i, false);
            limb(out, i, true);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static float angle(int limb) {
        return (limb + 0.5F) * Mth.TWO_PI / LIMBS;
    }

    /** One tentacle, straight down from where it starts, each length of it thinner than the one before; spiked if so. */
    private static PartDefinition limb(PartDefinition from, int number, boolean spiked) {
        PartDefinition first = null, last = from;
        for (int i = 0; i < JOINTS; i++) {
            float half = 1.9F - 0.25F * i;
            last = last.addOrReplaceChild(i == 0 ? LIMB + number : NEXT, CubeListBuilder.create().texOffs(16 * (i / 2), 56)
                    .addBox(-half, 0.0F, -half, 2.0F * half, 8.2F, 2.0F * half), PartPose.offset(0.0F, i == 0 ? 0.0F : 8.0F, 0.0F));
            first = first == null ? last : first;
            if (spiked && i > 0) {
                last.addOrReplaceChild(SPIKE, CubeListBuilder.create().texOffs(52, 40).addBox(-0.5F, 2.0F, 0.0F, 1.0F, 1.0F, 9.0F)
                        .texOffs(52, 40).addBox(-0.5F, 6.0F, 0.0F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
            }
        }
        return first;
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Luppi him)) {
            return;
        }
        FormerEspada.Art art = him.art();
        float since = art == null ? 0.0F : him.artAge(age - him.tickCount), told = Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        boolean strikes = art != null && him.striking();
        if (art == Luppi.TAJO) {
            his.rightArm.setRotation(strikes ? -0.6F : -2.4F * told, strikes ? -0.7F : 0.0F, 0.0F);
        } else if (art == Luppi.JAULA) {
            his.rightArm.setRotation(-1.3F * (strikes ? 1.0F : told), 0.0F, 0.0F); // He closes his hand, far off.
        } else if (npc.isReleased()) {
            his.rightArm.setRotation(-0.35F, 0.0F, 0.12F);
            his.leftArm.setRotation(-0.35F, 0.0F, -0.12F);
        }
        ModelPart plate = body.getChild(PLATE);
        for (int i = 0; i < LIMBS; i++) {
            ModelPart limb = plate.getChild(LIMB + i);
            float round = angle(i);
            limb.setPos(Mth.cos(round) * 4.0F, Mth.sin(round) * 4.0F, 1.5F);
            if (art == Luppi.HELICE) {
                float turn = round + (strikes ? age * 0.6F : age * 0.15F), out = strikes ? 1.6F : Mth.lerp(told, 1.0F, 1.6F);
                point(limb, Mth.cos(turn), strikes ? 0.05F : -0.4F, Mth.sin(turn), out);
                bend(limb, 0.0F, 0.0F, 0.0F, age);
            } else if (art == Luppi.JAULA && (strikes || told > 0.5F)) {
                point(limb, Mth.cos(round) * 0.35F, 1.0F, 0.35F + Mth.sin(round) * 0.2F, 0.6F);
                bend(limb, 0.0F, 0.0F, 0.0F, age);
            } else {
                // Out from the plate, and forward over his shoulders and round his sides.
                boolean spears = art == Luppi.LANZA && strikes && i == new int[] {6, 5, 7}[Luppi.spear((int) since)]
                        && since % Luppi.EVERY < 8.0F;
                if (spears) {
                    Vector3f at = local(him, him.spot(), age).sub(plate.x + limb.x, plate.y + limb.y, plate.z + limb.z);
                    float hit = Mth.clamp(Math.min(since % Luppi.EVERY / 2.0F, (8.0F - since % Luppi.EVERY) / 3.0F), 0.0F, 1.0F);
                    point(limb, at.x, at.y, at.z, Mth.lerp(hit, 0.5F, at.length() / LENGTH));
                    bend(limb, 0.0F, 0.0F, 0.0F, age);
                } else {
                    point(limb, Mth.cos(round), Mth.sin(round) * 0.9F - 0.25F, 0.5F - (art == Luppi.LANZA ? 0.5F * told : 0.0F), 1.0F);
                    bend(limb, 0.16F, 0.14F, i * 0.9F, age);
                }
            }
        }
        cage(him, art, strikes, since, age);
    }

    /** From his feet, turned as the world is, to the model's own space: right is -x, down is +y and ahead is -z. */
    private static Vector3f local(Luppi him, Vector3f at, float age) {
        float turn = Mth.rotLerp(age - him.tickCount, him.yBodyRotO, him.yBodyRot) * Mth.DEG_TO_RAD;
        float side = Mth.cos(turn) * at.x + Mth.sin(turn) * at.z, ahead = -Mth.sin(turn) * at.x + Mth.cos(turn) * at.z;
        return new Vector3f(side, -at.y, -ahead).mul(16.0F / him.getScale()).add(0.0F, 24.0F, 0.0F);
    }

    /** Lays a tentacle from its root this way, this many times its own length. */
    private static void point(ModelPart limb, float x, float y, float z, float length) {
        float whole = Math.max(1.0E-3F, Mth.sqrt(x * x + y * y + z * z));
        limb.setRotation((float) Math.acos(Mth.clamp(y / whole, -1.0F, 1.0F)), (float) Mth.atan2(x, z), 0.0F);
        limb.yScale = length;
    }

    /** Bends each length of it on from the last, by this and as a wave of this much runs down it. */
    private static void bend(ModelPart limb, float by, float wave, float phase, float age) {
        ModelPart joint = limb;
        for (int i = 1; i < JOINTS; i++) {
            joint = joint.getChild(NEXT);
            joint.xRot = by + Mth.sin(age * 0.12F + phase + i * 0.8F) * wave;
            joint.zRot = Mth.cos(age * 0.09F + phase + i * 0.7F) * wave;
        }
    }

    /** The eight that have come up about his foe: straight at first, then bent in over its head; spiked at the last. */
    private void cage(Luppi him, FormerEspada.Art art, boolean strikes, float since, float age) {
        out.visible = art == Luppi.JAULA && strikes;
        if (!out.visible) {
            return;
        }
        Vector3f middle = local(him, him.spot(), age);
        float up = Mth.clamp(since / 4.0F, 0.0F, 1.0F) * Mth.clamp((art.lasts() - since) / 4.0F, 0.0F, 1.0F);
        float squeeze = Mth.sin(Mth.clamp(since % Luppi.EVERY / 6.0F, 0.0F, 1.0F) * Mth.PI) * 0.06F;
        for (int i = 0; i < LIMBS; i++) {
            ModelPart limb = out.getChild(LIMB + i);
            float round = angle(i), wide = (float) Luppi.CAGE * 16.0F;
            limb.setPos(middle.x + Mth.cos(round) * wide, middle.y, middle.z + Mth.sin(round) * wide);
            // Turned over, so that it rises, and about, so that it bends towards the middle.
            limb.setRotation(0.0F, (float) Mth.atan2(Mth.cos(round), -Mth.sin(round)), Mth.PI);
            limb.yScale = Math.max(0.05F, up);
            ModelPart joint = limb;
            for (int j = 1; j < JOINTS; j++) {
                joint = joint.getChild(NEXT);
                joint.setRotation(up * (0.3F + squeeze), 0.0F, 0.0F);
                joint.getChild(SPIKE).visible = since >= Luppi.SPIKES;
            }
        }
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean released = npc.isReleased();
        head.getChild(SHARD).visible = !released;
        head.getChild(COWL).visible = body.getChild(PLATE).visible = released;
    }

    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (out.visible) {
            VertexConsumer skin = buffer.getBuffer(RenderType.entityCutoutNoCull(texture(npc)));
            out.render(poseStack, skin, light, overlay);
        }
    }

    @Override
    protected int shown() {
        return body.getChild(PLATE).visible ? 2 : 0;
    }
}
