package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.soul.Division;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.CeroBeam;
import io.github.masteryoga1.bleach.entity.GetsugaTensho;
import io.github.masteryoga1.bleach.entity.Hollow;
import io.github.masteryoga1.bleach.entity.LeftBody;
import io.github.masteryoga1.bleach.entity.Senkaimon;
import io.github.masteryoga1.bleach.entity.SpiritProjectiles;
import io.github.masteryoga1.bleach.friends.Friends;
import io.github.masteryoga1.bleach.friends.FriendsEvents;
import io.github.masteryoga1.bleach.item.HellButterflyItem;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.soul.DevourLogic;
import io.github.masteryoga1.bleach.soul.Gotei;
import io.github.masteryoga1.bleach.soul.HollowPack;
import io.github.masteryoga1.bleach.soul.HollowTier;
import io.github.masteryoga1.bleach.soul.PowerPath;
import io.github.masteryoga1.bleach.soul.ShinigamiProgress;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TravelEvents;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the teams of friends ({@link Friends}): who comes onto one, and that its members spare each other. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FriendsTests {
    /** By when a joined player can be hurt ({@code ServerPlayer.spawnInvulnerableTime}). */
    private static final int HURTS_FROM = 62;

    private FriendsTests() {
    }

    static ServerPlayer soul(GameTestHelper helper, double x, double z) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(x, 2.0, z));
        SoulData data = ShinigamiTests.soul(SoulState.SHINIGAMI, 900.0F);
        player.setData(SoulAttachments.SOUL, data);
        data.setReiryoku(data.maxReiryoku());
        return player;
    }

    /** Puts these on one team. */
    static void team(GameTestHelper helper, ServerPlayer... souls) {
        Friends friends = Friends.get(helper.getLevel().getServer());
        for (int i = 1; i < souls.length; i++) {
            helper.assertTrue(friends.join(souls[0].getUUID(), "first", souls[i].getUUID(), "friend"), "no team came of it");
        }
    }

    /** The test server forbids players to fight; with this they may, meanwhile. */
    static void withPvp(GameTestHelper helper, Runnable body) {
        MinecraftServer server = helper.getLevel().getServer();
        boolean before = server.isPvpAllowed();
        server.setPvpAllowed(true);
        try {
            body.run();
        } finally {
            server.setPvpAllowed(before);
        }
    }

    private static boolean told(ServerPlayer player, String last) {
        return TestPlayers.chat(player).stream().anyMatch(line -> line.getContents() instanceof TranslatableContents words
                && words.getKey().equals("message.bleach.friends." + last));
    }

    /** A team holds so many and no more, nobody is on two, the next leads when its leader goes, and one alone is no team. All of it is saved. */
    @GameTest(template = "field")
    public static void teamsAreKept(GameTestHelper helper) {
        Friends friends = new Friends();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        helper.assertTrue(friends.join(a, "A", b, "B") && friends.together(a, b) && friends.together(b, a) && !friends.together(a, c), "two make no team");
        helper.assertTrue(friends.leads(a) && !friends.leads(b) && !friends.join(a, "A", a, "A"), "who asked does not lead");
        helper.assertTrue(friends.join(c, "C", d, "D") && !friends.join(a, "A", c, "C") && !friends.together(a, c), "one is on two teams");
        KidoTests.withConfig(BleachConfig.FRIENDS_MOST, 2, () -> helper.assertFalse(friends.join(a, "A", UUID.randomUUID(), "E"), "a full team took one more"));
        friends.leave(d);
        helper.assertTrue(friends.team(c).isEmpty() && friends.join(b, "B", c, "C") && friends.team(a).size() == 3, "one left alone is not free");
        friends.called(c, "Cee");
        CompoundTag saved = friends.save(new CompoundTag(), helper.getLevel().registryAccess());
        // Somebody noted twice, and a team of one, as a damaged file may have them.
        ListTag teams = saved.getList("teams", 10);
        teams.add(teams.getCompound(0).copy());
        Friends read = Friends.load(saved, helper.getLevel().registryAccess());
        helper.assertTrue(read.team(b).equals(friends.team(b)) && read.team(b).get(c).equals("Cee") && read.leads(a), "saved as " + read.team(b));
        helper.assertTrue(read.leave(a) && read.leads(b) && read.together(b, c) && !read.together(a, b) && !read.leave(a), "nobody leads after the leader");
        helper.assertTrue(read.leave(b) && read.team(c).isEmpty(), "a team of one is left");
        helper.succeed();
    }

    /** One asks, and the other says yes or no; an ask is answered once, whoever asks back says yes, and only the leader sends one away. */
    @GameTest(template = "field")
    public static void friendsAskFirst(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, 4.5), two = soul(helper, 6.5, 4.5), three = soul(helper, 8.5, 4.5);
        Friends friends = Friends.get(helper.getLevel().getServer());
        helper.assertTrue(!FriendsEvents.invite(one, one) && FriendsEvents.invite(one, two) && !FriendsEvents.invite(one, two), "asked itself, or twice");
        helper.assertTrue(told(two, "ask") && !friends.together(one.getUUID(), two.getUUID()), "on a team before a yes");
        helper.assertTrue(FriendsEvents.answer(two, one.getUUID(), false) && told(one, "refused") && !FriendsEvents.answer(two, null, true), "a no did not hold");
        helper.assertTrue(FriendsEvents.invite(one, two) && FriendsEvents.invite(two, one) && friends.together(one.getUUID(), two.getUUID()), "to ask back was no yes");
        helper.assertTrue(friends.leads(one.getUUID()) && Friends.mates(one).equals(List.of(two)), "the first to ask does not lead");
        helper.assertTrue(FriendsEvents.invite(two, three) && FriendsEvents.answer(three, null, true) && told(one, "joined"), "a third did not come");
        helper.assertTrue(!FriendsEvents.sendAway(two, three.getUUID()) && FriendsEvents.sendAway(one, three.getUUID()) && told(three, "sent_away"), "sent away by whom?");
        // One of a team asks a loner who has asked it first: a yes, though the team is not the loner's.
        helper.assertTrue(FriendsEvents.invite(two, three) && FriendsEvents.answer(three, null, false) && FriendsEvents.invite(two, three)
                && FriendsEvents.invite(three, two) && friends.together(three.getUUID(), one.getUUID()), "to ask one on a team back was no yes");
        FriendsEvents.leave(three);
        helper.assertTrue(FriendsEvents.leave(two) && friends.team(one.getUUID()).isEmpty() && !FriendsEvents.leave(one), "the team outlived its end");
        helper.succeed();
    }

    /** No blow and no art of one friend's does anything to another, nor shoves it; of a stranger's it does. */
    @GameTest(template = "field", timeoutTicks = 160)
    public static void friendsSpareEachOther(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, 4.5), friend = soul(helper, 6.0, 4.5), stranger = soul(helper, 4.5, 6.0);
        team(helper, one, friend);
        helper.runAfterDelay(HURTS_FROM, () -> withPvp(helper, () -> {
            helper.assertTrue(!one.canHarmPlayer(friend) && one.isAlliedTo(friend) && one.canHarmPlayer(stranger) && !one.isAlliedTo(stranger), "who spares whom?");
            helper.assertTrue(!SpiritProjectiles.mayStrike(one, friend) && !CeroBeam.mayStrike(friend, one) && CeroBeam.mayStrike(one, stranger), "whom do arts strike?");
            helper.assertFalse(friend.hurt(one.damageSources().playerAttack(one), 5.0F), "a friend's blow landed");
            helper.assertTrue(stranger.hurt(one.damageSources().playerAttack(one), 1.0F), "a stranger was spared");
            stranger.invulnerableTime = 0;
            stranger.setHealth(stranger.getMaxHealth());
            // A sweeping blow at the stranger, with the friend beside it.
            friend.teleportTo(stranger.getX() + 0.8, stranger.getY(), stranger.getZ());
            friend.setDeltaMovement(Vec3.ZERO);
            one.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            one.setOnGround(true);
            one.attack(stranger);
            helper.assertTrue(friend.getDeltaMovement().lengthSqr() < 1.0E-6 && friend.getHealth() == friend.getMaxHealth(), "a friend was swept away");
            helper.succeed();
        }));
    }

    /** A friend's pack and pets are spared too, by hand and by art, also while the friend is away; and they spare the friend. */
    @GameTest(template = "field")
    public static void friendsCompanionsAreSpared(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, 4.5), leader = soul(helper, 6.5, 4.5), stranger = soul(helper, 8.5, 4.5);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 900.0F);
        data.setTier(PowerPath.HOLLOW, HollowTier.VASTO_LORDE.tier());
        leader.setData(SoulAttachments.SOUL, data);
        Hollow hound = helper.spawnWithNoFreeWill(ModEntities.HOUND_HOLLOW.get(), new Vec3(8.5, 2.0, 8.5));
        HollowPack.join(leader, data, hound);
        helper.assertTrue(CeroBeam.mayStrike(one, hound), "it is spared with no team");
        team(helper, one, leader);
        helper.assertTrue(!CeroBeam.mayStrike(one, hound) && CeroBeam.mayStrike(stranger, hound) && !CeroBeam.mayStrike(hound, one), "whose is spared?");
        helper.assertTrue(DevourLogic.protectedPrey(one, hound) && !DevourLogic.protectedPrey(stranger, hound), "whose is devoured?");
        float whole = hound.getHealth();
        hound.hurt(one.damageSources().playerAttack(one), 5.0F);
        helper.assertTrue(hound.getHealth() == whole, "a friend's blow hurt the pack");
        hound.hurt(stranger.damageSources().playerAttack(stranger), 5.0F);
        helper.assertTrue(hound.getHealth() < whole, "a stranger's did not");
        Wolf dog = helper.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(10.5, 2.0, 8.5));
        dog.tame(leader);
        helper.assertTrue(!dog.hurt(one.damageSources().playerAttack(one), 5.0F) && dog.hurt(stranger.damageSources().playerAttack(stranger), 1.0F), "whose dog is hurt?");
        // Nor does the dog bite the body a friend has left lying, as anybody else's may.
        helper.assertTrue(GigaiTests.setsDown(helper, one, new Vec3(4.5, 2.0, 10.5)), "no gigai lies there");
        LeftBody body = LeftBody.standing(one.getUUID());
        Wolf other = helper.spawnWithNoFreeWill(EntityType.WOLF, new Vec3(12.5, 2.0, 8.5));
        helper.assertTrue(body.isInvulnerableTo(dog.damageSources().mobAttack(dog)) && !body.isInvulnerableTo(other.damageSources().mobAttack(other)),
                "whose dog bites a friend's body?");
        helper.succeed();
    }

    /** A Getsuga Tenshō cuts what a stranger has shot out of the air, and lets a friend's arrow by. */
    @GameTest(template = "field")
    public static void aCrescentLetsAFriendsArrowBy(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, 4.5), friend = soul(helper, 12.5, 12.5), stranger = soul(helper, 13.5, 12.5);
        team(helper, one, friend);
        Arrow his = arrow(helper, friend), theirs = arrow(helper, stranger);
        GetsugaTensho.launch(helper.getLevel(), one, helper.absoluteVec(new Vec3(5.0, 3.0, 8.5)), new Vec3(1.0, 0.0, 0.0), 1.0F, 5.0F, 9,
                ItemStack.EMPTY, 0xFFFFFF);
        helper.succeedWhen(() -> {
            helper.assertTrue(theirs.isRemoved(), "a stranger's arrow is let by");
            helper.assertFalse(his.isRemoved(), "a friend's arrow is cut down");
        });
    }

    private static Arrow arrow(GameTestHelper helper, ServerPlayer owner) {
        Arrow arrow = new Arrow(helper.getLevel(), owner, new ItemStack(Items.ARROW), null);
        arrow.moveTo(helper.absoluteVec(new Vec3(8.5, 3.0, 8.5)));
        arrow.setNoGravity(true);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    /** The gate of one whom a Jigokuchō leads takes its friends along, out where it comes out itself; a stranger goes by the Dangai. */
    @GameTest(template = "field")
    public static void aFriendsButterflyLeadsItsFriends(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, 4.5), friend = soul(helper, 6.5, 4.5), stranger = soul(helper, 8.5, 4.5);
        friend.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 300.0F));
        team(helper, one, friend);
        Gotei.setRecord(SoulLogic.get(one), ShinigamiProgress.Gotei.NONE.at(Division.EIGHTH, 5));
        long now = helper.getLevel().getGameTime();
        Senkaimon unled = Senkaimon.open(helper.getLevel(), one, now);
        HellButterflyItem.give(one);
        Senkaimon led = Senkaimon.open(helper.getLevel(), one, now);
        try {
            helper.assertTrue(to(unled, friend).newLevel().dimension() == BleachWorlds.DANGAI, "a gate that nobody leads leads a friend");
            DimensionTransition own = to(led, one), along = to(led, friend);
            helper.assertTrue(own.newLevel().dimension() == BleachWorlds.SOUL_SOCIETY && along.newLevel() == own.newLevel() && along.pos().closerThan(own.pos(), 2.0),
                    "the friend comes out at " + along.pos() + " of " + along.newLevel().dimension().location() + ", and not at " + own.pos());
            helper.assertTrue(to(led, stranger).newLevel().dimension() == BleachWorlds.DANGAI, "a stranger is led too");
            one.getInventory().clearContent();
            helper.assertTrue(to(led, one).newLevel().dimension() == BleachWorlds.DANGAI, "one that gave its butterfly away is led still");
            Friends.get(one.server).leave(friend.getUUID());
            helper.assertTrue(to(led, friend).newLevel().dimension() == BleachWorlds.DANGAI, "one that left the team is led still");
        } finally {
            unled.discard();
            led.discard();
        }
        helper.succeed();
    }

    private static DimensionTransition to(Senkaimon gate, ServerPlayer passer) {
        return TravelEvents.destination(gate, passer);
    }
}
