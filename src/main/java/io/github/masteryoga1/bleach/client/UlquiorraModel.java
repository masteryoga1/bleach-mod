package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.ArrancarNpc;
import io.github.masteryoga1.bleach.entity.NamedEspada;
import io.github.masteryoga1.bleach.entity.TailGoal;
import io.github.masteryoga1.bleach.entity.Ulquiorra;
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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Ulquiorra's own look over an NPC's: his face, short, untidy hair, half a white helmet with one horn, his coat's high
 * collar and two long tails, his sash's ends and wide hakama. Built in head, body and leg space as {@link GrimmjowModel}'s
 * parts are, no face of theirs in the plane of one it lies over, on him or on his uniform's shells, so none flickers.
 *
 * <p>Released, the lines down his face are black, the helmet is whole, with a second horn, his hair falls down his back, a
 * robe is in his hakama's place, two black wings of two pieces grow from his shoulder blades and a lance of light lies at
 * his right hand. The wings stir by his age, and open wide with each blow. In his Segunda Etapa helmet, robe and lance are
 * gone and two long black horns stand up from his brow; the black lines and the long hair stay, and the wings, edged in
 * green. A second skin and look sheet bare his chest, with a larger hole, and turn his eyes yellow, and black fur is on
 * his shoulders, his forearms and his legs. A long black tail hangs from low on his back, and a spear of light may grow
 * across between his raised hands.
 */
final class UlquiorraModel extends NamedEspadaRenderer.LookModel {
    static final String FACE = "face", HAIR = "hair", HELMET = "helmet", HORN = "horn", COLLAR = "collar", LEG = "leg",
            TUFT = "tuft", BLACK_FACE = "black_face", HALF = "half", FALL = "fall", ROBE = "robe", WING = "wing",
            JOINT = "joint", LANCE = "lance", HORNED = "horned", RUFF = "ruff", FUR = "fur", TAIL = "tail", SPEAR = "spear";
    /** His skin and his look's sheet in his Segunda Etapa, laid out as his others are. */
    private static final ResourceLocation SEGUNDA_SKIN = BleachMod.id("textures/entity/ulquiorra_segunda.png"),
            SEGUNDA_LOOK = BleachMod.id("textures/entity/ulquiorra_segunda_look.png");
    /** The size his face is drawn at: a pixel of its texture is half one of his skin. */
    private static final float FINE_SCALE = 0.5F;
    /** How thick his limbs and his body are beside an NPC's, no shorter. */
    private static final float THIN = 0.86F;
    /** His right arm with its hand in his pocket, forward and in to his hip; his left raised, out past his horn: radians. */
    private static final float POCKET_FORWARD = 0.2F, POCKET_IN = 0.14F, RAISED_OUT = 0.4F;
    /** His hair's tufts, clear of the helmet: where each grows from, then how far it leans forward and to his left. */
    private static final float[][] TUFTS = {{-3.0F, -8.1F, -2.4F, 0.5F, -0.7F}, {-3.6F, -8.0F, 1.4F, -0.4F, -0.9F},
            {-1.0F, -8.3F, 1.0F, -0.6F, -0.2F}, {-2.4F, -6.6F, 4.1F, -1.3F, -0.4F}, {1.8F, -5.4F, 4.1F, -1.5F, 0.4F}};
    /** The horn's three pieces, each 4 long from the end of the one before: how thick it is and how far it turns out. */
    private static final float[][] HORNS = {{3.0F, 1.2F, 38.0F}, {2.0F, -0.5F, 50.0F}, {1.0F, -0.6F, 58.0F}};
    /** His hair's fall, a lock to a row: where it hangs from, then how far it leans back and to his left. */
    private static final float[][] LOCKS = {{0.0F, 0.0F, 3.6F, 0.12F, 0.0F}, {-2.6F, 0.2F, 3.3F, 0.2F, 0.16F},
            {2.6F, 0.2F, 3.3F, 0.2F, -0.16F}};
    /** His last two horns, as those rows are: they lean back a little, and out. */
    private static final float[][] UPRIGHTS = {{-2.4F, -7.6F, -2.4F, -0.2F, -0.15F}, {2.4F, -7.6F, -2.4F, -0.2F, 0.15F}};
    /** His lance's turn from his arm; how far back a wing's two pieces are swept at rest; and how fast and far they stir. */
    private static final float LANCE_TURN = 1.3F, SWEEP = 1.0F, BEND = -0.6F, PACE = 0.07F, STIR = 0.06F;
    /** How far behind his spine they grow: within his robe's shell, and nearer in his Segunda Etapa, which has none. */
    private static final float ROOT = 2.9F, BARE_ROOT = 2.3F;
    /** How fast they beat as he rises; how far each leg turns as he kneels, one before him; and how much lower he then is. */
    private static final float BEAT = 0.8F, KNEE = 1.0F, KNEEL = 0.32F;
    /**
     * His tail's five pieces from the root, each 10 long and thinner than the last: how far each bends up from the last, the
     * first from hanging, as he stands, as it is drawn back and as it goes round; then how far to his left, in those two.
     * Drawn back it lies over the floor to his left, under the wings and out past them, its end up. As it goes round it is
     * straight, and longer by this share, to be drawn as far as it strikes; and on this tick its round is over.
     */
    private static final float[][] TRAIL = {{0.87F, 0.79F, 0.79F, 0.34F, 0.34F}, {0.36F, 0.03F, 0.19F, 0.71F, 0.81F},
            {0.39F, -0.16F, 0.11F, 0.41F, -0.03F}, {0.3F, 0.05F, 0.1F, 0.05F, -0.04F}, {0.3F, 0.58F, 0.12F, 0.46F, -0.09F}};
    private static final float TAPER = 0.88F, LONGER = 0.68F, ROUND_OVER = TailGoal.BACK_TICKS + TailGoal.ROUND_TICKS;
    /** How far it sways, more towards its end, how far each piece comes behind the last, and how far a stride moves it. */
    private static final float SWAY = 0.05F, LAG = 0.7F, STRIDE = 0.68F;
    /** How far his arms turn up, and out, to hold his spear; and the least of its length it is drawn at as it begins. */
    private static final float ALOFT = 2.7F, APART = 0.2F, SPARK = 0.05F;
    /** How far his head bows as he mends; and the ticks his hand takes to go out, once he is beaten. */
    private static final float BOWED = 0.35F, REACHING = 8.0F;

    private final ModelPart lance, spear, tail;
    /** What he shows only sealed; and in Murciélago and in his Segunda Etapa, which share some. The last go in this order. */
    private final List<ModelPart> sealed, released, segunda;

    UlquiorraModel(ModelPart root) {
        super(root);
        ModelPart face = head.getChild(FACE), black = head.getChild(BLACK_FACE), collar = body.getChild(COLLAR);
        face.xScale = face.yScale = face.zScale = black.xScale = black.yScale = black.zScale = FINE_SCALE;
        lance = root.getChild(LANCE);
        spear = root.getChild(SPEAR);
        tail = body.getChild(TAIL);
        sealed = List.of(face, head.getChild(TUFT), collar, rightLeg.getChild(LEG), leftLeg.getChild(LEG));
        released = List.of(black, head.getChild(HALF), body.getChild(FALL), rightLeg.getChild(ROBE), leftLeg.getChild(ROBE),
                body.getChild(WING + -1), body.getChild(WING + 1), lance);
        segunda = List.of(body.getChild(WING + -1), body.getChild(WING + 1), tail, body.getChild(FALL),
                rightLeg.getChild(FUR), leftLeg.getChild(FUR), rightArm.getChild(FUR), leftArm.getChild(FUR),
                body.getChild(RUFF), head.getChild(HORNED), black, spear);
        // They hang from his body, drawn thin: so much wider, his collar stands clear of his head, and his tail is whole.
        collar.xScale = collar.zScale = tail.xScale = tail.zScale = 1.0F / THIN;
    }

    /**
     * His face is a fine plane, clear but for what is drawn on it. The collar's four planes stand past the corners of a
     * turned head but for a sliver, clear before his mouth and his throat. Each half of his hakama hangs from its own leg,
     * and with it one of his coat's tails, behind, and an end of his sash, before, so that he strides through no cloth.
     *
     * <p>Of his release: the helmet's other half is its mirror, with a ridge over the seam; the robe's halves hang as the
     * hakama's do; each wing is one plane, drawn on both sides, its root within the jacket's shell; and the lance, a part by
     * itself since it is drawn by itself ({@link #glaze}), points ahead from his hanging hand, its head raised a little.
     *
     * <p>Of his second, his fur: a sleeve open at the elbow, ending in claws; two boxes a leg, the upper out past the lower,
     * their inner sides within the uniform's shell; and a piece over each shoulder, from beside his neck, clear of his hole.
     * Each is 5 wide, that it stand clear of the skin once drawn thin. And his tail, a chain on a part that only undoes his
     * body's thinness. His spear, of the lance's texels, lies across over his brow, before his hair and his horns, alike at
     * both ends; and it is as long as he gathers it, both ways from its middle.
     */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = bare();
        PartDefinition root = mesh.getRoot(), head = root.getChild("head");
        head.addOrReplaceChild(FACE, CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        head.addOrReplaceChild(BLACK_FACE, CubeListBuilder.create().texOffs(64, 0)
                .addBox(-8.0F, -16.0F, -8.6F, 16.0F, 16.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        head.addOrReplaceChild(HAIR, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-4.5F, -8.5F, -4.5F, 9.0F, 3.0F, 9.0F)
                .texOffs(16, 12).addBox(-4.5F, -5.5F, 0.5F, 9.0F, 4.0F, 4.0F), PartPose.ZERO);
        strands(head.addOrReplaceChild(TUFT, CubeListBuilder.create(), PartPose.ZERO), TUFTS, CubeListBuilder.create()
                .texOffs(52, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F));
        helmet(head.addOrReplaceChild(HELMET, CubeListBuilder.create(), PartPose.ZERO), 1);
        helmet(head.addOrReplaceChild(HALF, CubeListBuilder.create().texOffs(80, 0)
                .addBox(-0.5F, -9.7F, -5.4F, 1.0F, 5.0F, 9.0F), PartPose.ZERO), -1);
        strands(head.addOrReplaceChild(HORNED, CubeListBuilder.create(), PartPose.ZERO), UPRIGHTS, CubeListBuilder.create()
                .texOffs(100, 24).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                .texOffs(112, 24).addBox(-1.0F, -9.8F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(120, 24).addBox(-0.5F, -14.6F, -0.5F, 1.0F, 5.0F, 1.0F));
        root.getChild("body").addOrReplaceChild(COLLAR, CubeListBuilder.create().texOffs(0, 32)
                .addBox(-6.0F, -3.6F, -5.5F, 12.0F, 4.0F, 11.0F, EnumSet.of(Direction.NORTH, Direction.EAST,
                        Direction.SOUTH, Direction.WEST)), PartPose.ZERO);
        EnumSet<Direction> open = EnumSet.complementOf(EnumSet.of(Direction.UP));
        for (boolean left : new boolean[] {false, true}) {
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(LEG, CubeListBuilder.create().mirror(left)
                    .texOffs(0, 47).addBox(left ? -2.3F : -4.7F, 0.9F, -3.5F, 7.0F, 9.0F, 7.0F, open)
                    .texOffs(28, 47).addBox(left ? -1.2F : -2.8F, 0.3F, 3.3F, 4.0F, 10.0F, 1.0F)
                    .texOffs(38, 47).addBox(left ? -1.4F : 0.4F, -1.5F, -4.2F, 1.0F, 5.0F, 1.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(ROBE, CubeListBuilder.create().mirror(left)
                    .texOffs(64, 40).addBox(left ? -2.3F : -4.7F, -0.6F, -3.4F, 7.0F, 12.0F, 7.0F, open), PartPose.ZERO);
            root.getChild(left ? "left_arm" : "right_arm").addOrReplaceChild(FUR, CubeListBuilder.create().mirror(left)
                    .texOffs(42, 47).addBox(left ? -1.5F : -3.5F, 4.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.ZERO);
            root.getChild(left ? "left_leg" : "right_leg").addOrReplaceChild(FUR, CubeListBuilder.create().mirror(left)
                    .texOffs(92, 40).addBox(left ? -2.3F : -2.7F, 4.0F, -2.5F, 5.0F, 6.0F, 5.0F)
                    .addBox(left ? -2.3F : -2.7F, -0.6F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
        }
        PartDefinition body = root.getChild("body");
        strands(body.addOrReplaceChild(FALL, CubeListBuilder.create(), PartPose.ZERO), LOCKS, CubeListBuilder.create()
                .texOffs(100, 0).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 14.0F, 1.0F));
        PartDefinition ruff = body.addOrReplaceChild(RUFF, CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            ruff.addOrReplaceChild(RUFF + side, CubeListBuilder.create().mirror(side > 0).texOffs(92, 52)
                    .addBox(side > 0 ? 0.0F : -5.0F, 0.0F, -3.5F, 5.0F, 4.0F, 7.0F), PartPose.offsetAndRotation(
                    side * 3.9F, -1.8F, 0.0F, 0.0F, 0.0F, side * 0.2F));
            body.addOrReplaceChild(WING + side, wing(side, 64, 16.0F), PartPose.offset(side * 1.5F, 2.0F, ROOT))
                    .addOrReplaceChild(JOINT, wing(side, 80, 20.0F), PartPose.offset(side * 16.0F, 0.0F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild(TAIL, CubeListBuilder.create(), PartPose.ZERO);
        for (float[] piece : TRAIL) {
            tail = tail.addOrReplaceChild(TAIL, CubeListBuilder.create().texOffs(54, 4)
                    .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
                    piece == TRAIL[0] ? PartPose.offset(0.0F, 11.8F, 2.4F) : PartPose.offset(0.0F, 9.6F, 0.0F));
        }
        root.addOrReplaceChild(LANCE, CubeListBuilder.create(), PartPose.ZERO).addOrReplaceChild(LANCE,
                CubeListBuilder.create().texOffs(108, 0).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 20.0F, 1.0F)
                        .texOffs(112, 0).addBox(-1.0F, -23.5F, -1.0F, 2.0F, 10.0F, 2.0F),
                PartPose.offsetAndRotation(-1.0F, 9.5F, 0.0F, LANCE_TURN, 0.0F, 0.0F));
        CubeListBuilder spear = CubeListBuilder.create().texOffs(108, 0).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 20.0F, 1.0F);
        for (int end = -1; end <= 1; end += 2) {
            spear.texOffs(112, 0).addBox(-1.0F, end * 14.0F - 5.0F, -1.0F, 2.0F, 10.0F, 2.0F)
                    .texOffs(108, 0).addBox(-0.5F, end * 20.5F - 2.0F, -0.5F, 1.0F, 4.0F, 1.0F);
        }
        root.addOrReplaceChild(SPEAR, spear, PartPose.offsetAndRotation(0.0F, -9.2F, -5.6F, 0.0F, 0.0F, Mth.HALF_PI));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Hangs one of these from this part for each row: its place, then its turn about x and about z. */
    private static void strands(PartDefinition part, float[][] rows, CubeListBuilder strand) {
        for (float[] at : rows) {
            part.addOrReplaceChild(HAIR + at[0], strand, PartPose.offsetAndRotation(at[0], at[1], at[2], at[3], 0.0F, at[4]));
        }
    }

    /** Builds half the helmet and its horn on this part, at this side of his head: 1 for his left. */
    private static void helmet(PartDefinition helmet, int side) {
        boolean left = side > 0;
        PartDefinition horn = helmet.addOrReplaceChild(HELMET, CubeListBuilder.create().mirror(!left)
                .texOffs(0, 20).addBox(left ? 0.2F : -5.2F, -9.2F, -5.1F, 5.0F, 4.0F, 8.0F)
                .texOffs(26, 20).addBox(left ? 4.3F : -5.3F, -5.4F, -2.6F, 1.0F, 3.0F, 5.0F), PartPose.ZERO);
        for (float[] piece : HORNS) {
            horn = horn.addOrReplaceChild(HORN, CubeListBuilder.create().texOffs((int) piece[2], 20)
                    .addBox(-piece[0] / 2.0F, -4.0F, -piece[0] / 2.0F, piece[0], 4.0F, piece[0]), piece == HORNS[0]
                    ? PartPose.offsetAndRotation(side * 4.4F, -7.4F, -1.2F, 0.3F, 0.0F, side * piece[1])
                    : PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.0F, 0.0F, side * piece[1]));
        }
    }

    /** One piece of the wing at this side, this wide out from its joint, its texture from this column: one plane, 24 high. */
    private static CubeListBuilder wing(int side, int u, float wide) {
        return CubeListBuilder.create().mirror(side > 0).texOffs(u, 16)
                .addBox(side > 0 ? 0.0F : -wide, -9.0F, 0.0F, wide, 24.0F, 0.0F, EnumSet.of(Direction.NORTH));
    }

    /** Thin, in all he wears and holds: every layer takes its parts' scale from these, and no other type shares them. */
    @Override
    protected void dress(NamedEspada npc, PlayerModel<ArrancarNpc> his) {
        for (ModelPart part : List.of(his.body, his.rightArm, his.leftArm, his.rightLeg, his.leftLeg)) {
            part.xScale = part.zScale = THIN;
        }
    }

    @Override
    protected ResourceLocation skin(NamedEspada npc, ResourceLocation own) {
        return npc.form() == NamedEspada.SECOND ? SEGUNDA_SKIN : own;
    }

    @Override
    protected ResourceLocation texture(NamedEspada npc) {
        return npc.form() == NamedEspada.SECOND ? SEGUNDA_LOOK : super.texture(npc);
    }

    /** Until he draws his sword his hand is empty. */
    @Override
    protected boolean holds(NamedEspada npc) {
        return super.holds(npc) && npc instanceof Ulquiorra his && his.hasDrawn();
    }

    /** Until he draws, his right hand is in his pocket but as it strikes; and his left points where he looks for his Cero. */
    @Override
    protected void pose(NamedEspada npc, PlayerModel<ArrancarNpc> his, float age) {
        if (!(npc instanceof Ulquiorra espada)) {
            return;
        }
        if (!espada.hasDrawn() && (his.attackTime <= 0.0F || npc.swingingArm != InteractionHand.MAIN_HAND)) {
            his.rightArm.setRotation(-POCKET_FORWARD, 0.0F, -POCKET_IN);
        }
        if (espada.winds() == Ulquiorra.HAND) {
            his.leftArm.zRot = RAISED_OUT;
        } else if (espada.winds() == Ulquiorra.FINGER) {
            his.leftArm.setRotation(his.head.xRot - Mth.HALF_PI, his.head.yRot, 0.0F);
        } else if (espada.winds() == Ulquiorra.LANCE) {
            his.rightArm.setRotation(-ALOFT, 0.0F, -APART);
            his.leftArm.setRotation(-ALOFT, 0.0F, APART);
        } else if (espada.winds() == Ulquiorra.MEND) {
            his.head.xRot = his.hat.xRot = BOWED;
            his.rightArm.setRotation(0.0F, 0.0F, APART);
            his.leftArm.setRotation(0.0F, 0.0F, -APART);
        } else if (espada.winds() == Ulquiorra.END) {
            // Along his gaze, its palm turned up as it goes: a quarter round the arm, so that his gaze's pitch is its yaw.
            float out = Mth.clamp(espada.ended(Mth.frac(age)) / REACHING, 0.0F, 1.0F);
            his.leftArm.setRotation(-Mth.HALF_PI * out, -his.head.xRot * out, Mth.HALF_PI * out * out);
        } else if (lift(npc) < 0.0F) {
            his.rightLeg.setRotation(-KNEE, 0.0F, 0.0F);
            his.leftLeg.setRotation(KNEE, 0.0F, 0.0F);
        } else if (espada.winds() == Ulquiorra.TAIL) {
            // His feet planted, though a blow would swing his legs: his tail lies close behind them.
            float still = 1.0F - drawn(espada, age);
            his.rightLeg.xRot *= still * still;
            his.leftLeg.xRot *= still * still;
        }
    }

    /** How far his tail is drawn back at this age of his: up over 5 ticks, and down over 2 once it has gone round. */
    private static float drawn(Ulquiorra his, float age) {
        float ticks = his.lashed(Mth.frac(age));
        return Mth.clamp(Math.min(ticks / 5.0F, (ROUND_OVER + 2.0F - ticks) / 2.0F), 0.0F, 1.0F);
    }

    /** Bends his tail as he is now, his legs already set: it keeps to the side of the leg that is forward. */
    private void trail(Ulquiorra his, float age) {
        float ticks = his.lashed(Mth.frac(age)), drawn = drawn(his, age),
                out = Mth.clamp(Math.min(ticks + 2.0F - TailGoal.BACK_TICKS, ROUND_OVER - ticks), 0.0F, 1.0F);
        ModelPart piece = tail;
        for (int i = 0; i < TRAIL.length; i++) {
            piece = piece.getChild(TAIL);
            float side = i == 0 ? Mth.sin(rightLeg.xRot * 1.4F) * STRIDE : Mth.sin(age * PACE - i * LAG) * SWAY * i;
            piece.xRot = Mth.lerp(out, Mth.lerp(drawn * drawn, TRAIL[i][0], TRAIL[i][1]), TRAIL[i][2]);
            piece.zRot = -Mth.lerp(out, Mth.lerp(drawn, side, TRAIL[i][3]), TRAIL[i][4]);
            piece.xScale = piece.zScale = i == 0 ? 1.0F : TAPER;
            piece.yScale = i == 1 ? 1.0F + LONGER * out : 1.0F;
        }
    }

    /** Spent, and down from his dive, he kneels: drawn as much lower as his legs, so turned, reach less far. */
    @Override
    protected float lift(NamedEspada npc) {
        return npc instanceof Ulquiorra his && his.winds() == Ulquiorra.SPENT && his.onGround() ? -KNEEL : 0.0F;
    }

    /** Anything worn on his head (a helmet or a skull given by command) hides all he has on it, as with Grimmjow's jaw. */
    @Override
    protected void wear(NamedEspada npc, float ageInTicks) {
        head.visible = npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        boolean last = npc.form() == NamedEspada.SECOND;
        sealed.forEach(part -> part.visible = !npc.isReleased());
        // The other release's parts are hidden first, as the two share some.
        (last ? released : segunda).forEach(part -> part.visible = false);
        (last ? segunda : released).forEach(part -> part.visible = npc.isReleased());
        head.getChild(HELMET).visible = !last;
        lance.copyFrom(rightArm);
        // Shut at rest and as he falls, beating as he rises, and open as he hangs and at the height of any blow.
        byte winds = npc instanceof Ulquiorra his ? his.winds() : Ulquiorra.NOTHING;
        float shut = winds == Ulquiorra.HANG ? 0.0F : winds == Ulquiorra.RISE ? 0.5F + 0.5F * Mth.cos(ageInTicks * BEAT)
                : 1.0F - Mth.sin(attackTime * Mth.PI), stir = Mth.sin(ageInTicks * PACE) * STIR;
        for (int side = -1; side <= 1; side += 2) {
            ModelPart wing = body.getChild(WING + side);
            wing.z = last ? BARE_ROOT : ROOT;
            wing.yRot = -side * (SWEEP * shut + stir);
            wing.getChild(JOINT).yRot = -side * (BEND * shut + stir);
        }
        if (last && npc instanceof Ulquiorra his) {
            trail(his, ageInTicks);
            spear.visible = winds == Ulquiorra.LANCE;
            segunda.subList(0, his.faded()).forEach(part -> part.visible = false);
            spear.yScale = Mth.clamp(his.gathered(Mth.frac(ageInTicks))
                    / BleachConfig.get(BleachConfig.ULQUIORRA_LANZA_WIND_UP_TICKS), SPARK, 1.0F);
        }
    }

    /** His lance or his spear, light seen through and as bright by night, over all the rest. */
    @Override
    protected void glaze(NamedEspada npc, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        for (ModelPart part : List.of(lance, spear)) {
            part.render(poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(texture(npc))),
                    LightTexture.FULL_BRIGHT, overlay);
        }
    }

    /** None sealed; released, each part of his form, and any of his other release's that is shown with it. */
    @Override
    protected int shown() {
        return (int) Stream.of(released, segunda).flatMap(List::stream).distinct().filter(part -> part.visible).count();
    }
}
