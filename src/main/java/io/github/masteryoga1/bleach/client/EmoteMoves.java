package io.github.masteryoga1.bleach.client;

import io.github.masteryoga1.bleach.emote.Emote;
import net.minecraft.util.Mth;

/**
 * What a body does in each pose and dance ({@link Emote}), as a {@link Stance} for every moment of it. A pose is held, with a little life in it; a dance goes
 * round in {@link Emote#ROUND} beats at most, so that it goes on without a break and all who dance it do the same at once.
 */
final class EmoteMoves {
    private static final float HALF_TURN = Mth.PI;
    /** How much of a beat a body takes to get from one held move to the next, and how little one of iron takes. */
    private static final float SOFT = 0.6F, HARD = 0.22F;

    private EmoteMoves() {
    }

    /** How a body is at this beat of it, counted from when it struck the pose, or for a dance from the start of all time. */
    static Stance at(Emote emote, float beat) {
        Stance body = new Stance();
        // Breath.
        float air = wave(beat, 6.0F) * 0.03F;
        switch (emote) {
            case READY -> body.trunk(0.12F + air, 0.4F, 0.0F).head(-0.05F, -0.4F, 0.0F).right(1.2F + air, 0.15F, 0.0F).left(1.25F + air, 0.75F, 0.0F)
                    .rightLeg(0.5F, 0.0F, 0.08F).leftLeg(-0.55F, -0.3F, 0.1F).looks(0.6F);
            case POWER_UP -> body.trunk(air, 0.3F, 0.0F).head(0.1F, -0.3F, 0.0F).right(1.57F, -0.3F, 0.0F).left(1.35F + air, 0.95F, 0.0F).legs(0.0F, 0.0F, 0.34F).looks(0.5F);
            case COOL -> body.trunk(-0.06F + air, 0.0F, 0.0F).head(0.22F, 0.0F, 0.06F).right(0.95F, 0.8F, 0.0F).left(1.1F, 0.85F, 0.0F).legs(0.0F, 0.0F, 0.14F).looks(0.6F);
            case POINT -> body.trunk(0.05F, 0.45F, 0.0F).head(0.0F, -0.45F, 0.0F).right(1.6F + air, -0.35F, 0.0F).left(-0.35F, 0.0F, 0.55F).rightLeg(0.3F, 0.0F, 0.1F).leftLeg(-0.35F, 0.0F, 0.1F).looks(0.5F);
            case VICTORY -> body.trunk(-0.08F, 0.0F, 0.06F).head(-0.35F, 0.0F, 0.0F).right(3.0F + air * 2.0F, 0.0F, -0.12F).left(-0.3F, 0.0F, 0.55F).legs(0.0F, 0.0F, 0.2F).off(hop(beat * 0.5F) * 0.6F, 0.0F, 0.0F).looks(0.3F);
            case ARCHER -> body.trunk(0.0F, -0.8F, 0.0F).head(0.0F, 0.8F, 0.0F).left(1.57F + air, -0.8F, 0.0F).right(1.5F, 0.95F, 0.0F).leftLeg(0.4F, 0.0F, 0.05F).rightLeg(-0.4F, -0.5F, 0.05F).looks(0.5F);
            case MASK -> body.trunk(0.28F + air, 0.0F, 0.0F).head(0.3F, 0.0F, -0.08F).right(1.95F, 0.55F, 0.0F).left(-0.55F, 0.0F, 0.6F + air).legs(0.0F, 0.0F, 0.3F).looks(0.2F);
            case KNEEL -> body.trunk(0.5F + air, 0.0F, 0.0F).head(0.05F, 0.0F, 0.0F).right(0.45F, 0.0F, 0.12F).left(0.95F, 0.3F, 0.0F).leftLeg(1.25F, 0.0F, 0.1F).rightLeg(-1.4F, 0.0F, 0.05F).looks(0.3F);
            case THINK -> body.trunk(0.06F + air, 0.0F, 0.0F).head(0.18F, 0.0F, 0.0F).arms(0.75F, 0.3F, 0.05F).legs(1.45F, 0.42F, 0.0F).looks(0.3F);
            case FLOAT -> body.trunk(-0.05F, 0.0F, 0.0F).head(0.2F, 0.0F, 0.0F).arms(0.3F, 0.0F, 0.7F + air * 2.0F).rightLeg(-0.12F + air, 0.0F, 0.05F).leftLeg(0.3F + air, 0.0F, 0.04F)
                    .off(6.0F + 1.2F * wave(beat, 6.0F), 0.0F, 0.0F).looks(0.5F);
            case NAP -> body.head(0.3F, 0.0F, 0.12F).right(2.85F, 0.35F, 0.25F).left(0.4F + air, 0.75F, 0.0F).rightLeg(0.05F, 0.0F, 0.08F).leftLeg(0.22F, 0.25F, 0.0F).whole(-HALF_TURN / 2.0F, 0.0F).off(3.0F, 0.0F, 15.0F);
            case HELLO -> body.trunk(0.0F, 0.0F, 0.05F).head(-0.05F, 0.0F, 0.14F).right(2.75F, 0.0F, -0.3F + 0.32F * wave(beat, 1.0F)).left(0.1F, 0.0F, 0.1F).off(hop(beat * 0.5F) * 0.5F, 0.0F, 0.0F).looks(0.6F);

            // Two steps to one side and two back.
            case SHUFFLE -> {
                float way = wave(beat, 4.0F);
                body.trunk(0.08F, 0.35F * way, 0.12F * way).head(0.12F * hop(beat), 0.0F, -0.16F * way).right(0.45F + 0.9F * way, 0.2F, 0.2F).left(0.45F - 0.9F * way, 0.2F, 0.2F)
                        .legs(0.0F, 0.0F, 0.32F * hop(beat)).off(1.2F * hop(beat), 5.0F * way, 0.0F);
            }
            // One leg high, and down with it, then the other, claws up.
            case STOMP -> {
                float right = Math.max(0.0F, wave(beat, 4.0F)), left = Math.max(0.0F, -wave(beat, 4.0F));
                body.trunk(0.22F - 0.12F * (right + left), 0.0F, 0.0F).head(-0.1F, 0.0F, 0.2F * (left - right)).right(1.75F + 0.5F * left, -0.25F, 0.15F).left(1.75F + 0.5F * right, -0.25F, 0.15F)
                        .rightLeg(0.9F * right, -0.5F, 0.36F).leftLeg(0.9F * left, -0.5F, 0.36F).whole(0.0F, 0.2F * (right - left));
            }
            // Wings, a peck on every beat, and small steps.
            case CHICKEN -> {
                float step = wave(beat, 2.0F), peck = Math.max(0.0F, wave(beat, 1.0F));
                body.trunk(0.45F, 0.0F, 0.0F).head(-0.35F + 0.6F * peck, 0.0F, 0.0F).arms(-0.35F, 0.0F, 0.35F + 0.75F * hop(beat * 2.0F)).rightLeg(0.5F * step, -0.2F, 0.12F).leftLeg(-0.5F * step, -0.2F, 0.12F)
                        .off(0.8F * hop(beat * 2.0F), 0.0F, 1.5F * peck).spin(0.7F * wave(beat, 8.0F));
            }
            // From one stiff move to the next on every beat.
            case ROBOT -> body.trunk(0.0F, held(beat, HARD, 0.5F, 0.5F, -0.5F, -0.5F, 0.0F, 0.0F, 0.0F, 0.0F), 0.0F)
                    .head(held(beat, HARD, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F, -0.2F, 0.35F, 0.0F), held(beat, HARD, -0.6F, 0.6F, 0.6F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F), 0.0F)
                    .right(held(beat, HARD, 1.57F, 1.57F, 0.0F, 0.0F, 1.57F, 3.1F, 1.57F, 0.0F), 0.0F, held(beat, HARD, 0.0F, 0.0F, 0.0F, 0.3F, 0.0F, 0.0F, 0.0F, 0.3F))
                    .left(held(beat, HARD, 0.0F, 0.0F, 1.57F, 1.57F, 1.57F, 0.0F, 1.57F, 0.0F), 0.0F, held(beat, HARD, 0.0F, 0.3F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3F))
                    .rightLeg(held(beat, HARD, 0.4F, 0.0F, 0.0F, 0.0F, 0.4F, 0.0F, 0.0F, 0.0F), 0.0F, 0.03F).leftLeg(held(beat, HARD, 0.0F, 0.0F, 0.4F, 0.0F, 0.0F, 0.0F, 0.4F, 0.0F), 0.0F, 0.03F);
            // Three times round like a top, and there!
            case SPIN -> {
                float round = Math.min(1.0F, along(beat, 8.0F) / 6.0F), turn = round * round * (3.0F - 2.0F * round), still = held(beat, SOFT, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
                body.spin(6.0F * HALF_TURN * turn).arms(2.6F * still, 0.0F, Mth.lerp(still, 1.45F, -0.45F)).head(-0.3F * still, 0.0F, 0.0F).rightLeg(0.55F * (1.0F - still), 0.3F * (1.0F - still), 0.2F * still)
                        .leftLeg(0.0F, 0.0F, 0.2F * still).off(1.5F * hop(beat) * (1.0F - still), 0.0F, 0.0F);
            }
            // As they dance round the lanterns in summer: both arms to one side, to the other, out ahead, and two claps.
            case LANTERNS -> {
                float way = held(beat, SOFT, -1.0F, -1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F), high = held(beat, SOFT, 2.35F, 2.15F, 2.35F, 2.15F, 0.9F, 1.3F, 1.45F, 1.45F),
                        clap = held(beat, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.45F, -0.3F, 0.42F, 0.0F) + (along(beat, 8.0F) >= 7.0F ? 0.42F * hop(beat) : 0.0F), step = wave(beat, 2.0F);
                body.trunk(0.04F, 0.4F * way, 0.08F * way).head(-0.1F, 0.15F * way, 0.1F * way).right(high, 0.55F * way + clap, 0.0F).left(high, -0.55F * way + clap, 0.0F)
                        .rightLeg(0.3F * step, 0.0F, 0.06F).leftLeg(-0.3F * step, 0.0F, 0.06F).off(0.6F * hop(beat), 2.5F * way, 0.0F);
            }
            // Arms and legs out, and in again.
            case STARS -> {
                float open = 0.5F - 0.5F * Mth.cos(HALF_TURN * beat);
                body.arms(0.0F, 0.0F, 0.12F + 2.55F * open).legs(0.0F, 0.0F, 0.5F * open).head(-0.15F * open, 0.0F, 0.0F).off(4.5F * hop(beat), 0.0F, 0.0F);
            }
            // As a plush lion does when nobody looks.
            case WIGGLE -> {
                float way = wave(beat, 1.0F), slow = wave(beat, 2.0F);
                body.trunk(0.0F, 0.4F * slow, 0.16F * way).head(0.0F, 0.0F, -0.25F * way).right(2.85F, 0.0F, -0.25F + 0.35F * slow).left(2.85F, 0.0F, -0.25F - 0.35F * slow)
                        .rightLeg(0.3F * slow, 0.0F, 0.14F).leftLeg(-0.3F * slow, 0.0F, 0.14F).off(0.8F * hop(beat * 2.0F), -2.0F * way, 0.0F);
            }
            // A wave goes in at one hand, over the shoulders and out at the other.
            case OCEAN -> body.trunk(0.0F, 0.0F, 0.16F * wave(beat - 1.0F, 4.0F)).head(0.0F, 0.0F, 0.2F * wave(beat - 1.4F, 4.0F)).right(0.0F, 0.0F, 1.5F + 0.55F * wave(beat, 4.0F)).left(0.0F, 0.0F, 1.5F + 0.55F * wave(beat - 2.2F, 4.0F))
                    .rightLeg(0.0F, 0.0F, 0.12F + 0.1F * wave(beat, 4.0F)).leftLeg(0.0F, 0.0F, 0.12F - 0.1F * wave(beat, 4.0F)).off(0.5F * hop(beat), 2.5F * wave(beat - 1.0F, 4.0F), 0.0F);
            // A finger at the sky and at the floor, with the one hand and then with the other.
            case DISCO -> {
                float high = held(beat, 0.45F, 1.0F, 0.0F, 1.0F, 0.0F), other = held(beat, SOFT, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F), side = 1.0F - 2.0F * other, sway = 2.0F * high - 1.0F;
                float up = Mth.lerp(high, 0.55F, 2.6F), in = Mth.lerp(high, 0.75F, 0.0F), out = Mth.lerp(high, 0.0F, -0.65F);
                body.trunk(0.0F, 0.25F * sway * side, -0.12F * sway * side).head(-0.25F * high, -0.3F * sway * side, 0.0F)
                        .right(Mth.lerp(other, up, -0.3F), Mth.lerp(other, in, 0.0F), Mth.lerp(other, out, 0.55F)).left(Mth.lerp(other, -0.3F, up), Mth.lerp(other, 0.0F, in), Mth.lerp(other, 0.55F, out))
                        .rightLeg(0.0F, -0.2F, 0.2F + 0.1F * sway * side).leftLeg(0.0F, -0.2F, 0.2F - 0.1F * sway * side).off(0.8F * hop(beat), -2.0F * sway * side, 0.0F);
            }
            // Arms folded, and a leg up on every beat.
            case KICKS -> {
                float kick = hop(beat), right = along(beat, 2.0F) < 1.0F ? kick : 0.0F, left = kick - right;
                body.trunk(-0.12F * kick, 0.0F, 0.0F).head(0.05F, 0.0F, 0.12F * (left - right)).right(1.3F, 0.75F, 0.0F).left(1.42F, 0.8F, 0.0F).rightLeg(1.45F * right, 0.0F, 0.05F).leftLeg(1.45F * left, 0.0F, 0.05F)
                        .off(2.5F * kick, 0.0F, 0.0F);
            }
            // One hand up the neck of it, the other over the strings, and the hair flies.
            case GUITAR -> {
                float jump = along(beat, 8.0F) >= 7.0F ? hop(beat) : 0.0F;
                body.trunk(-0.1F + 0.15F * hop(beat), 0.2F, 0.08F * wave(beat, 2.0F)).head(0.15F + 0.5F * wave(beat, 1.0F), 0.0F, 0.0F).right(0.75F + 0.3F * wave(beat, 0.5F), 0.7F, 0.0F)
                        .left(1.25F, -0.45F, 0.15F + 0.1F * wave(beat, 2.0F)).legs(0.9F * jump, 0.0F, 0.34F).off(7.0F * jump, 0.0F, 0.0F);
            }
        }
        return body;
    }

    /** How far it is round so many beats, in beats. */
    private static float along(float beat, float beats) {
        return Mth.positiveModulo(beat, beats);
    }

    /** From 0 up to 1, down to -1 and back, once in so many beats. */
    private static float wave(float beat, float beats) {
        return Mth.sin(2.0F * HALF_TURN * along(beat, beats) / beats);
    }

    /** From 0 up to 1 and back, once in a beat. */
    private static float hop(float beat) {
        return Mth.sin(HALF_TURN * along(beat, 1.0F));
    }

    /** One of these for each beat in turn, held; it takes this much of the beat to come there from the one before. */
    private static float held(float beat, float taken, float... each) {
        float at = along(beat, each.length);
        int now = Math.min((int) at, each.length - 1);
        float share = Math.min(1.0F, (at - now) / taken);
        return Mth.lerp(share * share * (3.0F - 2.0F * share), each[Math.floorMod(now - 1, each.length)], each[now]);
    }
}
