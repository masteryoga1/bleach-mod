package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.VisoredMember;
import io.github.masteryoga1.bleach.entity.VisoredMember.Person;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A Visored's fight with one of the eight, on the training ground under their warehouse ({@link GameStage#VISORED}), as they had
 * Ichigo fight them there. It is a {@link Bout}, by the rules of the world the stages lie in ({@link XcutionGame}): nobody dies
 * of it, and it goes back to where it was after. The first win over each brings growth, and the trick that one has to its mask
 * ({@link MaskLesson}). Shinji, who leads them, fights only
 * with one that has beaten the other seven.
 */
public final class VisoredGame {
    /** What the keys of all that is said there begin with. */
    public static final String WORDS = "message.bleach.spar.";
    /** How many there are besides Shinji. */
    public static final int SEVEN = Person.values().length - 1;

    private VisoredGame() {
    }

    // ---- Whom it has beaten ----

    public static boolean hasBeaten(SoulData soul, Person person) {
        return (VisoredLogic.record(soul).beaten() & 1 << person.ordinal()) != 0;
    }

    public static void setBeaten(SoulData soul, Person person, boolean now) {
        ShinigamiProgress.Visored record = VisoredLogic.record(soul);
        int bit = 1 << person.ordinal();
        VisoredLogic.setRecord(soul, record.withBeaten(now ? record.beaten() | bit : record.beaten() & ~bit));
    }

    /** How many of the seven it has beaten. */
    public static int ofTheSeven(SoulData soul) {
        return (int) Arrays.stream(Person.values()).filter(person -> !person.leads() && hasBeaten(soul, person)).count();
    }

    // ---- The fight ----

    /** What this soul has yet to do before this one will fight it, as the key of the words for it ends, or null. */
    @Nullable
    public static String lacks(SoulData soul, Person person) {
        return person.leads() && ofTheSeven(soul) < SEVEN ? "seven" : null;
    }

    /** Takes this soul down to the stage to fight this one, or says why not, as {@link XcutionGame#play} does. */
    public static Bout.Start spar(ServerPlayer soul, Person person, long now) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        if (level == null || soul.level() == level) {
            return Bout.Start.NO_GROUND;
        }
        VisoredMember foe = new VisoredMember(ModEntities.VISORED.get(), level);
        foe.setPerson(person);
        foe.playOn(GameStage.VISORED);
        return XcutionGame.enter(soul, GameStage.VISORED, level, foe, now);
    }

    /** A fight has ended so: what is read over the stage, and what the soul has of a first win. */
    public static void over(VisoredMember foe, Player soul, SoulData data, Bout.End how) {
        soul.removeEffect(ModEffects.INVERTED);
        boolean won = how == Bout.End.WON;
        if (soul instanceof ServerPlayer player) {
            XcutionGame.sendHome(player);
            if (!how.brokenOff()) {
                XcutionGame.title(player, Component.translatable(WORDS + (won ? "won" : "lost")).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.translatable(WORDS + (won ? "won.under" : "lost.under"), foe.getDisplayName()));
                says(foe, player, "message.bleach.visored." + foe.person().key() + (won ? ".won" : ".held"));
            } else if (how == Bout.End.TAKEN_OVER) {
                says(foe, player, WORDS + "taken_over");
            }
        }
        if (won) {
            won(foe.person(), soul, data);
            Missions.deed(soul, Mission.Deed.SPAR);
        }
    }

    private static void says(VisoredMember foe, Player to, String line) {
        to.sendSystemMessage(Component.translatable("chat.type.text", foe.getDisplayName(), Component.translatable(line)));
    }

    private static void won(Person person, Player soul, SoulData data) {
        if (hasBeaten(data, person)) {
            return;
        }
        setBeaten(data, person, true);
        float before = data.maxReiryoku();
        SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.VISORED_SPAR_VICTORY_SHARE));
        soul.sendSystemMessage(Component.translatable(WORDS + "grown", Math.max(1, Math.round(data.maxReiryoku() - before))).withStyle(ChatFormatting.GOLD));
        soul.sendSystemMessage(Component.translatable(WORDS + "learned", MaskLesson.of(person).does()).withStyle(ChatFormatting.AQUA));
        if (soul instanceof ServerPlayer player) {
            BleachNetwork.syncSoul(player, data);
            BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.VISORED_SPAR);
            if (ofTheSeven(data) == SEVEN) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.VISORED_SEVEN);
            }
            if (person.leads()) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.VISORED_SHINJI);
            }
        }
    }
}
