package io.github.masteryoga1.bleach.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.masteryoga1.bleach.emote.Emote;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Puts a player's pose or dance on the body it is drawn in, whichever that is, while it is drawn: the mixins on the player's renderer and model ask for it, and
 * the Menos bodies' own renderer and models. What is drawn on top of a body, clothes, armour, masks and wings, takes its stance from the body. A hand in front of
 * its player's own eyes is not touched.
 */
public final class EmotePose {
    /** The player that is being drawn and the stances it is in, each over the one before. */
    @Nullable
    private static LivingEntity drawn;
    private static List<ClientEmotes.Part> parts = List.of();
    /** The model that was posed for it, which all players of its kind share. */
    @Nullable
    private static PlayerModel<?> posed;
    /** What the page shows its own player do, whatever it does, or null. */
    @Nullable
    private static ClientEmotes.Part shown;

    private EmotePose() {
    }

    /** From now until {@link #end} this player is drawn. */
    public static void begin(AbstractClientPlayer player, float partialTick) {
        drawn = player;
        parts = shown != null ? List.of(shown) : player.isSpectator() || player.deathTime > 0 ? List.of() : ClientEmotes.parts(player, partialTick);
    }

    /** The next player is drawn with the same model: what the game itself never sets is put back where it was. */
    public static void end() {
        drawn = null;
        parts = List.of();
        if (posed != null) {
            rest(posed);
            posed = null;
        }
    }

    /** Puts back what the game never sets itself in a model that was posed. */
    static void rest(PlayerModel<?> model) {
        for (ModelPart part : new ModelPart[] {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, model.hat, model.jacket, model.rightSleeve, model.leftSleeve,
                model.rightPants, model.leftPants}) {
            PartPose first = part.getInitialPose();
            part.setPos(first.x, first.y, first.z);
            part.zRot = first.zRot;
        }
    }

    /** Lays what lies close over each limb as the limb is. */
    static void follow(PlayerModel<?> model) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }

    /** Draws something in which the player is seen doing this, at this beat of it. */
    static void show(Emote emote, float beat, Runnable drawing) {
        shown = new ClientEmotes.Part(EmoteMoves.at(emote, beat), 1.0F);
        try {
            drawing.run();
        } finally {
            shown = null;
        }
    }

    /** Moves the whole body, which is turned the way it faces already. */
    public static void place(LivingEntity entity, PoseStack stack) {
        if (entity == drawn) {
            parts.forEach(part -> part.stance().place(stack, part.share()));
        }
    }

    /** The same for a body in a robe to the ground, as a Gillian's. */
    static void placeGiant(LivingEntity entity, PoseStack stack) {
        of(entity).forEach(part -> part.stance().placeGiant(stack, part.share()));
    }

    /** The same for a body on four legs, as an Adjuchas's. */
    static void placeBeast(LivingEntity entity, PoseStack stack) {
        of(entity).forEach(part -> part.stance().placeBeast(stack, part.share()));
    }

    /** Turns the parts of a player's own body, and what lies close over each. */
    public static void pose(PlayerModel<?> model, LivingEntity entity, float look, float pitch) {
        if (entity != drawn || parts.isEmpty()) {
            return;
        }
        posed = model;
        parts.forEach(part -> part.stance().pose(model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, look * Mth.DEG_TO_RAD, pitch * Mth.DEG_TO_RAD, part.share()));
        follow(model);
    }

    /** The stances of this body, for a model that is not built like a player's. */
    static List<ClientEmotes.Part> of(LivingEntity entity) {
        return entity == drawn ? parts : List.of();
    }
}
