package io.github.masteryoga1.bleach.client;

import com.google.common.collect.Iterables;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.Nnoitra;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
 *
 * <p>Released he wears neither hood nor patch, but two horns that lie over his head like a crescent moon, a mark on his
 * face and teeth over the dark where his left eye would be, and his arms, cased from the elbow down in dark shell, a long
 * scythe in each hand. The upper two are his body's own, so that what is worn on them stays on them; the rest are parts of
 * this look. Each ({@link Nnoitra.Arm}) is posed by itself ({@link #pose}), and what this look adds to it is one part.
 */
final class NnoitraModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", HOOD = "hood", LEG = "leg", PATCH = "patch",
            EYE = "eye", HORN = "horn", SCYTHE = "scythe", JOINT = "joint";
    /** The sizes his face and his hood are drawn at: a pixel of the first's texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F, HOOD_SCALE = 0.7F;
    /** How thick his limbs and his body are beside an NPC's, no shorter: so, scaled up whole, he is thin and long. */
    private static final float THIN = 0.74F;
    /** The hood's leaves about its round middle, and how far each leans forward from it, in radians. */
    private static final int LEAVES = 8;
    private static final float LEAN = 0.8F;
    /** How far each piece of a horn turns up from the last, from his crown out, in radians. */
    private static final float[] TURNS = {0.1F, 0.4F, 0.5F, 0.5F};
    /** The size of his left horn, beside his right's. */
    private static final float LESSER = 0.75F;
    /** How far his released arms lean out from him, by their pair, in radians: clear of his body, and of the other pair. */
    private static final float[] OUT = {0.6F, 0.35F, 0.3F};
    /** How each pair holds its scythes: how far the pole is turned forward, out to its side and over, in radians. */
    private static final float[][] HELD = {{0.7F, 0.35F, 0.7F}, {0.4F, 0.8F, 0.9F}, {0.5F, 3.0F, 0.8F}};
    /** Raised for his strokes: how far up each pair is, the hidden by way of his back, and leans out, a fan; each pole up. */
    private static final float[] UP = {-3.0F, -3.0F, 2.9F}, OUT_UP = {0.45F, 1.1F, 1.1F};
    private static final float HELD_UP = 3.3F;
    /** What he wears sealed alone, and what released alone; and of that, what is this look's of each arm, in their order. */
    private final List<ModelPart> sealed, released, arms;

    NnoitraModel(ModelPart root) {
        super(root);
        ModelPart hood = body.getChild(HOOD), lesser = head.getChild("left_" + HORN);
        sealed = List.of(head.getChild(PATCH), hood);
        arms = Stream.of(Nnoitra.Arm.values())
                .map(arm -> (arm.pair > 0 ? root : arm.left ? leftArm : rightArm).getChild(arm.name())).toList();
        released = new ArrayList<>(List.of(head.getChild(EYE), head.getChild("right_" + HORN), lesser));
        released.addAll(arms);
        for (ModelPart fine : List.of(head.getChild(FACE), head.getChild(PATCH), head.getChild(EYE))) {
            fine.xScale = fine.yScale = fine.zScale = FINE_SCALE;
        }
        lesser.xScale = lesser.yScale = lesser.zScale = LESSER;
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
     *
     * <p>Of his release: a plane before his face's, clear but for the mark, the teeth and the dark under them; each horn, of
     * four pieces; for each arm its shell, over forearm and hand, the upper arm of one not his body's, and its scythe,
     * leaning out from him, its blade three pieces curving down from its pole's head.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        EnumSet<Direction> front = EnumSet.of(Direction.NORTH);
        head.addOrReplaceChild(FACE, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, front), PartPose.ZERO);
        head.addOrReplaceChild(EYE, CubeListBuilder.create()
                .texOffs(44, 16).addBox(-8.0F, -16.0F, -8.9F, 16.0F, 16.0F, 0.0F, front), PartPose.ZERO);
        head.addOrReplaceChild(PATCH, CubeListBuilder.create()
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
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition horn = head;
            for (int i = 0; i < 4; i++) {
                horn = horn.addOrReplaceChild(i == 0 ? side + HORN : JOINT, CubeListBuilder.create().texOffs(4, 64)
                        .addBox(left ? 0.0F : -5.0F, i / 2.0F - 2.0F, i / 2.0F - 2.0F, 5.0F, 4.0F - i, 4.0F - i),
                        PartPose.offsetAndRotation(i == 0 ? 0.0F : out * 5.0F, i == 0 ? -8.5F : 0.0F, 0.0F, 0.0F, 0.0F,
                        -out * TURNS[i]));
            }
        }
        for (Nnoitra.Arm arm : Nnoitra.Arm.values()) {
            float out = arm.left ? 1.0F : -1.0F, inside = arm.left ? -1.0F : -3.0F;
            float[] held = HELD[arm.pair];
            CubeListBuilder cased = CubeListBuilder.create().mirror(arm.left)
                    .texOffs(24, 84).addBox(inside, 4.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.3F));
            if (arm.pair > 0) {
                cased.texOffs(8, 84).addBox(inside, -2.0F, -2.0F, 4.0F, 7.0F, 4.0F);
            }
            PartDefinition scythe = (arm.pair > 0 ? root : root.getChild(arm.left ? "left_arm" : "right_arm"))
                    .addOrReplaceChild(arm.name(), cased, PartPose.ZERO).addOrReplaceChild(SCYTHE, CubeListBuilder.create()
                    .texOffs(0, 64).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 26.0F, 1.0F),
                    PartPose.offsetAndRotation(out, 9.5F, 0.0F, held[0], -out * held[1], out * held[2]));
            for (int i = 0; i < 3; i++) {
                scythe = scythe.addOrReplaceChild(JOINT, CubeListBuilder.create().texOffs(4 + 16 * i, 72)
                        .addBox(-0.5F, -2.0F, -7.0F, 1.0F, 4.0F - i, 7.0F, new CubeDeformation(-0.05F * (i + 1), 0.0F, 0.0F)),
                        PartPose.offsetAndRotation(0.0F, i == 0 ? -20.0F : 0.0F, i == 0 ? 0.0F : -7.0F, 0.45F, 0.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** Thin, in all he wears and holds: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = THIN;
        }
        // Each way every time, so that an arm gone from one of him is there on the next drawn.
        his.rightArm.visible = his.rightSleeve.visible = has(npc, Nnoitra.Arm.UPPER_RIGHT);
        his.leftArm.visible = his.leftSleeve.visible = has(npc, Nnoitra.Arm.UPPER_LEFT);
    }

    private static boolean has(NamedEspada npc, Nnoitra.Arm arm) {
        return npc instanceof Nnoitra his && his.has(arm);
    }

    /**
     * Released, his arms lean out from him, whichever way each swings or is raised. The lower two hang from under the upper
     * and behind, a little back, and swing with them half as far, against the leg on their side, and the hidden two reach out
     * behind him: no blow moves them, and of his arts only his scythes, for which each arm rises and falls by itself ({@link
     * Nnoitra#raise}). But a lower arm whose upper is gone does all that one would.
     */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Nnoitra nnoitra) || !npc.isReleased()) {
            return;
        }
        for (Nnoitra.Arm arm : Nnoitra.Arm.values()) {
            if (!nnoitra.has(arm)) {
                continue;
            }
            ModelPart upper = arm.left ? his.leftArm : his.rightArm, part = upper;
            boolean back = arm.pair > 1;
            if (arm.pair > 0) {
                part = arms.get(arm.ordinal());
                part.copyFrom(upper);
                part.setPos(upper.x * (back ? 0.8F : 1.0F), upper.y + (back ? 0.5F : 4.0F), upper.z + (back ? 4.0F : 2.5F));
                if (back || upper.visible) {
                    float leg = (arm.left ? his.leftLeg : his.rightLeg).xRot;
                    part.setRotation(0.5F * arm.pair - 0.35F * leg, his.body.yRot, 0.0F);
                }
            }
            float up = nnoitra.raise(arm, age), lean = Mth.lerp(up, OUT[arm.pair], OUT_UP[arm.pair]);
            float out = arm.left ? lean : -lean;
            part.xRot = Mth.lerp(up, part.xRot, UP[arm.pair]);
            // Turned in its hand by the time the arm is half up, so that no blade passes through him.
            arms.get(arm.ordinal()).getChild(SCYTHE).xRot = Mth.clampedLerp(HELD[arm.pair][0], HELD_UP, 2.0F * up);
            part.yRot += out * Mth.sin(part.xRot);
            part.zRot -= out * Mth.cos(part.xRot);
        }
    }

    @Override
    protected int raised(float past) {
        return (int) arms.subList(2, arms.size()).stream().filter(arm -> arm.visible && Math.abs(arm.xRot) > -past).count();
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return Iterables.concat(super.bodyParts(), arms.subList(2, arms.size()));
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

    /** Anything worn on his head (a helmet or a skull given by command) hides all his head's parts, as Grimmjow's. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        sealed.forEach(part -> part.visible = !npc.isReleased());
        released.forEach(part -> part.visible = npc.isReleased());
        Stream.of(Nnoitra.Arm.values()).filter(arm -> !has(npc, arm)).forEach(arm -> arms.get(arm.ordinal()).visible = false);
    }

    /** How many parts of his release the last {@link #wear} set to show. */
    @Override
    protected int shown() {
        return (int) released.stream().filter(part -> part.visible).count();
    }
}
