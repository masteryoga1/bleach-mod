package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.emote.Tune;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.network.EmoteActPayload;
import io.github.masteryoga1.bleach.network.EmotePayload;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the poses and dances ({@link Emotes}): that every soul can do them, when they end, and that nothing of them stays. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class EmoteTests {
    private EmoteTests() {
    }

    private static boolean does(ServerPlayer player, Emote emote) {
        Emotes.Doing doing = Emotes.of(player);
        return doing == null ? emote == null : doing.emote() == emote;
    }

    private static void starts(GameTestHelper helper, ServerPlayer player, Emote emote, String who) {
        Component not = Emotes.start(player, emote);
        helper.assertTrue(not == null && does(player, emote), who + " does not do " + emote + ": " + not);
    }

    /** As many dances as poses, each with a name of its own, found by its word, and the same after it went over the wire. */
    @GameTest(template = "empty")
    public static void everyOneHasAName(GameTestHelper helper) {
        Set<String> names = new HashSet<>();
        for (Emote emote : Emote.values()) {
            String key = GuideTests.key(emote.title());
            helper.assertTrue(Language.getInstance().has(key) && names.add(emote.title().getString()), emote + " has no name of its own: " + key);
            helper.assertTrue(Emote.named(emote.key()).equals(Optional.of(emote)), emote + " is not found by " + emote.key());
            ByteBuf sent = Unpooled.buffer();
            EmoteActPayload.STREAM_CODEC.encode(sent, new EmoteActPayload(Optional.of(emote)));
            helper.assertTrue(EmoteActPayload.STREAM_CODEC.decode(sent).emote().equals(Optional.of(emote)), emote + " comes over the wire as another");
            EmotePayload shown = new EmotePayload(7, Optional.of(emote), 123456789L);
            EmotePayload.STREAM_CODEC.encode(sent, shown);
            helper.assertTrue(EmotePayload.STREAM_CODEC.decode(sent).equals(shown), emote + " is shown as another");
        }
        helper.assertTrue(Emote.all(true).size() == Emote.all(false).size() && Emote.named("nothing").isEmpty(), Emote.all(true).size() + " dances, " + Emote.all(false).size() + " poses");
        helper.succeed();
    }

    /** Whatever soul and body a player has, a mindless Gillian's too, it can strike each pose and dance each dance. */
    @GameTest(template = "empty")
    public static void everySoulCanDance(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 2.5);
        player.setOnGround(true);
        GuideTests.souls().forEach((who, soul) -> {
            player.setData(SoulAttachments.SOUL, soul);
            Arrays.stream(Emote.values()).forEach(emote -> starts(helper, player, emote, who));
            Emotes.stop(player);
            helper.assertTrue(does(player, null), who + " never stops");
        });
        helper.succeed();
    }

    /** It goes on while the player stands there, hungry or pushed a little by a friend; a blow ends it, and so does being gone from there. */
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void aBlowOrAWayEndsIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 2.5);
        Vec3 here = helper.absoluteVec(new Vec3(2.5, 2.0, 2.5));
        // One who has just joined can not be hurt yet.
        helper.startSequence().thenIdle(62).thenExecute(() -> {
            player.setOnGround(true);
            starts(helper, player, Emote.DISCO, "a soul");
            player.invulnerableTime = 0;
            helper.assertTrue(player.hurt(HollowBody.soulHunger(helper.getLevel()), 1.0F) && does(player, Emote.DISCO), "an empty belly ended it");
            player.teleportTo(here.x + 1.0, here.y, here.z);
        }).thenIdle(3).thenExecute(() -> {
            helper.assertTrue(does(player, Emote.DISCO), "a push of a block ended it");
            player.invulnerableTime = 0;
            helper.assertTrue(player.hurt(player.damageSources().generic(), 1.0F) && does(player, null), "a blow did not end it");
            player.setOnGround(true);
            starts(helper, player, Emote.ROBOT, "one that was struck");
            player.teleportTo(here.x - 1.0, here.y, here.z);
        }).thenIdle(3).thenExecute(() -> {
            helper.assertTrue(does(player, null), "two blocks away it still goes on");
        }).thenSucceed();
    }

    /** One who rides, falls or is no more is told why not, in words that are there, and one who sits down in a boat ends it. */
    @GameTest(template = "empty", timeoutTicks = 120)
    public static void whoCannotIsTold(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 2.5);
        for (String why : List.of("held", "riding", "asleep", "air")) {
            helper.assertTrue(Language.getInstance().has("message.bleach.emote.not." + why), "no words for " + why);
        }
        player.setOnGround(false);
        helper.assertTrue("air".equals(Emotes.refusal(player)) && Emotes.start(player, Emote.STOMP) != null && does(player, null), "one in the air dances: " + Emotes.refusal(player));
        player.setOnGround(true);
        starts(helper, player, Emote.STOMP, "a soul");
        Boat boat = helper.spawn(EntityType.BOAT, new Vec3(2.5, 2.0, 2.5));
        helper.assertTrue(player.startRiding(boat, true) && "riding".equals(Emotes.refusal(player)), "one in a boat may: " + Emotes.refusal(player));
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            helper.assertTrue(does(player, null), "it dances in a boat");
            player.stopRiding();
            player.setOnGround(true);
            starts(helper, player, Emote.STOMP, "one out of the boat");
            player.setHealth(0.0F);
            helper.assertTrue("held".equals(Emotes.refusal(player)), "the dead may: " + Emotes.refusal(player));
            player.setHealth(10.0F);
        }).thenSucceed();
    }

    /** One who joins another does what that one does and then what it does next, until it picks one of its own; who is joined by it leads on. */
    @GameTest(template = "empty")
    public static void friendsFollowWhomTheyJoined(GameTestHelper helper) {
        ServerPlayer first = FriendsTests.soul(helper, 1.5, 1.5), second = FriendsTests.soul(helper, 3.5, 1.5), third = FriendsTests.soul(helper, 1.5, 3.5);
        List.of(first, second, third).forEach(each -> each.setOnGround(true));
        helper.assertTrue(Emotes.join(second, first) == null && does(second, null), "one joined where there was nothing to join");
        starts(helper, first, Emote.CHICKEN, "the first");
        helper.assertTrue(Emotes.join(second, first) == null && does(second, Emote.CHICKEN), "the second did not join");
        // Joined by way of the second, it is the first that all follow.
        helper.assertTrue(Emotes.join(third, second) == null && first.getUUID().equals(Emotes.of(third).leader()), "the third follows " + Emotes.of(third));
        starts(helper, first, Emote.GUITAR, "the first");
        helper.assertTrue(does(second, Emote.GUITAR) && does(third, Emote.GUITAR), "they did not go along: " + Emotes.of(second) + ", " + Emotes.of(third));
        starts(helper, second, Emote.ROBOT, "the second");
        helper.assertTrue(does(first, Emote.GUITAR) && does(third, Emote.GUITAR), "all did what the second wanted for itself");
        starts(helper, first, Emote.STARS, "the first");
        helper.assertTrue(does(second, Emote.ROBOT) && does(third, Emote.STARS), "the second still follows, or the third no longer");
        // The leader stops and comes back by way of one that follows it: the two do not follow each other round and round.
        Emotes.stop(first);
        helper.assertTrue(does(third, Emote.STARS) && Emotes.join(first, third) == null && does(first, Emote.STARS) && Emotes.of(first).leader() == null, "the first came back as " + Emotes.of(first));
        starts(helper, first, Emote.KICKS, "the first");
        helper.assertTrue(does(third, Emote.KICKS), "the third no longer follows");
        // Who was led joins somebody else, and brings along those who follow it.
        starts(helper, second, Emote.WIGGLE, "the second");
        helper.assertTrue(Emotes.join(first, second) == null && does(first, Emote.WIGGLE) && does(third, Emote.WIGGLE), "the third did not come along: " + Emotes.of(third));
        starts(helper, second, Emote.OCEAN, "the second");
        helper.assertTrue(does(first, Emote.OCEAN) && does(third, Emote.OCEAN), "they do not follow the second: " + Emotes.of(first) + ", " + Emotes.of(third));
        // Nobody does what it can not see.
        second.setInvisible(true);
        starts(helper, second, Emote.ROBOT, "the unseen second");
        helper.assertTrue(does(first, Emote.OCEAN) && Emotes.of(first).leader() == null && Emotes.join(first, second) == null && does(first, Emote.OCEAN), "the first does what the unseen second does: " + Emotes.of(first));
        for (ServerPlayer each : List.of(first, second)) {
            helper.assertTrue(each.getAdvancements().getOrStartProgress(each.server.getAdvancements().get(BleachMod.id(Milestones.DANCE_FRIENDS))).isDone(), "no dance party for who danced with another");
        }
        helper.succeed();
    }

    /** None joins from too far off, and no soul that sees no spirits joins a spirit. */
    @GameTest(template = "empty")
    public static void noneJoinsWhatItCannotSee(GameTestHelper helper) {
        ServerPlayer first = FriendsTests.soul(helper, 1.5, 1.5), second = FriendsTests.soul(helper, 3.5, 1.5);
        first.setOnGround(true);
        second.setOnGround(true);
        first.setData(SoulAttachments.SOUL, GuideTests.souls().get("a Hollow of tier 1"));
        starts(helper, first, Emote.WIGGLE, "a Hollow");
        second.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 20.0F));
        helper.assertTrue(!SoulLogic.seesSpirits(second) && Emotes.join(second, first) == null && does(second, null), "a Human danced with a Hollow it can not see");
        second.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F));
        second.teleportTo(first.getX() + Emotes.NEAR + 1.0, first.getY(), first.getZ());
        helper.assertTrue(Emotes.join(second, first) == null && does(second, null), "it joined from far off");
        second.teleportTo(first.getX() + Emotes.NEAR - 1.0, first.getY(), first.getZ());
        second.setOnGround(true);
        helper.assertTrue(Emotes.join(second, first) == null && does(second, Emote.WIGGLE), "it did not join from near");
        helper.succeed();
    }

    /** One of the town stops by who dances and turns to it, but not for a pose, and not for a soul out of its body, which it can not see; and when it is over it goes on. */
    @GameTest(template = "empty")
    public static void passersByStopForADance(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 1.5, 1.5);
        player.setOnGround(true);
        Citizen citizen = helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), new Vec3(5.5, 2.0, 5.5));
        WrappedGoal dance = goal(citizen, "Dance");
        helper.assertTrue(dance.canBeReplacedBy(goal(citizen, "Stop")) && goal(citizen, "Walk").canBeReplacedBy(dance), "it dances on while one talks to it, or walks by");
        helper.assertTrue(IntStream.range(0, 20).noneMatch(at -> dance.canUse()), "it dances though nobody does");
        starts(helper, player, Emote.READY, "the player");
        helper.assertTrue(Emotes.dancerNear(citizen, 8.0) == null, "it takes a pose for a dance");
        player.setData(SoulAttachments.SOUL, GuideTests.souls().get("a Hollow of tier 1"));
        starts(helper, player, Emote.DISCO, "a Hollow");
        helper.assertTrue(Emotes.dancerNear(citizen, 8.0) == null, "it sees a Hollow dance");
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 20.0F));
        starts(helper, player, Emote.DISCO, "a Human");
        helper.assertTrue(Emotes.dancerNear(citizen, 8.0) == player && Emotes.dancerNear(citizen, 2.0) == null, "it sees " + Emotes.dancerNear(citizen, 8.0) + " dance, and from 2 blocks " + Emotes.dancerNear(citizen, 2.0));
        // Asked by hand, as a soul of the test next door that looks a Hollow would put it to flight.
        helper.assertTrue(IntStream.range(0, 20).anyMatch(at -> dance.canUse()), "it does not stop for the dance");
        dance.start();
        helper.assertTrue(citizen.getNavigation().isDone() && dance.canContinueToUse() && citizen.dances(), "it goes on though there is a dance");
        Emotes.stop(player);
        helper.assertTrue(!dance.canContinueToUse(), "it still stands there when the dance is over");
        dance.stop();
        helper.assertTrue(!citizen.dances(), "it dances on by itself");
        helper.succeed();
    }

    private static WrappedGoal goal(Citizen citizen, String name) {
        return citizen.goalSelector.getAvailableGoals().stream().filter(each -> each.getGoal().getClass().getSimpleName().equals(name)).findFirst().orElseThrow();
    }

    /** A dance has a tune and a pose none, and each bar of each tune is a sound of its own. */
    @GameTest(template = "empty")
    public static void everyDanceHasATune(GameTestHelper helper) {
        for (Emote emote : Emote.values()) {
            helper.assertTrue(emote.isDance() == (emote.tune() != null), emote + " has the tune " + emote.tune());
        }
        Set<ResourceLocation> sounds = new HashSet<>();
        for (Tune tune : Tune.values()) {
            for (int bar = 0; bar < Tune.BARS; bar++) {
                helper.assertTrue(sounds.add(tune.sound(bar).getLocation()) && tune.sound(bar).getLocation().equals(BleachMod.id(tune.key(bar))), tune + " plays " + tune.sound(bar).getLocation() + " as bar " + bar);
            }
            helper.assertTrue(Emote.all(true).stream().anyMatch(emote -> emote.tune() == tune), "nobody dances to " + tune);
        }
        helper.assertTrue(Emote.ROUND * Emote.BEAT % Tune.BAR == 0, "a dance and its tune do not go round together");
        helper.succeed();
    }

    /** By command, for a player without rights: one by its name, no other word, and an end. */
    @GameTest(template = "empty")
    public static void theCommandDoesIt(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 2.5);
        player.setOnGround(true);
        says(player, "emote guitar");
        helper.assertTrue(does(player, Emote.GUITAR), "/emote guitar did nothing");
        says(player, "emote nonsense");
        helper.assertTrue(does(player, Emote.GUITAR), "/emote nonsense did something");
        says(player, "emote stop");
        helper.assertTrue(does(player, null), "/emote stop did nothing");
        helper.succeed();
    }

    private static void says(ServerPlayer player, String command) {
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(0).withSuppressedOutput(), command);
    }
}
