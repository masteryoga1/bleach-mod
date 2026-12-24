package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Starrk;
import java.util.EnumSet;
import java.util.List;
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

/**
 * Starrk's own look over an NPC's: dark hair to his neck in a few locks, his jacket's high collar, open in front, and the jaw
 * of bone that lies round his throat there. Built in head and body space as {@link GrimmjowModel}'s parts are, no face of
 * theirs in the plane of one it lies over, on him or on his uniform's shells, so none flickers. Asleep he lies on his back,
 * a hand on his belly and an arm up by his head, his blade put away, his eyes shut but for the left as he greets a soul.
 */
final class StarrkModel extends NamedEspadaRenderer.LookModel {
    static final String HAIR = "hair", COLLAR = "collar", JAW = "jaw", LID = "lid";
    /** The size the bone is drawn at, its teeth so fine; and how thick his body and limbs are beside an NPC's, no shorter. */
    private static final float FINE_SCALE = 0.5F, LEAN = 0.92F;
    /** His hair's locks: where each grows from, then how far it leans back and to his right. Three are at his nape. */
    private static final float[][] LOCKS = {{-2.8F, -4.6F, 4.2F, 0.55F, 0.2F}, {0.2F, -5.0F, 4.4F, 0.65F, 0.0F},
            {3.0F, -4.4F, 4.2F, 0.5F, -0.25F}, {-4.4F, -6.6F, -2.8F, -0.08F, 0.12F}, {4.4F, -6.8F, -2.6F, -0.1F, -0.15F}};
    /** How far on his back he is, 0 to 1, in the body drawn now. */
    private float laid;

    StarrkModel(ModelPart root) {
        super(root);
        ModelPart collar = body.getChild(COLLAR), jaw = body.getChild(JAW);
        // Both hang from his body, drawn lean: so much wider, they stand clear of it.
        collar.xScale = collar.zScale = 1.0F / LEAN;
        jaw.yScale = FINE_SCALE;
        jaw.xScale = jaw.zScale = FINE_SCALE / LEAN;
    }

    /** The collar's planes stand past a turned head's corners but for a sliver, the jaw under his chin, over his jacket. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), body = root.getChild("body");
        PartDefinition hair = root.getChild("head").addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-4.5F, -5.5F, 0.5F, 9.0F, 5.0F, 4.0F), PartPose.ZERO);
        CubeListBuilder lock = CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 6.0F, 1.0F);
        for (int side : new int[] {-1, 1}) {
            root.getChild("head").addOrReplaceChild(LID + side, CubeListBuilder.create().texOffs(48, 0)
                    .addBox(2.0F * side - 1.0F, -4.0F, -4.1F, 2.0F, 1.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        }
        for (float[] at : LOCKS) {
            hair.addOrReplaceChild(HAIR + at[0], lock, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
        body.addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 36).addBox(-6.0F, -3.6F, -5.5F, 12.0F, 4.0F, 11.0F,
                EnumSet.complementOf(EnumSet.of(Direction.UP, Direction.DOWN))), PartPose.ZERO);
        body.addOrReplaceChild(JAW, CubeListBuilder.create().texOffs(0, 21)
                .addBox(-9.5F, -0.6F, -9.8F, 19.0F, 6.0F, 9.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Lean, in all he wears: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = LEAN;
        }
    }

    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        his.rightArm.xRot = Mth.lerp(laid, his.rightArm.xRot, -0.5F);
        his.rightArm.yRot = Mth.lerp(laid, his.rightArm.yRot, -0.5F);
        his.leftArm.zRot = Mth.lerp(laid, his.leftArm.zRot, -2.4F);
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        head.getChild(LID + -1).visible = npc instanceof Starrk his && his.asleep();
        head.getChild(LID + 1).visible = npc instanceof Starrk his && his.act() == Starrk.ASLEEP;
        for (int nape = 0; nape < 3; nape++) {
            // Along his nape as he lies on it.
            head.getChild(HAIR).getChild(HAIR + LOCKS[nape][0]).xRot = LOCKS[nape][3] * (1.0F - laid);
        }
    }

    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && !(npc instanceof Starrk his && his.asleep());
    }

    @Override
    protected float tilt(NamedEspada npc, float partialTick) {
        laid = npc instanceof Starrk his ? his.laid(partialTick) : 0.0F;
        return laid;
    }

    /** As much as his hair is deeper than his head, which lies on what he lies on. */
    @Override
    protected float lift(NamedEspada npc) {
        return npc instanceof Starrk his ? 0.06F * his.laid(1.0F) : 0.0F;
    }

    @Override
    protected int shown() {
        return 0;
    }
}
