package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nnoitra;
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
 * Nnoitra's own look over an NPC's: his one eye, his grin and the patch, long hair, the great round hood that stands from
 * his jacket behind his head like a spoon's bowl, wide hakama and curled toes. Built in head, body and leg space as {@link
 * GrimmjowModel}'s parts are, no face of theirs in the plane of one it lies over, on him or on his uniform's shells, so
 * none flickers. His limbs and his body are drawn thinner than an NPC's ({@link #dress}); his size is his own creature's.
 */
final class NnoitraModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", HOOD = "hood", LEG = "leg";
    /** The sizes his face and his hood are drawn at: a pixel of the first's texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F, HOOD_SCALE = 0.7F;
    /** How thick his limbs and his body are beside an NPC's, no shorter: so, scaled up whole, he is thin and long. */
    private static final float THIN = 0.74F;
    /** The hood's leaves about its round middle, and how far each leans forward from it, in radians. */
    private static final int LEAVES = 8;
    private static final float LEAN = 0.8F;

    NnoitraModel(ModelPart root) {
        super(root);
        ModelPart face = head.getChild(FACE), hood = body.getChild(HOOD);
        face.xScale = face.yScale = face.zScale = FINE_SCALE;
        hood.xScale = hood.yScale = hood.zScale = HOOD_SCALE;
        // It hangs from his body, which is drawn thin: so much wider, it is round.
        hood.xScale /= THIN;
    }

    /**
     * Before his face, fine: a plane, clear but for his eye and his grin, and the patch standing off it. His hair hangs down
     * the back of his head, down each side and in a lock before each shoulder. The hood is a round plate far enough behind
     * that his hair turns clear of it on a level head, eight leaves about it leaning forward into a bowl, and a stem to the
     * jacket's back. Each half of his hakama hangs from its own leg, wider than the uniform's, open below, the two apart at
     * the middle; under it his boot's toe curls up.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        EnumSet<Direction> front = EnumSet.of(Direction.NORTH);
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, front)
                .texOffs(46, 0).addBox(0.6F, -12.2F, -9.4F, 7.0F, 6.0F, 1.0F), PartPose.ZERO);
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(0, 16).addBox(-4.5F, -8.0F, 4.2F, 9.0F, 8.0F, 1.0F)
                .texOffs(20, 16).addBox(-5.2F, -7.9F, -3.1F, 1.0F, 7.0F, 8.0F)
                .texOffs(38, 16).addBox(-5.7F, -7.0F, -4.8F, 2.0F, 13.0F, 1.0F)
                .mirror().addBox(3.7F, -7.0F, -4.8F, 2.0F, 13.0F, 1.0F)
                .texOffs(20, 16).addBox(4.2F, -7.9F, -3.1F, 1.0F, 7.0F, 8.0F), PartPose.ZERO);
        PartDefinition hood = root.getChild("body").addOrReplaceChild(HOOD, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-8.0F, -8.0F, 0.0F, 16.0F, 16.0F, 0.0F, front)
                .texOffs(0, 50).addBox(-4.0F, 10.0F, -11.0F, 8.0F, 4.0F, 5.0F), PartPose.offset(0.0F, -5.5F, 10.4F));
        for (int leaf = 0; leaf < LEAVES; leaf++) {
            float turn = Mth.TWO_PI * leaf / LEAVES;
            hood.addOrReplaceChild(HOOD + leaf, CubeListBuilder.create().texOffs(32, 0)
                    .addBox(-7.0F, -10.0F, 0.0F, 14.0F, 10.0F, 0.0F, front), PartPose.offsetAndRotation(
                    Mth.sin(turn) * 8.0F, -Mth.cos(turn) * 8.0F, 0.0F, LEAN, 0.0F, turn));
        }
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(LEG, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 34).addBox(left ? -2.3F : -4.7F, 1.0F, -3.5F, 7.0F, 8.0F, 7.0F, open)
                    .texOffs(28, 40).addBox(-1.5F, 10.9F, -6.5F, 3.0F, 1.0F, 4.0F)
                    .texOffs(28, 34).addBox(-1.0F, 9.1F, -7.3F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Thin, in all he wears and holds: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = THIN;
        }
    }

    /** Nor while his blade is out on its chain, drawn there ({@link ThrownCrescentRenderer}). */
    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && !hauls(npc);
    }

    @Override
    protected boolean hauls(NamedEspada npc) {
        return npc instanceof Nnoitra his && his.away();
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides his hair and his face, as Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }

    /** No part of a release: he has none to show. */
    @Override
    protected int shown() {
        return 0;
    }
}
