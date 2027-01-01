package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a body on two legs holds itself: the turn of its trunk, head and limbs, and where all of it is. The trunk bends at the hips, and the arms and the
 * head go with it, so they are turned as seen from the trunk. The feet are always on the ground, however the legs are bent. Turns are in radians: a limb's
 * first is how far it is raised ahead (an arm of half a turn points at the sky), then how far it is turned across the body, and last how far it swings out to
 * its own side, both the same for right and left. An arm that points at the sky swings the other way: with less than nothing it goes out. Ways are in a model's
 * pixels, 16 to a block.
 */
final class Stance {
    /** How high the hips and how low the soles are in a model, from its neck down, and half the thickness of a leg. */
    private static final float HIPS = 12.0F, SOLES = 24.0F, HALF_LEG = 2.0F;
    /** A model's pixel in blocks, as a player's body is drawn. */
    private static final float PIXEL = 0.9375F / 16.0F;
    /** How far behind its middle a beast's hind feet are, in blocks. */
    private static final float HIND = 0.9F;

    /** Turns about the axes of the model: x is up or down, y to the side, z a roll. */
    private final Vector3f trunk = new Vector3f(), head = new Vector3f(), rightArm = new Vector3f(), leftArm = new Vector3f(), rightLeg = new Vector3f(), leftLeg = new Vector3f();
    /** How far the whole body is off its place: up, to its left and ahead. */
    private float up, left, ahead;
    /** How far the whole body is turned about, leant forward and tipped to its left, over its feet. */
    private float spin, lean, tip;
    /** How much of where its player looks the head goes along with. */
    private float looks;

    // ---- Told by a pose or a dance ----

    /** The trunk: how far it is bent forward, turned to its left and tipped to its left. */
    Stance trunk(float bent, float turned, float tipped) {
        trunk.set(bent, -turned, tipped);
        return this;
    }

    /** The head, as seen from the trunk: how far it nods, is turned to its left and tipped to its left. */
    Stance head(float nods, float turned, float tipped) {
        head.set(nods, -turned, tipped);
        return this;
    }

    Stance right(float raised, float in, float out) {
        rightArm.set(-raised, -in, out);
        return this;
    }

    Stance left(float raised, float in, float out) {
        leftArm.set(-raised, in, -out);
        return this;
    }

    Stance arms(float raised, float in, float out) {
        return right(raised, in, out).left(raised, in, out);
    }

    Stance rightLeg(float raised, float in, float out) {
        rightLeg.set(-raised, -in, out);
        return this;
    }

    Stance leftLeg(float raised, float in, float out) {
        leftLeg.set(-raised, in, -out);
        return this;
    }

    Stance legs(float raised, float in, float out) {
        return rightLeg(raised, in, out).leftLeg(raised, in, out);
    }

    /** All of it off its place: up from the ground, to its left and ahead. */
    Stance off(float up, float left, float ahead) {
        this.up = up;
        this.left = left;
        this.ahead = ahead;
        return this;
    }

    Stance spin(float turn) {
        spin = turn;
        return this;
    }

    /** All of it stiffly leant forward and tipped to its left, over its feet. */
    Stance whole(float leant, float tipped) {
        lean = leant;
        tip = tipped;
        return this;
    }

    Stance looks(float share) {
        looks = share;
        return this;
    }

    // ---- Put on a body ----

    private static Quaternionf turn(Vector3f by) {
        return new Quaternionf().rotationZYX(by.z, by.y, by.x);
    }

    /** How far down the legs reach past the hips, or up, where they are raised as in a seat: what is lowest of them stands on the ground. */
    private float reach() {
        float low = 0.0F;
        for (Vector3f leg : new Vector3f[] {rightLeg, leftLeg}) {
            Quaternionf turn = turn(leg);
            for (int corner = 0; corner < 8; corner++) {
                low = Math.max(low, new Vector3f((corner & 1) == 0 ? -HALF_LEG : HALF_LEG, (corner & 2) == 0 ? 0.0F : SOLES - HIPS, (corner & 4) == 0 ? -HALF_LEG : HALF_LEG).rotate(turn).y);
            }
        }
        return low;
    }

    /** Moves and turns all of a body that stands on the ground here and is turned the way it faces already, by this share of the way. */
    void place(PoseStack stack, float share) {
        place(stack, share, lean, tip, spin);
    }

    private void place(PoseStack stack, float share, float lean, float tip, float spin) {
        // Straight legs reach a little further at their corners as they swing: that lifts nobody.
        float lift = up + Math.min(0.0F, reach() - (SOLES - HIPS));
        stack.translate(-left * PIXEL * share, lift * PIXEL * share, -ahead * PIXEL * share);
        stack.mulPose(Axis.YP.rotation(spin * share));
        stack.mulPose(Axis.XP.rotation(-lean * share));
        stack.mulPose(Axis.ZP.rotation(tip * share));
    }

    /** Turns the parts of a player's body, or one built like it, this share of the way from how they are. */
    void pose(ModelPart trunk, ModelPart head, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg, float look, float pitch, float share) {
        Quaternionf bend = turn(this.trunk);
        Vector3f neck = new Vector3f(0.0F, -HIPS, 0.0F).rotate(bend).add(0.0F, HIPS, 0.0F);
        part(trunk, neck, bend, share);
        part(head, joint(head, neck, bend), new Quaternionf(bend).mul(turn(new Vector3f(this.head).add(pitch * looks, look * looks, 0.0F))), share);
        part(rightArm, joint(rightArm, neck, bend), new Quaternionf(bend).mul(turn(this.rightArm)), share);
        part(leftArm, joint(leftArm, neck, bend), new Quaternionf(bend).mul(turn(this.leftArm)), share);
        part(rightLeg, at(rightLeg), turn(this.rightLeg), share);
        part(leftLeg, at(leftLeg), turn(this.leftLeg), share);
    }

    private static Vector3f at(ModelPart part) {
        PartPose first = part.getInitialPose();
        return new Vector3f(first.x, first.y, first.z);
    }

    /** Where a part that hangs on the trunk is, now that the trunk is bent. */
    private static Vector3f joint(ModelPart part, Vector3f neck, Quaternionf bend) {
        return at(part).rotate(bend).add(neck);
    }

    private static void part(ModelPart part, Vector3f at, Quaternionf to, float share) {
        part.x = Mth.lerp(share, part.x, at.x);
        part.y = Mth.lerp(share, part.y, at.y);
        part.z = Mth.lerp(share, part.z, at.z);
        Vector3f turned = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).slerp(to, share).getEulerAnglesZYX(new Vector3f());
        part.setRotation(turned.x, turned.y, turned.z);
    }

    // ---- On a giant in a robe: its arms and head do as told, its feet step under the hem, and where a trunk would bend all of it leans ----

    void placeGiant(PoseStack stack, float share) {
        // Its robe goes into the ground a little as it sits or kneels.
        place(stack, share, lean + 0.5F * trunk.x, tip + trunk.z, spin - 0.7F * trunk.y);
    }

    void poseGiant(ModelPart head, ModelPart rightArm, ModelPart leftArm, ModelPart rightFoot, ModelPart leftFoot, float share) {
        part(head, at(head), turn(new Vector3f(Mth.clamp(this.head.x, -0.4F, 0.4F), this.head.y, this.head.z * 0.7F)), share);
        part(rightArm, at(rightArm), turn(this.rightArm), share);
        part(leftArm, at(leftArm), turn(this.leftArm), share);
        foot(rightFoot, rightLeg, share);
        foot(leftFoot, leftLeg, share);
    }

    /** A foot is where the sole of such a leg would be. */
    private static void foot(ModelPart foot, Vector3f leg, float share) {
        Vector3f sole = new Vector3f(0.0F, SOLES - HIPS, 0.0F).rotate(turn(leg));
        part(foot, at(foot).add(0.5F * sole.x, Math.min(0.0F, 0.3F * (sole.y - SOLES + HIPS)), 0.6F * sole.z), new Quaternionf(), share);
    }

    // ---- On a beast: its forelegs are its arms. It rears up where those go high, and sits where its hind legs lie ----

    /** How high its arms are: 0 as they hang, and 1 with both at the sky. */
    private float reared() {
        return Mth.clamp((-rightArm.x - leftArm.x) / 2.0F / 2.6F, 0.0F, 1.0F);
    }

    void placeBeast(PoseStack stack, float share) {
        boolean lies = lean < -1.0F;
        float sits = Mth.clamp(-(rightLeg.x + leftLeg.x) / 2.0F / 1.45F, 0.0F, 1.0F), back = lies ? 0.0F : 0.75F * reared() + 0.35F * sits;
        stack.translate(-left * PIXEL * share, up * PIXEL * share, -(lies ? 0.0F : ahead) * PIXEL * share);
        stack.mulPose(Axis.YP.rotation((spin - 0.5F * trunk.y) * share));
        // Over its hind feet.
        stack.translate(0.0F, 0.0F, HIND * share);
        stack.mulPose(Axis.XP.rotation(back * share));
        stack.mulPose(Axis.ZP.rotation((lies ? -1.35F : tip + 0.7F * trunk.z) * share));
        stack.translate(0.0F, 0.0F, -HIND * share);
    }

    void poseBeast(ModelPart head, ModelPart rightFore, ModelPart leftFore, ModelPart rightHind, ModelPart leftHind, ModelPart tail, float share) {
        float back = 0.75F * reared();
        part(head, at(head), turn(new Vector3f(this.head.x + 0.6F * back, this.head.y + 0.5F * trunk.y, this.head.z)), share);
        part(rightFore, at(rightFore), turn(new Vector3f(0.55F * rightArm.x, 0.5F * rightArm.y, 0.35F * Mth.clamp(rightArm.z, -0.5F, 1.2F))), share);
        part(leftFore, at(leftFore), turn(new Vector3f(0.55F * leftArm.x, 0.5F * leftArm.y, 0.35F * Mth.clamp(leftArm.z, -1.2F, 0.5F))), share);
        // Its hind feet stay on the ground as it rears.
        part(rightHind, at(rightHind), turn(new Vector3f(0.7F * rightLeg.x - back, rightLeg.y, 0.6F * rightLeg.z)), share);
        part(leftHind, at(leftHind), turn(new Vector3f(0.7F * leftLeg.x - back, leftLeg.y, 0.6F * leftLeg.z)), share);
        // It wags with its whole heart.
        tail.yRot += share * (0.9F * trunk.z * 3.0F + 0.5F * (rightLeg.x - leftLeg.x));
    }
}
