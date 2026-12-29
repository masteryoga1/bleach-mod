package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.Dordoni;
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
 * Dordoni's own look over an NPC's: a band of bone about his brow with a horn at each side, his moustache, and a ruff.
 * Released, plates and spurs on his shins, a spike at each hip, and the wind he stands on: two cyclones, a bird of wind
 * leaning out of each, and the two long necks they strike with. The wind is seen through, so it is drawn last, by itself.
 */
final class DordoniModel extends NamedEspadaRenderer.LookModel {
    private static final String BAND = "band", RUFF = "ruff", GREAVE = "greave", SPIKE = "spike", WIND = "wind",
            CYCLONE = "cyclone", BIRD = "bird", LANCE = "lance", NECK = "neck", BEAK = "beak";
    /** How many rings make a cyclone, and how high he stands on them, in blocks. */
    private static final int RINGS = 4;
    private static final float LIFT = 0.55F;
    /** The ticks a bird takes to reach all the way out, and to be back. */
    private static final float OUT = 2.0F, BACK = 4.0F;

    private final ModelPart wind;

    DordoniModel(ModelPart root) {
        super(root);
        wind = root.getChild(WIND);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head"), body = root.getChild("body");
        PartDefinition band = head.addOrReplaceChild(BAND, CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -7.3F, -4.6F, 9.0F, 2.0F, 9.0F)
                .texOffs(48, 0).addBox(-2.0F, -2.6F, -4.8F, 4.0F, 1.0F, 1.0F), PartPose.ZERO);
        body.addOrReplaceChild(RUFF, CubeListBuilder.create().texOffs(0, 12)
                .addBox(-5.0F, -0.8F, -3.6F, 10.0F, 2.0F, 7.0F), PartPose.ZERO);
        PartDefinition wind = root.addOrReplaceChild(WIND, CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            band.addOrReplaceChild(BAND + side, CubeListBuilder.create().mirror(left)
                    .texOffs(36, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 4.6F, -6.0F, -1.5F, -0.25F, 0.0F, side * 0.75F))
                    .addOrReplaceChild("tip", CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.0F, 0.0F, side * -0.7F));
            // The ends of his moustache turn up.
            band.addOrReplaceChild(BEAK + side, CubeListBuilder.create().texOffs(48, 3).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 2.0F, -1.7F, -4.4F, 0.0F, 0.0F, side * 0.5F));
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(GREAVE, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 22).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 7.0F, 6.0F)
                    .texOffs(24, 22).addBox(-0.5F, 2.0F, 2.5F, 1.0F, 6.0F, 4.0F), PartPose.ZERO);
            body.addOrReplaceChild(SPIKE + side, CubeListBuilder.create().mirror(left)
                    .texOffs(36, 22).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                    PartPose.offsetAndRotation(side * 4.0F, 11.0F, 1.5F, -0.5F, 0.0F, side * 1.0F));
            PartDefinition cyclone = wind.addOrReplaceChild(CYCLONE + side, CubeListBuilder.create(),
                    PartPose.offset(side * 4.2F, 0.0F, 0.0F));
            for (int i = 0; i < RINGS; i++) {
                float wide = 10.0F - 2.0F * i;
                cyclone.addOrReplaceChild(CYCLONE + i, CubeListBuilder.create().texOffs(0, 64)
                        .addBox(-wide / 2.0F, 0.0F, -wide / 2.0F, wide, 4.0F, wide), PartPose.offset(0.0F, 14.5F + 4.6F * i, 0.0F));
            }
            PartDefinition bird = wind;
            for (int i = 0; i < 3; i++) {
                bird = bird.addOrReplaceChild(BIRD + (i == 0 ? side : ""), CubeListBuilder.create().texOffs(48, 64)
                        .addBox(-2.0F, -8.0F, -2.0F, 4.0F, 8.0F, 4.0F), i == 0
                        ? PartPose.offsetAndRotation(side * 6.0F, 18.0F, 3.0F, 0.5F, 0.0F, side * 1.1F)
                        : PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, -0.3F, 0.0F, side * -0.55F));
            }
            beak(bird, PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.25F, 0.0F, 0.0F));
            PartDefinition lance = wind.addOrReplaceChild(LANCE + side, CubeListBuilder.create(), PartPose.offset(0.0F, 15.5F, 0.0F));
            lance.addOrReplaceChild(NECK, CubeListBuilder.create().texOffs(0, 84)
                    .addBox(-1.5F, -1.5F, -16.0F, 3.0F, 3.0F, 16.0F), PartPose.ZERO);
            beak(lance, PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A bird's head of wind, its hooked beak forward. */
    private static void beak(PartDefinition neck, PartPose at) {
        neck.addOrReplaceChild(BEAK, CubeListBuilder.create()
                .texOffs(64, 64).addBox(-2.5F, -3.0F, -4.0F, 5.0F, 5.0F, 6.0F)
                .texOffs(88, 64).addBox(-1.5F, -1.5F, -9.0F, 3.0F, 2.0F, 5.0F)
                .texOffs(88, 72).addBox(-1.0F, 0.5F, -9.0F, 2.0F, 2.0F, 2.0F), at);
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Dordoni body)) {
            return;
        }
        FormerEspada.Art art = body.art();
        float since = art == null ? 0.0F : body.artAge(age - body.tickCount);
        float drawn = art == null || body.striking() ? 1.0F : Mth.clamp(since / 8.0F, 0.0F, 1.0F);
        if (body.isReleased()) {
            // On his cyclones he does not walk.
            his.rightLeg.xRot = Mth.sin(age * 0.1F) * 0.06F;
            his.leftLeg.xRot = -his.rightLeg.xRot;
        }
        if (art == Dordoni.PATADA || art == Dordoni.PICOTEAR) {
            boolean out = body.striking();
            his.rightLeg.setRotation(out ? -1.6F : art == Dordoni.PATADA ? 0.9F * drawn : -0.9F * drawn, 0.0F, out ? 0.0F : 0.3F * drawn);
            his.leftLeg.xRot = out ? 0.35F : 0.0F;
            his.rightArm.setRotation(out ? 0.9F : -0.5F * drawn, 0.0F, 0.5F);
            his.leftArm.setRotation(out ? 0.6F : -0.9F * drawn, 0.0F, -0.6F);
        } else if (art == Dordoni.MELLIZOS) {
            float open = body.striking() ? 1.5F - 1.3F * Mth.clamp(since / 10.0F, 0.0F, 1.0F) : 1.9F * drawn;
            his.rightArm.setRotation(body.striking() ? -1.2F : 0.0F, 0.0F, open);
            his.leftArm.setRotation(body.striking() ? -1.2F : 0.0F, 0.0F, -open);
        }
        blows(body, art, since, his.head.xRot, age);
    }

    /** Turns his cyclones, and lays the necks of wind along what they strike. */
    private void blows(Dordoni body, FormerEspada.Art art, float since, float pitch, float age) {
        boolean strikes = art != null && body.striking() && art != Dordoni.PATADA;
        for (int side = -1; side <= 1; side += 2) {
            ModelPart cyclone = wind.getChild(CYCLONE + side), bird = wind.getChild(BIRD + side), lance = wind.getChild(LANCE + side);
            for (int i = 0; i < RINGS; i++) {
                cyclone.getChild(CYCLONE + i).yRot = side * age * (0.35F + 0.12F * i);
            }
            boolean mine = strikes && (art == Dordoni.MELLIZOS || side < 0);
            bird.visible = !mine;
            // They rear up as they are told to strike.
            float rears = art == null || art == Dordoni.PATADA || strikes || art == Dordoni.PICOTEAR && side > 0 ? 0.0F
                    : Mth.clamp(since / 10.0F, 0.0F, 1.0F);
            bird.zRot = side * (1.1F - 0.5F * rears + Mth.sin(age * 0.09F + side) * 0.08F);
            bird.xRot = 0.5F + 0.5F * rears;
            lance.visible = mine;
            if (mine) {
                float reach = body.span() * Math.min(Mth.clamp(since / OUT, 0.05F, 1.0F),
                        Mth.clamp((art.lasts() - since) / BACK, 0.05F, 1.0F));
                lance.setRotation(pitch, art == Dordoni.MELLIZOS ? -side * closing(since) * Mth.DEG_TO_RAD : 0.0F, 0.0F);
                lance.getChild(NECK).zScale = reach;
                lance.getChild(NECK).zRot = age * 0.6F;
                lance.getChild(BEAK).z = -16.0F * reach;
            }
        }
    }

    /** How far out the twin birds are drawn, in degrees: from one blow to the next they close in. */
    private static float closing(float since) {
        float at = Mth.clamp(since / Dordoni.CLOSING_EVERY, 0.0F, Dordoni.CLOSING.length - 1.0F);
        int from = Math.min((int) at, Dordoni.CLOSING.length - 2);
        return Mth.lerp(at - from, Dordoni.CLOSING[from], Dordoni.CLOSING[from + 1]);
    }

    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        rightLeg.getChild(GREAVE).visible = leftLeg.getChild(GREAVE).visible = npc.isReleased();
        body.getChild(SPIKE + -1).visible = body.getChild(SPIKE + 1).visible = npc.isReleased();
        wind.visible = npc.isReleased();
    }

    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        if (wind.visible) {
            VertexConsumer seen = buffer.getBuffer(RenderType.entityTranslucent(texture(npc)));
            wind.render(poseStack, seen, light, overlay);
        }
    }

    @Override
    protected float lift(NamedEspada npc) {
        return npc.isReleased() ? LIFT : 0.0F;
    }

    @Override
    protected int shown() {
        return wind.visible ? 2 : 0;
    }
}
