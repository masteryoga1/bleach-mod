package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.emote.Emote;
import io.github.masteryoga1.bleach.emote.Emotes;
import io.github.masteryoga1.bleach.network.EmoteActPayload;
import io.github.masteryoga1.bleach.network.EmotePayload;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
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
