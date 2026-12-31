package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.friends.FriendsPage;
import io.github.masteryoga1.bleach.friends.FriendsPage.Act;
import io.github.masteryoga1.bleach.friends.FriendsPage.Bond;
import io.github.masteryoga1.bleach.network.FriendsPagePayload;
import io.github.masteryoga1.bleach.network.MatesPayload;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Friends page and for what a player hears of its friends ({@link FriendsPage}). */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FriendsPageTests {
    private FriendsPageTests() {
    }

    /** What the second is to the first on its page, or null if it does not stand there. */
    private static Bond bond(ServerPlayer viewer, UUID soul) {
        return FriendsPage.rows(viewer).stream().filter(row -> row.soul().equals(soul)).map(FriendsPage.Row::bond).findFirst().orElse(null);
    }

    /** The page's buttons do what the commands do, and it says how everybody stands; it goes over the wire whole. */
    @GameTest(template = "field")
    public static void thePageSaysWhoIsWhat(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 6.5, 4.5), three = FriendsTests.soul(helper, 8.5, 4.5);
        helper.assertTrue(bond(one, two.getUUID()) == Bond.FREE && bond(one, one.getUUID()) == null, "who stands on it?");
        FriendsPage.act(one, Act.LOOK, Util.NIL_UUID);
        FriendsPage.act(one, Act.INVITE, two.getUUID());
        helper.assertTrue(bond(one, two.getUUID()) == Bond.ASKED && bond(two, one.getUUID()) == Bond.ASKS
                && FriendsPage.rows(two).getFirst().bond() == Bond.ASKS, "asked, and not said so");
        FriendsPage.act(two, Act.NO, one.getUUID());
        helper.assertTrue(bond(one, two.getUUID()) == Bond.FREE, "a no left something");
        FriendsPage.act(one, Act.INVITE, two.getUUID());
        FriendsPage.act(two, Act.YES, one.getUUID());
        helper.assertTrue(bond(one, two.getUUID()) == Bond.MATE && bond(three, two.getUUID()) == Bond.TAKEN && DangaiTests.earned(one, Milestones.FRIENDS)
                && DangaiTests.earned(two, Milestones.FRIENDS) && !DangaiTests.earned(three, Milestones.FRIENDS), "a yes made no team");
        // One who is away stays on it, with its name.
        UUID away = UUID.randomUUID();
        helper.assertTrue(Friends.get(one.server).join(one.getUUID(), "one", away, "Away") && bond(one, away) == Bond.AWAY, "one who is away is missing");
        ByteBuf wire = Unpooled.buffer();
        FriendsPagePayload page = new FriendsPagePayload(FriendsPage.rows(one), true);
        FriendsPagePayload.STREAM_CODEC.encode(wire, page);
        helper.assertTrue(FriendsPagePayload.STREAM_CODEC.decode(wire).equals(page) && !wire.isReadable(), "the page changed on its way");
        FriendsPage.act(two, Act.REMOVE, away);
        helper.assertTrue(bond(one, away) == Bond.AWAY, "one who does not lead sent somebody away");
        FriendsPage.act(one, Act.REMOVE, away);
        FriendsPage.act(two, Act.LEAVE, Util.NIL_UUID);
        FriendsPage.act(two, Act.INVITE, away);
        helper.assertTrue(bond(one, away) == null && bond(one, two.getUUID()) == Bond.FREE, "somebody is still on a team");
        helper.succeed();
    }

    /** A player hears how its friends in the game are, and of nobody else. */
    @GameTest(template = "field")
    public static void aPlayerHearsHowItsFriendsAre(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), friend = FriendsTests.soul(helper, 6.5, 4.5), stranger = FriendsTests.soul(helper, 8.5, 4.5);
        FriendsTests.team(helper, one, friend);
        friend.setHealth(friend.getMaxHealth() / 4.0F);
        SoulLogic.get(friend).setReiryoku(SoulLogic.get(friend).maxReiryoku() / 2.0F);
        List<FriendsPage.Mate> mates = FriendsPage.mates(one);
        helper.assertTrue(mates.size() == 1 && FriendsPage.mates(stranger).isEmpty(), "whom does it hear of? " + mates);
        FriendsPage.Mate mate = mates.getFirst();
        helper.assertTrue(mate.soul().equals(friend.getUUID()) && Math.abs(mate.health() - 0.25F) < 0.01F && Math.abs(mate.reiryoku() - 0.5F) < 0.01F
                && mate.world().equals(helper.getLevel().dimension().location()) && Math.abs(mate.at().x - friend.getX()) < 2.0, "told wrongly: " + mate);
        ByteBuf wire = Unpooled.buffer();
        MatesPayload.STREAM_CODEC.encode(wire, new MatesPayload(mates));
        helper.assertTrue(MatesPayload.STREAM_CODEC.decode(wire).mates().equals(mates) && !wire.isReadable(), "it changed on its way");
        helper.succeed();
    }
}
