package io.github.masteryoga1.bleach.soul;

import io.github.masteryoga1.bleach.advancement.BleachTriggers;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.Captain;
import io.github.masteryoga1.bleach.entity.Captain.Person;
import io.github.masteryoga1.bleach.network.BleachNetwork;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.GameStage;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * The fights in the great training hall of the Gotei 13: any soul may ask one who leads a division for one, and is taken to the
 * hall ({@link GameStage#GOTEI}) to fight it in a {@link Bout}. They fight for practice, so nobody dies of it. Whom a soul has
 * beaten is kept with it, and the first win over each brings growth. The Captain-Commander fights only one that has beaten the
 * other twelve. The way onto the stage and off it is {@link XcutionGame}'s.
 */
public final class CaptainGame {
    public static final String WORDS = "message.bleach.hall.";
    /** How many there are besides the Captain-Commander, and how many make half of them. */
    public static final int TWELVE = Person.values().length - 1, SIX = TWELVE / 2;
    /** What their arts leave on a soul, which ends with the fight. */
    private static final List<Holder<MobEffect>> LEFT = List.of(ModEffects.WEIGHT, ModEffects.RIME, ModEffects.NUMB_LEGS, ModEffects.NUMB_ARMS, MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.POISON);

    private CaptainGame() {
    }

    // ---- Whom it has beaten ----

    public static boolean hasBeaten(SoulData soul, Person person) {
        return (soul.shinigami().captains() & 1 << person.ordinal()) != 0;
    }

    public static void setBeaten(SoulData soul, Person person, boolean now) {
        int beaten = soul.shinigami().captains(), bit = 1 << person.ordinal();
        soul.setShinigami(soul.shinigami().withCaptains(now ? beaten | bit : beaten & ~bit));
    }

    /** How many of the twelve it has beaten. */
    public static int ofTheTwelve(SoulData soul) {
        return (int) Arrays.stream(Person.values()).filter(person -> !person.commands() && hasBeaten(soul, person)).count();
    }

    /**
     * Whether six of them would speak for this soul, as canon asks of one who would be a captain: then the Captain-Commander
     * tests it for its division's captaincy whatever its seat, and with no more orders to serve.
     */
    public static boolean vouchedFor(SoulData soul) {
        return ofTheTwelve(soul) >= SIX;
    }

    /**
     * What a soul is told of that, as the end of the key: that the test is open to it, or that it is once it holds a seat in a
     * division whose captaincy may be won; or null for one whom it is no use to, being no Shinigami, or a captain already.
     */
    @Nullable
    public static String word(SoulData soul) {
        return Gotei.vouchedFor(soul) ? "word" : Gotei.enabled() && ShinigamiLogic.hasShinigamiPower(soul)
                && Gotei.record(soul).seat() != ShinigamiProgress.Gotei.CAPTAIN ? "word.later" : null;
    }

    // ---- The fight ----

    /** What this soul has yet to do before this one will fight it, as the key of the words for it ends, or null. */
    @Nullable
    public static String lacks(SoulData soul, Person person) {
        return person.commands() && ofTheTwelve(soul) < TWELVE ? "twelve" : null;
    }

    /** Takes this soul to the hall to fight this one, or says why not, as {@link XcutionGame#play} does. */
    public static Bout.Start spar(ServerPlayer soul, Person person, long now) {
        ServerLevel level = BleachWorlds.level(soul.server, BleachWorlds.DIGITAL_SPACE);
        if (level == null || soul.level() == level) {
            return Bout.Start.NO_GROUND;
        }
        Captain foe = new Captain(ModEntities.CAPTAIN.get(), level);
        foe.setPerson(person);
        foe.playOn(GameStage.GOTEI);
        return XcutionGame.enter(soul, GameStage.GOTEI, level, foe, now);
    }

    /** A fight has ended so: what is read over the stage, and what the soul has of a first win. */
    public static void over(Captain foe, Player soul, SoulData data, Bout.End how) {
        LEFT.forEach(soul::removeEffect);
        soul.clearFire();
        boolean won = how == Bout.End.WON;
        if (soul instanceof ServerPlayer player) {
            XcutionGame.sendHome(player);
            if (!how.brokenOff()) {
                XcutionGame.title(player, Component.translatable(WORDS + (won ? "won" : "lost")).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.RED),
                        Component.translatable(WORDS + (won ? "won.under" : "lost.under"), Component.translatable("message.bleach.captain." + foe.person().key() + ".name")));
                player.sendSystemMessage(Component.translatable("chat.type.text", foe.getDisplayName(),
                        Component.translatable("message.bleach.captain." + foe.person().key() + (won ? ".won" : ".held"))));
            }
        }
        if (won) {
            won(foe.person(), soul, data);
        }
    }

    private static void won(Person person, Player soul, SoulData data) {
        if (hasBeaten(data, person)) {
            return;
        }
        setBeaten(data, person, true);
        float before = data.maxReiryoku();
        SoulLogic.grow(data, before * BleachConfig.get(BleachConfig.CAPTAIN_SPAR_VICTORY_SHARE));
        soul.sendSystemMessage(Component.translatable(WORDS + "grown", Math.max(1, Math.round(data.maxReiryoku() - before))).withStyle(ChatFormatting.GOLD));
        soul.sendSystemMessage(Component.translatable(WORDS + "learned", CaptainLesson.of(person).does()).withStyle(ChatFormatting.AQUA));
        SoulLogic.applyStatModifiers(soul, data);
        String word = ofTheTwelve(data) == SIX && !person.commands() ? word(data) : null;
        if (word != null) {
            soul.sendSystemMessage(Component.translatable(WORDS + word).withStyle(ChatFormatting.YELLOW));
        }
        if (soul instanceof ServerPlayer player) {
            BleachNetwork.syncSoul(player, data);
            BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.CAPTAIN_SPAR);
            if (ofTheTwelve(data) >= SIX) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.CAPTAINS_SIX);
            }
            if (ofTheTwelve(data) == TWELVE) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.CAPTAINS_TWELVE);
            }
            if (person.commands()) {
                BleachTriggers.SOUL_MILESTONE.get().trigger(player, Milestones.CAPTAIN_COMMANDER);
            }
        }
    }
}
