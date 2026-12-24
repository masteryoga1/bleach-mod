package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Yammy;
import java.util.EnumSet;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

/**
 * Yammy's own look over an NPC's: his face, the lower jaw of teeth along his chin, his skull's ridges, the bushy hair at its
 * sides and the thin tail of it behind, and his blade sheathed at his left hip, never in his hand. Built in head and body
 * space as {@link GrimmjowModel}'s parts are. His chest and his limbs are drawn thicker than an NPC's ({@link #dress}); his
 * size is his own creature's.
 */
final class YammyModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", RIDGE = "ridge", TAIL = "tail", BLADE = "blade";
    /** The size his face and his jaw are drawn at: a pixel of their texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his chest, his arms and his legs are beside an NPC's, across and through, no longer. */
    private static final float BROAD = 1.15F, DEEP = 1.3F, ARM = 1.3F;
    /** The three tufts of hair at each side, front to back: how high and how far back each hangs, its lean and its flare. */
    private static final float[][] TUFTS =
            {{-5.0F, -1.2F, -0.15F, 0.2F}, {-5.7F, 0.9F, 0.1F, 0.35F}, {-4.9F, 2.8F, 0.35F, 0.25F}};
    /** Bent over his fist: how far his legs are braced and his back is bent; and so how low his hips and neck come. */
    private static final float BRACE = 0.95F, BEND = 1.45F, HIP = 16.5F, NECK = HIP - 12.0F * Mth.cos(BEND);
    /** Whether the body posed last was bent so, and how far over on his back it was. */
    private boolean bent;
    private float tilt;

    YammyModel(ModelPart root) {
        super(root);
        ModelPart face = head.getChild(FACE);
        face.xScale = face.yScale = face.zScale = FINE_SCALE;
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it, and the jaw stands off it, its teeth before his mouth.
     * The tufts of his hair stand out from his ears, ragged below, and its tail hangs clear of his jacket's back.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH))
                .texOffs(0, 16).addBox(-9.0F, -4.8F, -9.6F, 18.0F, 5.0F, 8.0F), PartPose.ZERO);
        CubeListBuilder tuft = CubeListBuilder.create().texOffs(0, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F);
        for (float side : new float[] {-1.0F, 1.0F}) {
            for (float[] at : TUFTS) {
                head.addOrReplaceChild(HAIR + side + at[1], tuft,
                        PartPose.offsetAndRotation(3.6F * side, at[0], at[1], at[2], 0.0F, -at[3] * side));
            }
        }
        head.addOrReplaceChild(RIDGE, CubeListBuilder.create().texOffs(36, 30)
                .addBox(-0.5F, -8.7F, -3.6F, 1.0F, 1.0F, 7.0F).addBox(-2.7F, -8.5F, -3.2F, 1.0F, 1.0F, 7.0F)
                .addBox(1.7F, -8.5F, -3.2F, 1.0F, 1.0F, 7.0F), PartPose.ZERO);
        head.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(26, 30)
                .addBox(-0.5F, 0.0F, 0.0F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -6.0F, 3.8F, 0.12F, 0.0F, 0.0F));
        root.getChild("body").addOrReplaceChild(BLADE, CubeListBuilder.create()
                .texOffs(0, 42).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 11.0F)
                .texOffs(24, 42).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 1.0F)
                .texOffs(32, 42).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(5.7F, 9.0F, -2.4F, -0.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Broad, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        his.body.xScale = his.rightLeg.xScale = his.leftLeg.xScale = his.rightLeg.zScale = his.leftLeg.zScale = BROAD;
        his.body.zScale = DEEP;
        his.rightArm.xScale = his.leftArm.xScale = his.rightArm.zScale = his.leftArm.zScale = ARM;
    }

    /** With his fist in the floor, bent over it, that arm turned to its ring. His skin has no outer layer to turn too. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        Vec3 ring = npc instanceof Yammy yammy && yammy.act() == Yammy.DRIVEN ? yammy.ring() : null;
        bent = ring != null;
        // Vanilla poses neither of these, and every body of his type shares them.
        his.head.z = his.body.z = bent ? -12.0F * Mth.sin(BEND) : 0.0F;
        if (bent) {
            his.rightLeg.y = his.leftLeg.y = HIP;
            his.rightLeg.xRot = BRACE;
            his.leftLeg.xRot = -BRACE;
            his.head.y = his.body.y = his.rightArm.y = his.leftArm.y = NECK;
            his.body.xRot = BEND;
            his.rightArm.z = his.leftArm.z = his.body.z + 2.0F;
            his.leftArm.xRot = 1.0F;
            // How far to his left and before him the ring is, in the model's sixteenths of a block, his size taken out.
            Vec3 off = ring.subtract(npc.position()).yRot(npc.yBodyRot * Mth.DEG_TO_RAD).scale(16.0 / npc.getScale());
            his.rightArm.setRotation(-0.35F, (float) Mth.atan2(his.rightArm.x - off.x, his.rightArm.z + off.z), 0.0F);
        }
        // On his back, his arms flung out.
        his.rightArm.zRot += 1.4F * tilt;
        his.leftArm.zRot -= 1.4F * tilt;
    }

    @Override
    protected float tilt(NamedEspada npc, float partialTick) {
        tilt = npc instanceof Yammy yammy ? yammy.tipped(partialTick) : 0.0F;
        return tilt;
    }

    /** Never: his fists are what he uses, and his blade is at his hip. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return false;
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** No part of a release: he has none to show. For the smoke test bent over his fist counts as one, flat as two. */
    @Override
    protected int shown() {
        return tilt == 1.0F ? 2 : bent ? 1 : 0;
    }
}
