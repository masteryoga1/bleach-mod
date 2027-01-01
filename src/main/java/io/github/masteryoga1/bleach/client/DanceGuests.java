package io.github.masteryoga1.bleach.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.SpiritPet;
import io.github.masteryoga1.bleach.entity.StallKeeper;
import io.github.masteryoga1.bleach.entity.TownFolk;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Those about a dancer who cannot keep still: the people of Karakura Town dance the same as the nearest player who dances by them and whom they can see, and little
 * spirits hop, sway and turn to the beat. It is all in how this client draws them, while they stand in one place.
 */
final class DanceGuests {
    /** How near a dancer has to be, in blocks, and how long it takes one to begin and to end, in ticks. */
    private static final double NEAR = 7.0;
    private static final float FADE = 8.0F, TURN = 2.0F * Emote.BEAT;
    /** One that goes faster than this is on its way somewhere. */
    private static final float STILL = 0.06F;

    /** What one of them does, and how much of the way it is into it, before this tick and now. */
    private static final class Guest {
        private Emote does;
        private float share, before;
        /** How far a little spirit is round in its turn, before this tick and now: once begun it goes all the way, or it would jump. */
        private float turn, turnBefore;

        private float share(float partialTick) {
            float way = Mth.lerp(partialTick, before, share);
            return way * way * (3.0F - 2.0F * way);
        }
    }

    private static final Map<Entity, Guest> GUESTS = new MapMaker().weakKeys().makeMap();
    private static boolean festival;

    private DanceGuests() {
    }

    static void tick(ClientLevel level, List<AbstractClientPlayer> dancers, boolean looksAbout) {
        if (looksAbout && !dancers.isEmpty()) {
            // The client is not told of a festival, but only then there are stalls.
            festival = StreamSupport.stream(level.entitiesForRendering().spliterator(), false).anyMatch(each -> each instanceof StallKeeper);
            for (AbstractClientPlayer dancer : dancers) {
                level.getEntities(dancer, dancer.getBoundingBox().inflate(NEAR), each -> each instanceof TownLook.Wearer || each instanceof SpiritPet).forEach(each -> GUESTS.computeIfAbsent(each, key -> new Guest()));
            }
        }
        // The last two beats of each round are for a turn.
        float last = ClientEmotes.beat(0.0F) - (Emote.ROUND - 2.0F);
        boolean turns = last >= 0.0F && last < 0.5F;
        GUESTS.forEach((each, guest) -> {
            AbstractClientPlayer dancer = stands(each) ? dancers.stream().filter(one -> one.distanceToSqr(each) <= NEAR * NEAR && sees(each, one)).min(Comparator.comparingDouble(each::distanceToSqr)).orElse(null) : null;
            Emote wants = dancer == null ? null : ClientEmotes.of(dancer);
            guest.before = guest.share;
            if (guest.share <= 0.0F) {
                guest.does = wants;
            }
            // From one dance to another it stands for a moment.
            guest.share = Mth.clamp(guest.share + (wants != null && wants == guest.does ? 1.0F : -1.0F) / FADE, 0.0F, 1.0F);
            guest.turnBefore = guest.turn;
            if (guest.turn >= 1.0F) {
                guest.turn = guest.turnBefore = 0.0F;
            } else if (guest.turn > 0.0F || turns && guest.share >= 1.0F && each instanceof SpiritPet) {
                guest.turn = Math.min(1.0F, guest.turn + 1.0F / TURN);
            }
        });
        GUESTS.entrySet().removeIf(each -> each.getKey().isRemoved() || each.getValue().does == null && each.getValue().turn <= 0.0F);
    }

    private static boolean stands(Entity one) {
        // The server knows which of the passers-by have stopped for it, and not to talk.
        // Nor does he who has a line out.
        return one instanceof Citizen citizen && !citizen.dances() || one instanceof TownLook.Wearer wearer && wearer.look().stance() == TownLook.Stance.FISHES ? false : one instanceof SpiritPet pet ? !pet.isAsleep() && pet.walk.speed() < STILL
                : one instanceof LivingEntity body && body.isAlive() && !body.isSleeping() && !body.isPassenger() && body.hurtTime == 0 && body.walkAnimation.speed() < STILL;
    }

    /** Most of the living see no soul that is out of its body, but at the festival. For a passer-by the server has made sure. */
    private static boolean sees(Entity one, AbstractClientPlayer dancer) {
        return !ClientSouls.appearance(dancer).isSpirit() || festival || one instanceof Citizen || one instanceof SpiritPet || one.getType().is(SoulLogic.SPIRITS) || one instanceof TownFolk folk && folk.person().seesSpirits();
    }

    @Nullable
    private static ClientEmotes.Part part(Entity one, float partialTick) {
        Guest guest = GUESTS.get(one);
        return guest == null || guest.does == null ? null : new ClientEmotes.Part(EmoteMoves.at(guest.does, ClientEmotes.beat(partialTick)), guest.share(partialTick));
    }

    /** Moves the whole of one of the town, which is turned the way it faces already. */
    static void place(LivingEntity one, PoseStack stack, float partialTick) {
        ClientEmotes.Part part = part(one, partialTick);
        if (part != null) {
            part.stance().place(stack, part.share());
        }
    }

    /** Turns its limbs; returns whether it did. */
    static boolean pose(PlayerModel<?> model, LivingEntity one, float partialTick) {
        ClientEmotes.Part part = part(one, partialTick);
        if (part != null) {
            part.stance().pose(model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, 0.0F, 0.0F, part.share());
        }
        return part != null;
    }

    /** Has a little spirit hop on every beat and sway on every other, and turn right round at the end of each round. It is turned the way it faces already. */
    static void sway(SpiritPet pet, PoseStack stack, float partialTick) {
        Guest guest = GUESTS.get(pet);
        if (guest == null) {
            return;
        }
        float share = guest.share(partialTick), beat = ClientEmotes.beat(partialTick), turn = Mth.lerp(partialTick, guest.turnBefore, guest.turn);
        stack.translate(0.0F, 0.22F * share * Mth.sin(Mth.PI * (beat % 1.0F)), 0.0F);
        stack.mulPose(Axis.YP.rotation(share * 0.35F * Mth.sin(Mth.HALF_PI * beat) + Mth.TWO_PI * turn * turn * (3.0F - 2.0F * turn)));
        stack.mulPose(Axis.ZP.rotation(share * 0.2F * Mth.sin(Mth.PI * beat)));
    }

    static void clear() {
        GUESTS.clear();
        festival = false;
    }
}
