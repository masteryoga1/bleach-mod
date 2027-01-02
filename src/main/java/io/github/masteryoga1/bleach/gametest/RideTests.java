package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.RideEel;
import io.github.masteryoga1.bleach.entity.RideRay;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.ride.Ride;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.ride.RidePage;
import io.github.masteryoga1.bleach.ride.RideRecord;
import io.github.masteryoga1.bleach.ride.Rides;
import io.github.masteryoga1.bleach.ride.WildRides;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** The beasts to ride: how they make friends, how they come and are left, who sits on them, what they run down, and that none is ever lost. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class RideTests {
    private RideTests() {
    }

    /** One that is this player's friend and stands beside it. */
    private static RideBeast beside(GameTestHelper helper, ServerPlayer player, RideKind kind) {
        helper.assertTrue(Rides.befriend(player, kind, null) && Rides.bodyOf(player) == null, "no " + kind + " for a friend");
        Component not = Rides.call(player, kind);
        RideBeast body = Rides.bodyOf(player);
        helper.assertTrue(not == null && body != null && body.kind() == kind && body.isFriend(player), "no " + kind + " came: " + (not == null ? body : not.getString()));
        Vec3 near = player.position().add(2.0, 0.0, 0.0);
        body.moveTo(near.x, near.y, near.z, 0.0F, 0.0F);
        return body;
    }

    private static void touch(ServerPlayer player, RideBeast body, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        body.interact(player, InteractionHand.MAIN_HAND);
    }

    private static boolean told(ServerPlayer player, String key) {
        return Stream.concat(TestPlayers.chat(player).stream(), TestPlayers.actionBar(player).stream()).anyMatch(line -> GateTests.says(line, "message.bleach.ride." + key, -1));
    }

    /** Each has its words, eats its snack, is found by its name, and is a beast all see that no world saves. */
    @GameTest(template = "empty")
    public static void everyRideIsWhole(GameTestHelper helper) {
        for (RideKind kind : RideKind.values()) {
            String key = "ride.bleach." + kind.getSerializedName();
            for (String each : List.of(key, key + ".home", key + ".help", Rides.type(kind).getDescriptionId())) {
                helper.assertTrue(Language.getInstance().has(each), each + " has no words");
            }
            helper.assertTrue(kind.eats(new ItemStack(kind.snack())) && kind.eats(new ItemStack(ModItems.STAR_COOKIE.get())) && !kind.eats(new ItemStack(Items.COAL)), kind + " eats something else");
            helper.assertTrue(RideKind.named(kind.getSerializedName()) == kind && RideKind.byId(kind.ordinal()) == kind && kind.names().size() >= 3
                    && kind.names().stream().allMatch(name -> name.length() <= Ride.NAME_LENGTH), kind + " is named otherwise");
            helper.assertTrue(!ModEntities.RIDES.get(kind).get().canSerialize() && !Rides.type(kind).is(SoulLogic.SPIRITS), kind + " is saved, or unseen by the unaware");
        }
        helper.succeed();
    }

    /** Three snacks let one climb on, and who sits out the wild ride that follows is its friend: that very body, which it steers from then on. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void threeSnacksAndAWildRideMakeAFriend(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 6.5, 7.5);
        RideBeast wild = RideBeast.loose(helper.getLevel(), RideKind.BOAR, helper.absoluteVec(new Vec3(8.5, 2.0, 7.5)));
        helper.assertTrue(wild != null && wild.isWild() && wild.wants(), "no wild one: " + wild);
        ItemStack apples = new ItemStack(Items.APPLE, 8);
        touch(player, wild, new ItemStack(Items.COAL, 2));
        helper.assertTrue(!player.isPassenger() && told(player, "wants"), "it lets a stranger on, or does not say what it wants");
        for (int i = 0; i < RideBeast.SNACKS; i++) {
            helper.assertFalse(player.isPassenger(), "it lets one on after " + i);
            touch(player, wild, apples);
        }
        helper.assertTrue(apples.getCount() == 8 - RideBeast.SNACKS && told(player, "climb_on"), "it ate " + (8 - apples.getCount()));
        touch(player, wild, ItemStack.EMPTY);
        helper.assertTrue(player.getVehicle() == wild && wild.bucks() && wild.isWild() && wild.getControllingPassenger() == null && !Rides.record(player).has(RideKind.BOAR), "no wild ride");
        ServerPlayer other = FriendsTests.soul(helper, 4.5, 4.5);
        helper.assertFalse(other.startRiding(wild), "two sit on a wild one");
        helper.startSequence().thenExecuteAfter(RideBeast.WILD_TICKS / 2, () ->
                helper.assertTrue(wild.isWild() && wild.bucks() && player.getVehicle() == wild && told(player, "hold_on"), "it is tame too soon, or threw it off")
        ).thenWaitUntil(() -> helper.assertTrue(Rides.record(player).has(RideKind.BOAR), "no friend yet")).thenExecute(() -> {
            Ride ride = Rides.record(player).ride(RideKind.BOAR);
            helper.assertTrue(ride.hearts() == 1 && RideKind.BOAR.names().contains(ride.name()) && Rides.record(player).company() == RideKind.BOAR && Rides.bodyOf(player) == wild && !wild.isWild()
                    && !wild.wants() && !wild.bucks() && wild.getName().getString().equals(ride.name()) && wild.getControllingPassenger() == player && Rides.rides(player), "no friend came of it: " + ride);
            helper.assertFalse(Rides.befriend(player, RideKind.BOAR, null), "it has two of a kind");
            // Another of the kind takes nothing from this one.
            RideBeast second = RideBeast.loose(helper.getLevel(), RideKind.BOAR, helper.absoluteVec(new Vec3(3.5, 2.0, 11.5)));
            touch(player, second, apples);
            helper.assertTrue(apples.getCount() == 5 && told(player, "have"), "a second one ate too");
            second.discard();
        }).thenSucceed();
    }

    /** Who gets off in the middle of the wild ride is no friend, but may climb on again without another snack. */
    @GameTest(template = "field", timeoutTicks = 300)
    public static void gettingOffTheWildRideIsNoHarm(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 6.5, 7.5);
        RideBeast wild = RideBeast.loose(helper.getLevel(), RideKind.BOAR, helper.absoluteVec(new Vec3(8.5, 2.0, 7.5)));
        ItemStack apples = new ItemStack(Items.APPLE, 3);
        for (int i = 0; i < 4; i++) {
            touch(player, wild, apples);
        }
        helper.assertTrue(player.getVehicle() == wild, "it did not climb on");
        helper.startSequence().thenExecuteAfter(30, player::stopRiding).thenExecuteAfter(RideBeast.WILD_TICKS, () -> {
            helper.assertTrue(wild.isWild() && !wild.bucks() && wild.wants() && Rides.record(player).kinds().isEmpty(), "it made friends with nobody on its back");
            touch(player, wild, ItemStack.EMPTY);
            helper.assertTrue(player.getVehicle() == wild && wild.bucks(), "it forgot its snacks");
        }).thenSucceed();
    }

    /** At a whistle it runs up, at another its friend climbs on, and one more says how to get off; sent home it is gone, and comes again. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void itComesAtAWhistle(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        Rides.whistle(player);
        helper.assertTrue(told(player, "none") && Rides.bodyOf(player) == null, "what came to one that has none?");
        Rides.befriend(player, RideKind.BOAR, null);
        Vec3 far = helper.absoluteVec(new Vec3(12.5, 2.0, 12.5));
        Rides.whistle(player);
        RideBeast body = Rides.bodyOf(player);
        helper.assertTrue(body != null && told(player, "comes") && !player.isPassenger(), "nothing came");
        body.moveTo(far.x, far.y, far.z, 0.0F, 0.0F);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(body.distanceTo(player) < 4.0, "it is not there yet")).thenExecuteAfter(5, () -> {
            Rides.whistle(player);
            helper.assertTrue(player.getVehicle() == body && Rides.rides(player) && Rides.bodyOf(player) == body, "it did not climb on");
            Rides.whistle(player);
            helper.assertTrue(told(player, "sneak") && Rides.rides(player), "a whistle on its back does something else");
            helper.assertTrue(Rides.sendHome(player) == null && body.isRemoved() && !player.isPassenger() && Rides.record(player).company() == null && Rides.sendHome(player) != null, "it did not go home");
            Rides.look(player);
            helper.assertTrue(Rides.bodyOf(player) == null, "one at home stands there");
            helper.assertTrue(Rides.call(player, RideKind.BOAR) == null && Rides.bodyOf(player) != null, "it does not come again");
        }).thenSucceed();
    }

    /** It stands where it was left as its friend comes back, and under that one if it sat there as it left the game. */
    @GameTest(template = "field")
    public static void itIsWhereItWasLeft(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        Vec3 left = helper.absoluteVec(new Vec3(11.5, 2.0, 9.5));
        body.moveTo(left.x, left.y, left.z, 0.0F, 0.0F);
        Rides.look(player);
        Rides.putAway(player);
        helper.assertTrue(body.isRemoved() && Rides.bodyOf(player) == null && Rides.record(player).company() == RideKind.BOAR, "it is not put away");
        Rides.look(player);
        RideBeast again = Rides.bodyOf(player);
        helper.assertTrue(again != null && again != body && again.position().distanceTo(left) < 1.5, "it is not where it was left: " + again);
        player.startRiding(again);
        Rides.look(player);
        RideRecord riding = Rides.record(player);
        helper.assertTrue(riding.riding(), "nobody noted down that it rides");
        Rides.putAway(player);
        helper.assertTrue(!player.isPassenger() && !Rides.record(player).riding(), "it is put away with its friend in the air");
        // As the player's file has it, had it left the game in the saddle.
        player.setData(SoulAttachments.RIDES, RideRecord.CODEC.parse(NbtOps.INSTANCE, RideRecord.CODEC.encodeStart(NbtOps.INSTANCE, riding).getOrThrow()).getOrThrow());
        Rides.look(player);
        helper.assertTrue(Rides.bodyOf(player) != null && player.getVehicle() == Rides.bodyOf(player), "it does not sit on it again: " + Rides.bodyOf(player));
        // But nobody wakes in the saddle that died in it.
        Rides.look(player);
        player.setHealth(0.0F);
        Rides.look(player);
        player.setHealth(20.0F);
        Rides.look(player);
        helper.assertTrue(!player.isPassenger() && Rides.bodyOf(player) != null && !Rides.record(player).riding(), "it is thrown into the saddle");
        helper.succeed();
    }

    /** A friend sits behind whoever rides its own, and nobody else or alone; and gets down as that one does. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void aFriendSitsBehind(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5), behind = FriendsTests.soul(helper, 4.5, 8.5), third = FriendsTests.soul(helper, 8.5, 8.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        touch(behind, body, ItemStack.EMPTY);
        helper.assertTrue(!behind.isPassenger() && told(behind, "not_yours"), "it carries a stranger off");
        touch(player, body, ItemStack.EMPTY);
        touch(behind, body, ItemStack.EMPTY);
        touch(third, body, ItemStack.EMPTY);
        helper.assertTrue(player.getVehicle() == body && behind.getVehicle() == body && !third.isPassenger() && told(third, "full") && body.getControllingPassenger() == player, "they sit otherwise: " + body.getPassengers());
        Vec3 first = body.getPassengerRidingPosition(player), second = body.getPassengerRidingPosition(behind), ahead = Vec3.directionFromRotation(0.0F, body.getYRot());
        helper.assertTrue(first.subtract(second).dot(ahead) > 0.5, "the friend does not sit behind: " + first + ", " + second);
        player.stopRiding();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!behind.isPassenger() && !body.isVehicle() && body.isAlive(), "it goes on without its friend");
            helper.succeed();
        });
    }

    /** At a gallop it knocks aside what its friend may strike, and no villager, no player and no beast of somebody's; at a trot nothing. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void itRunsDownFoes(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 2.5, 7.5), other = FriendsTests.soul(helper, 9.5, 8.3);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        Vec3 start = helper.absoluteVec(new Vec3(3.5, 2.0, 7.5));
        body.moveTo(start.x, start.y, start.z, -90.0F, 0.0F);
        player.startRiding(body);
        Husk foe = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(8.5, 2.0, 7.5));
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new Vec3(9.5, 2.0, 6.9));
        float whole = villager.getHealth(), his = other.getHealth();
        player.setSprinting(false);
        int[] step = {0};
        Runnable run = () -> {
            // As the one that steers it says where it is, tick by tick: 12 blocks a second.
            step[0]++;
            body.moveTo(start.x + 0.6 * (step[0] % 13), start.y, start.z, -90.0F, 0.0F);
        };
        var way = helper.startSequence();
        for (int i = 0; i < 12; i++) {
            way.thenExecuteAfter(1, run);
        }
        way.thenExecute(() -> {
            helper.assertTrue(foe.getHealth() == foe.getMaxHealth(), "it runs down whom it only trots past");
            body.moveTo(start.x, start.y, start.z, -90.0F, 0.0F);
            player.setSprinting(true);
            step[0] = 0;
        }).thenIdle(2);
        for (int i = 0; i < 12; i++) {
            way.thenExecuteAfter(1, () -> {
                player.setSprinting(true);
                run.run();
            });
        }
        way.thenExecute(() -> {
            helper.assertTrue(foe.getHealth() < foe.getMaxHealth() && foe.getLastHurtByMob() == player, "it did not run its foe down: " + foe.getHealth());
            helper.assertTrue(villager.getHealth() == whole && other.getHealth() == his, "it runs down whoever stands there");
        }).thenSucceed();
    }

    /** It grows fonder by the blocks it is ridden, faster and hardier with each heart, and stops at the fifth. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void roadsMakeHearts(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 7.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        double slow = body.fullSpeed();
        float frail = body.getMaxHealth();
        helper.assertTrue(Math.abs(slow - RideKind.BOAR.speed() * BleachConfig.get(BleachConfig.RIDE_SPEED)) < 0.01, "it runs " + slow);
        player.startRiding(body);
        Vec3 start = body.position();
        int[] step = {0};
        var way = helper.startSequence();
        for (int i = 0; i < 10; i++) {
            way.thenExecuteAfter(1, () -> body.moveTo(start.x + 0.5 * ++step[0], start.y, start.z, -90.0F, 0.0F));
        }
        way.thenIdle(2).thenExecute(() -> {
            Rides.look(player);
            int bond = Rides.record(player).ride(RideKind.BOAR).bond();
            helper.assertTrue(bond >= 3 && bond <= 6, "five blocks made it " + bond + " fonder");
            Rides.grow(player, RideKind.BOAR, Ride.bondOf(2) - bond - 1);
            helper.assertTrue(body.hearts() == 1 && !told(player, "hearts"), "a heart too soon");
            Rides.grow(player, RideKind.BOAR, 1);
            helper.assertTrue(body.hearts() == 2 && told(player, "hearts") && body.fullSpeed() > slow && body.getMaxHealth() > frail, "no second heart");
            Rides.grow(player, RideKind.BOAR, 1_000_000);
            Ride ride = Rides.record(player).ride(RideKind.BOAR);
            helper.assertTrue(ride.hearts() == Ride.MOST_HEARTS && ride.bond() == Ride.bondOf(Ride.MOST_HEARTS) && body.hearts() == Ride.MOST_HEARTS && told(player, "hearts.most"), "no five hearts: " + ride);
            helper.assertTrue(body.fullSpeed() < slow * 1.25, "it runs " + body.fullSpeed());
        }).thenSucceed();
    }

    /** No player's blow, fall or wall harms it; what else strikes it does, and hurt too much it runs home, rests, and is well again. */
    @GameTest(template = "field")
    public static void itNeverDies(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        ServerLevel level = helper.getLevel();
        Husk foe = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(12.5, 2.0, 12.5));
        helper.assertTrue(!body.hurt(level.damageSources().playerAttack(player), 50.0F) && !body.hurt(level.damageSources().fall(), 50.0F) && !body.hurt(level.damageSources().inWall(), 50.0F)
                && !body.hurt(level.damageSources().drown(), 50.0F) && body.getHealth() == body.getMaxHealth(), "it is harmed by what should not");
        helper.assertTrue(body.hurt(level.damageSources().mobAttack(foe), 10.0F) && body.getHealth() < body.getMaxHealth(), "nothing harms it");
        float hurt = body.getHealth();
        ItemStack apples = new ItemStack(Items.APPLE, 2);
        touch(player, body, apples);
        helper.assertTrue(body.getHealth() > hurt && apples.getCount() == 1 && !player.isPassenger(), "an apple does it no good");
        // Sent home and called again it is no better for it.
        float whole = body.getHealth();
        Rides.sendHome(player);
        Rides.call(player, RideKind.BOAR);
        body = Rides.bodyOf(player);
        helper.assertTrue(body.getHealth() == whole && whole < body.getMaxHealth(), "the way home healed it: " + whole + ", then " + body.getHealth());
        player.startRiding(body);
        body.invulnerableTime = 0;
        body.hurt(level.damageSources().mobAttack(foe), 1000.0F);
        helper.assertTrue(body.isRemoved() && !player.isPassenger() && told(player, "hurt") && Rides.record(player).has(RideKind.BOAR) && Rides.record(player).company() == null, "it is not home");
        Rides.whistle(player);
        helper.assertTrue(Rides.bodyOf(player) == null && told(player, "rests"), "it comes before it has rested");
        Ride tired = Rides.record(player).ride(RideKind.BOAR);
        long most = BleachConfig.get(BleachConfig.RIDE_REST) * 20L, now = level.getGameTime();
        helper.assertTrue(tired.rests(now, most) > most - 20L && tired.rests(now + most, most) == 0L && tired.rests(now - 2L * most, most) == 0L, "it rests " + tired.rests(now, most));
        Rides.setHearts(player, RideKind.BOAR, 1);
        helper.assertTrue(Rides.call(player, RideKind.BOAR) == null && Rides.bodyOf(player).getHealth() == Rides.bodyOf(player).getMaxHealth(), "it is not well again");
        // A wild one is nobody's to hurt.
        RideBeast wild = RideBeast.loose(level, RideKind.BOAR, helper.absoluteVec(new Vec3(11.5, 2.0, 4.5)));
        helper.assertTrue(!wild.hurt(level.damageSources().mobAttack(foe), 50.0F) && !wild.hurt(level.damageSources().playerAttack(player), 50.0F), "a wild one is hunted");
        wild.discard();
        helper.succeed();
    }

    /** What is saved comes back as it was, one of an unknown kind and a broken one too; and it is kept through death. */
    @GameTest(template = "field")
    public static void noRideIsLost(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 4.5, 4.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        ItemStack dye = new ItemStack(Items.LIME_DYE, 2), tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Bonnie"));
        touch(player, body, dye);
        touch(player, body, tag);
        helper.assertTrue(dye.getCount() == 1 && tag.isEmpty() && !player.isPassenger() && body.cloth() == (DyeColor.LIME.getTextureDiffuseColor() & 0xFFFFFF) && body.getName().getString().equals("Bonnie"), "no new cloth, or no name");
        helper.assertTrue(Rides.rename(player, RideKind.BOAR, " \u00a7 ") != null, "it may be called nothing");
        RideRecord record = Rides.record(player);
        helper.assertTrue(RideRecord.CODEC.parse(NbtOps.INSTANCE, RideRecord.CODEC.encodeStart(NbtOps.INSTANCE, record).getOrThrow()).getOrThrow().equals(record), "it comes back otherwise: " + record);
        RideRecord later = RideRecord.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"out\": \"dragon\", \"spot\": 5, \"rides\": {\"dragon\": {\"name\": \"Smoke\", \"bond\": 77}, \"boar\": {\"name\": 5, \"bond\": \"much\", \"hat\": true}}}")).getOrThrow();
        helper.assertTrue(later.rides().get("dragon").bond() == 77 && later.kinds().equals(List.of(RideKind.BOAR)) && later.company() == null && later.spot().isEmpty() && later.ride(RideKind.BOAR).hearts() == 1, "read as " + later);
        ServerPlayer copy = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "again"));
        copy.restoreFrom(player, false);
        helper.assertTrue(Rides.record(copy).equals(record), "death took it: " + Rides.record(copy));
        helper.succeed();
    }

    /**
     * Wild ones come only to who has none of a kind that lives there, to the unaware too, and none with the config or the game rule off.
     * They show themselves 12 to 24 blocks off, which is beyond the field: where its corner is a chunk's too, none of the ground there ticks by itself.
     */
    @GameTest(template = "field", batch = "wildRides", timeoutTicks = 600)
    public static void wildRidesComeToWhoHasNone(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(7.5, 2.0, 7.5)), near = FriendsTests.soul(helper, 12.5, 12.5), has = FriendsTests.soul(helper, 3.5, 12.5);
        HollowBaitTests.forceAround(helper.getLevel(), player.position(), 24.0);
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, HollowBaitTests.allTicking(helper.getLevel(), player.position(), 24.0), "the ground about the field never ticks")).thenExecute(() -> {
            player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 5.0F));
            helper.assertTrue(WildRides.strangers(player).equals(List.of(RideKind.BOAR)), "here live " + WildRides.strangers(player));
            double lonely = WildRides.chance(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
            helper.assertTrue(WildRides.chance(player) > lonely * 2.0, "an apple lures none");
            Rides.befriend(has, RideKind.BOAR, null);
            GameRules.BooleanValue spawning = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
            boolean before = spawning.get();
            try {
                spawning.set(false, helper.getLevel().getServer());
                helper.assertTrue(WildRides.come(player) == null, "one came though nothing spawns");
                spawning.set(true, helper.getLevel().getServer());
                KidoTests.withConfig(BleachConfig.RIDES, false, () -> helper.assertTrue(WildRides.come(player) == null && Rides.call(has, RideKind.BOAR) != null, "one came though there are none"));
                KidoTests.withConfig(BleachConfig.RIDE_MINUTES, 0.0, () -> helper.assertTrue(WildRides.chance(player) == 0.0, "they come though the config says never"));
                RideBeast wild = null;
                for (int i = 0; i < 20 && wild == null; i++) {
                    wild = WildRides.come(player);
                }
                helper.assertTrue(wild != null && wild.isWild() && wild.kind() == RideKind.BOAR && told(player, "near") && told(near, "near") && !told(has, "near"), "none came, or the wrong ones were told: " + wild);
                helper.assertTrue(WildRides.come(player) == null, "a second came");
                wild.discard();
                Rides.befriend(player, RideKind.BOAR, null);
                helper.assertTrue(WildRides.strangers(player).isEmpty() && WildRides.come(player) == null && WildRides.chance(player) < lonely * 5.0, "more come though it has one");
            } finally {
                spawning.set(before, helper.getLevel().getServer());
            }
        }).thenSucceed();
    }

    /** Who rides into a duel is let down first and has its beast back after, where it was left; and it is with no onlooker. */
    @GameTest(template = "field", timeoutTicks = 600)
    public static void noneIsRiddenIntoADuel(GameTestHelper helper) {
        ServerPlayer one = FriendsTests.soul(helper, 4.5, 4.5), two = FriendsTests.soul(helper, 4.5, 9.5);
        RideBeast body = beside(helper, one, RideKind.BOAR);
        helper.startSequence().thenWaitUntil(() -> DuelTests.free(helper)).thenExecute(() -> {
            one.startRiding(body);
            helper.assertTrue(Duel.begin(one, two), "no duel: " + Duel.refusal(one) + ", " + Duel.refusal(two));
        }).thenIdle(Rides.LOOK_TICKS + 2).thenExecute(() -> {
            helper.assertTrue(Duel.isGuest(one) && !one.isPassenger() && Rides.bodyOf(one) == null && body.isRemoved() && Rides.call(one, RideKind.BOAR) != null, "it rides in a duel");
            XcutionGame.leave(two);
        }).thenWaitUntil(() -> helper.assertTrue(!Duel.isGuest(one) && Rides.bodyOf(one) != null && Rides.bodyOf(one).level() == helper.getLevel(), "it is not back from the duel")).thenExecute(() -> {
            one.setGameMode(GameType.SPECTATOR);
            Rides.look(one);
            helper.assertTrue(Rides.bodyOf(one) == null && Rides.call(one, RideKind.BOAR) != null, "it is with an onlooker");
            one.setGameMode(GameType.SURVIVAL);
            Rides.look(one);
            helper.assertTrue(Rides.bodyOf(one) != null, "it is not back");
        }).thenSucceed();
    }

    /** Three sit on an eel, one behind the other along its body, and it is fast on sand alone. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void threeRideAnEel(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 8.5, 4.5), second = FriendsTests.soul(helper, 4.5, 8.5), third = FriendsTests.soul(helper, 8.5, 8.5), fourth = FriendsTests.soul(helper, 12.5, 8.5);
        for (int x = 4; x < 14; x++) {
            for (int z = 2; z < 14; z++) {
                // Sand falls with nothing under it.
                helper.setBlock(x, 0, z, Blocks.STONE);
                helper.setBlock(x, 1, z, x < 9 ? Blocks.SAND : Blocks.STONE);
            }
        }
        RideEel eel = (RideEel) beside(helper, player, RideKind.EEL);
        Vec3 start = helper.absoluteVec(new Vec3(6.5, 2.0, 7.5));
        eel.moveTo(start.x, start.y, start.z, -90.0F, 0.0F);
        player.startRiding(eel);
        helper.startSequence().thenExecuteAfter(3, () -> {
            touch(second, eel, ItemStack.EMPTY);
            touch(third, eel, ItemStack.EMPTY);
            touch(fourth, eel, ItemStack.EMPTY);
            helper.assertTrue(eel.getPassengers().equals(List.of(player, second, third)) && told(fourth, "full"), "they sit otherwise: " + eel.getPassengers());
            // Its rider's own game finds the ground under it.
            eel.setOnGround(true);
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(player.distanceTo(second) > 0.7 && second.distanceTo(third) > 0.7 && player.distanceTo(third) > 1.5, "they sit in each other's laps");
            player.setSprinting(true);
            helper.assertTrue(Math.abs(eel.paceOf(player) - RideKind.EEL.speed()) < 0.01, "on sand it makes " + eel.paceOf(player) + " on " + eel.getBlockStateOn() + ", on ground " + eel.onGround() + " at " + helper.relativeVec(eel.position()));
            eel.moveTo(start.x + 5.0, start.y, start.z, -90.0F, 0.0F);
            eel.setOnGround(true);
        }).thenExecuteAfter(3, () -> helper.assertTrue(eel.paceOf(player) < RideKind.EEL.speed() * 0.6, "on stone it makes " + eel.paceOf(player))).thenSucceed();
    }

    /** In the air a ray holds on to its riders, whatever they do with the sneak key, and lets them off near the ground; gone in the air, it leaves them to sail down. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void nobodyFallsOffARay(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5), behind = FriendsTests.soul(helper, 4.5, 7.5);
        RideRay ray = (RideRay) beside(helper, player, RideKind.RAY);
        player.startRiding(ray);
        behind.startRiding(ray);
        Vec3 high = helper.absoluteVec(new Vec3(7.5, 8.0, 7.5)), low = helper.absoluteVec(new Vec3(7.5, 2.6, 7.5));
        ray.moveTo(high.x, high.y, high.z, 0.0F, 0.0F);
        ray.setOnGround(false);
        helper.startSequence().thenExecuteAfter(2, () -> {
            helper.assertTrue(ray.isNoGravity() && ray.getGravity() == 0.0, "a server would throw its rider out for floating");
            player.setShiftKeyDown(true);
            behind.setShiftKeyDown(true);
        }).thenExecuteAfter(5, () -> {
            helper.assertTrue(player.getVehicle() == ray && behind.getVehicle() == ray && ray.holdsOn(), "they fell off");
            ray.moveTo(low.x, low.y, low.z, 0.0F, 0.0F);
            ray.setOnGround(false);
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(!player.isPassenger() && !behind.isPassenger(), "they can't get off");
            player.setShiftKeyDown(false);
            behind.setShiftKeyDown(false);
            player.startRiding(ray);
            behind.startRiding(ray);
            ray.moveTo(high.x, high.y, high.z, 0.0F, 0.0F);
            ray.setOnGround(false);
            Rides.goesHome(ray, true);
            helper.assertTrue(ray.isRemoved() && !player.isPassenger() && player.hasEffect(MobEffects.SLOW_FALLING) && behind.hasEffect(MobEffects.SLOW_FALLING), "they fall like stones");
        }).thenSucceed();
    }

    /** A fight frightens a ray for a while, whoever strikes whom; and it goes to no island of the Soul King Palace. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aFightFrightensARay(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
        RideRay ray = (RideRay) beside(helper, player, RideKind.RAY);
        player.startRiding(ray);
        Husk foe = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(12.5, 2.0, 12.5));
        helper.assertFalse(ray.fliesLow(), "it is afraid of nothing");
        foe.hurt(helper.getLevel().damageSources().playerAttack(player), 2.0F);
        helper.startSequence().thenExecuteAfter(2, () -> helper.assertTrue(ray.fliesLow() && told(player, "low"), "it is not afraid as its friend strikes")).thenExecuteAfter(110, () -> {
            helper.assertFalse(ray.fliesLow(), "it is still afraid");
            player.hurt(helper.getLevel().damageSources().mobAttack(foe), 1.0F);
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(ray.fliesLow(), "it is not afraid as its friend is struck");
            ServerLevel palace = helper.getLevel().getServer().getLevel(BleachWorlds.REIOKYU);
            helper.assertTrue(palace != null && !RideKind.RAY.goesTo(palace) && RideKind.BOAR.goesTo(palace) && RideKind.RAY.goesTo(helper.getLevel()), "it flies about the palace");
        }).thenSucceed();
    }

    /** Whose friend is taken off a ray in the air sails down with it; and a low roof hurts nobody that rides. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aGuestSailsDownAlone(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5), behind = FriendsTests.soul(helper, 4.5, 7.5);
        RideRay ray = (RideRay) beside(helper, player, RideKind.RAY);
        player.startRiding(ray);
        behind.startRiding(ray);
        Vec3 high = helper.absoluteVec(new Vec3(7.5, 8.0, 7.5));
        ray.moveTo(high.x, high.y, high.z, 0.0F, 0.0F);
        ray.setOnGround(false);
        float whole = behind.getHealth();
        helper.assertFalse(behind.hurt(helper.getLevel().damageSources().inWall(), 1.0F) || behind.getHealth() < whole, "a roof hurts one that rides");
        helper.startSequence().thenExecuteAfter(2, () -> {
            player.stopRiding();
            helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING), "its friend falls");
        }).thenExecuteAfter(3, () -> helper.assertTrue(!behind.isPassenger() && behind.hasEffect(MobEffects.SLOW_FALLING), "the guest falls")).thenSucceed();
    }

    /** Set down with its back to a wall, an eel lies along it. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void anEelLiesClearOfAWall(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
        RideEel eel = (RideEel) beside(helper, player, RideKind.EEL);
        for (int z = 2; z < 14; z++) {
            helper.setBlock(5, 2, z, Blocks.STONE);
            helper.setBlock(5, 3, z, Blocks.STONE);
        }
        // Its trail begins anew more than five blocks off.
        eel.setNoAi(true);
        Vec3 far = helper.absoluteVec(new Vec3(13.5, 2.0, 7.5)), there = helper.absoluteVec(new Vec3(7.0, 2.0, 7.5));
        eel.moveTo(far.x, far.y, far.z, -90.0F, 0.0F);
        helper.startSequence().thenExecuteAfter(2, () -> eel.moveTo(there.x, there.y, there.z, -90.0F, 0.0F)).thenExecuteAfter(2, () -> {
            for (int back = 1; back <= 4; back++) {
                helper.assertTrue(helper.relativeVec(eel.behind(back, 1.0F)).x > 6.0, "its body is in the wall: " + helper.relativeVec(eel.behind(back, 1.0F)));
            }
        }).thenSucceed();
    }

    /** The page shows what there is as it is, over the wire too, and does what is pressed on it; and each great deed with them is an advancement. */
    @GameTest(template = "field", timeoutTicks = 100)
    public static void thePageShowsAndCallsThem(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
        Rides.befriend(player, RideKind.EEL, null);
        helper.assertTrue(Milestones.has(player, Milestones.RIDE) && !Milestones.has(player, Milestones.RIDE_ALL), "the first is no advancement");
        RidePage.act(player, RidePage.Act.RENAME, RideKind.EEL, "Spaghetti");
        RidePage.Board board = RidePage.of(player, Optional.of(Component.literal("no")));
        RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        RidePage.Board.STREAM_CODEC.encode(wire, board);
        RidePage.Board come = RidePage.Board.STREAM_CODEC.decode(wire);
        wire.release();
        helper.assertTrue(come.cards().size() == RideKind.values().length && come.cards().get(RideKind.EEL.ordinal()).ride().orElseThrow().name().equals("Spaghetti")
                && come.cards().get(RideKind.BOAR.ordinal()).ride().isEmpty() && come.out().isEmpty() && come.said().isPresent(), "the page came back as " + come);
        RidePage.act(player, RidePage.Act.CALL, RideKind.BOAR, "");
        helper.assertTrue(RidePage.of(player, Optional.empty()).out().isEmpty(), "one it has not comes");
        RidePage.act(player, RidePage.Act.CALL, RideKind.EEL, "");
        helper.assertTrue(RidePage.of(player, Optional.empty()).out().equals(Optional.of(RideKind.EEL)) && Rides.bodyOf(player) != null, "the eel does not come");
        RidePage.act(player, RidePage.Act.HOME, RideKind.EEL, "");
        helper.assertTrue(RidePage.of(player, Optional.empty()).out().isEmpty() && Rides.bodyOf(player) == null, "the eel does not go home");
        Rides.befriend(player, RideKind.BOAR, null);
        Rides.befriend(player, RideKind.RAY, null);
        helper.assertTrue(Milestones.has(player, Milestones.RIDE_ALL) && !Milestones.has(player, Milestones.RIDE_BEST), "one of each is no advancement");
        Rides.setHearts(player, RideKind.BOAR, Ride.MOST_HEARTS - 1);
        Rides.grow(player, RideKind.BOAR, Ride.bondOf(Ride.MOST_HEARTS) - Ride.bondOf(Ride.MOST_HEARTS - 1));
        helper.assertTrue(Milestones.has(player, Milestones.RIDE_BEST), "the last heart is no advancement");
        helper.succeed();
    }

    /** Whoever left the game in the saddle sits in it as it comes back at once, on each kind as high as it sat: not in the ground, nor dropped from it. */
    @GameTest(template = "field")
    public static void eachIsUnderItsRiderAgain(GameTestHelper helper) {
        for (RideKind kind : RideKind.values()) {
            ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
            RideBeast body = beside(helper, player, kind);
            player.startRiding(body);
            Vec3 sat = player.position();
            double feet = body.getY();
            Rides.look(player);
            Rides.leaves(player);
            helper.assertTrue(!player.isPassenger() && Rides.bodyOf(player) == null && player.position().distanceTo(sat) < 0.01, "off a " + kind + " it is saved elsewhere than it sat: " + helper.relativeVec(player.position()));
            Rides.look(player);
            helper.assertTrue(Rides.rides(player) && Math.abs(Rides.bodyOf(player).getY() - feet) < 0.05 && player.position().distanceTo(sat) < 3.5,
                    "a " + kind + " stood at " + feet + " and is at " + (Rides.bodyOf(player) == null ? "home" : Rides.bodyOf(player).getY()));
            Rides.putAway(player);
        }
        helper.succeed();
    }

    /** None tramples a garden, whoever sits on it and however high it jumps; a horse does. */
    @GameTest(template = "field")
    public static void noneTramplesAGarden(GameTestHelper helper) {
        BlockPos field = new BlockPos(7, 1, 7);
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 7.5);
        for (RideKind kind : RideKind.values()) {
            helper.setBlock(field, Blocks.FARMLAND);
            RideBeast body = beside(helper, player, kind);
            player.startRiding(body);
            land(helper, field, body);
            helper.assertBlockPresent(Blocks.FARMLAND, field);
            Rides.putAway(player);
        }
        land(helper, field, helper.spawn(EntityType.HORSE, new Vec3(7.5, 2.0, 7.5)));
        helper.assertBlockPresent(Blocks.DIRT, field);
        helper.succeed();
    }

    /** Who rides into a portal stays where it is, and is told why. */
    @GameTest(template = "field")
    public static void aPortalTellsTheRiderToGetOff(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 7.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        player.startRiding(body);
        helper.setBlock(BlockPos.containing(helper.relativeVec(body.position())), Blocks.END_PORTAL);
        body.tickCount = 20;
        body.move(MoverType.SELF, new Vec3(0.01, 0.0, 0.0));
        helper.assertTrue(TestPlayers.actionBar(player).stream().anyMatch(line -> GateTests.says(line, "message.bleach.ride.portal", -1)), "the rider is not told");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(player.getVehicle() == body && body.isAlive() && player.level() == helper.getLevel(), "the portal took it");
            Rides.putAway(player);
            helper.succeed();
        });
    }

    /** It comes down on this from three blocks up. */
    private static void land(GameTestHelper helper, BlockPos on, Entity one) {
        BlockPos at = helper.absolutePos(on);
        helper.getBlockState(on).getBlock().fallOn(helper.getLevel(), helper.getBlockState(on), at, one, 3.0F);
    }

    /** One taken out of the saddle to another place is not put back in it there, also if the land its beast stood in is let go at once. */
    @GameTest(template = "field")
    public static void whoIsTakenElsewhereStandsThere(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 7.5, 7.5);
        RideBeast body = beside(helper, player, RideKind.BOAR);
        player.startRiding(body);
        Rides.look(player);
        helper.assertTrue(Rides.record(player).riding(), "it is not noted down that it rides");
        player.stopRiding();
        body.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        Rides.look(player);
        helper.assertTrue(!player.isPassenger(), "it is back in the saddle");
        Rides.putAway(player);
        helper.succeed();
    }
}
