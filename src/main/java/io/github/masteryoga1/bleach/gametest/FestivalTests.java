package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.block.GoldfishBowlBlockEntity;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.FestivalCounter;
import io.github.masteryoga1.bleach.entity.FestivalProp;
import io.github.masteryoga1.bleach.entity.RideBeast;
import io.github.masteryoga1.bleach.entity.StallKeeper;
import io.github.masteryoga1.bleach.entity.TownFolk.Person;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.festival.FestivalGame;
import io.github.masteryoga1.bleach.festival.FestivalGame.Shot;
import io.github.masteryoga1.bleach.festival.FestivalGame.Target;
import io.github.masteryoga1.bleach.festival.FestivalMark;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.festival.FestivalPlan;
import io.github.masteryoga1.bleach.festival.FestivalRound;
import io.github.masteryoga1.bleach.festival.FestivalStalls;
import io.github.masteryoga1.bleach.festival.FestivalThing;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.ride.RideKind;
import io.github.masteryoga1.bleach.soul.ShinigamiEvents;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulOffer;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.world.KarakuraFolk;
import io.github.masteryoga1.bleach.world.KarakuraFolk.Post;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The festival by Karakura Town's river: where it stands, when it is, what it does for who comes, and that nothing of it stays. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FestivalTests {
    private FestivalTests() {
    }

    /** In the town as it is built, every stall has ground and room, none stands in another, and who comes has a floor to stand on. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void everyStallHasRoomByTheRiver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = KarakuraTests.land(4);
        KarakuraTests.lay(level, corner);
        List<String> wrong = new ArrayList<>();
        List<FestivalPlan.Spot> solid = FestivalPlan.SPOTS.stream().filter(spot -> spot.thing().solid()).toList();
        for (FestivalPlan.Spot spot : FestivalPlan.SPOTS) {
            if (!Festival.free(level, spot, corner)) {
                wrong.add(spot.name() + " has no room");
            }
        }
        for (FestivalPlan.Spot one : solid) {
            solid.stream().filter(other -> other != one && room(one).inflate(1.0).intersects(room(other))).forEach(other -> wrong.add(one.name() + " stands by " + other.name()));
        }
        FestivalPlan.LIGHTS.stream().filter(light -> !level.getBlockState(corner.offset(light)).isAir()).forEach(light -> wrong.add("no light fits in " + light));
        Map<String, Vec3> places = new TreeMap<>();
        for (Person person : Person.values()) {
            Post post = FestivalPlan.post(person);
            if (post != null) {
                places.put(person.toString(), post.at());
            }
        }
        helper.assertTrue(places.size() == 8, "of them come to it: " + places.keySet());
        RandomSource random = RandomSource.create(7);
        for (int each = 0; each < 1000; each++) {
            BlockPos to = FestivalPlan.somewhere(random);
            places.put("a walk to " + to.toShortString(), Vec3.atBottomCenterOf(to));
        }
        FestivalPlan.ways().forEach(way -> places.put("a way from " + way.toShortString(), Vec3.atBottomCenterOf(way)));
        places.forEach((who, at) -> {
            Vec3 there = Vec3.atLowerCornerOf(corner).add(at);
            AABB body = new AABB(there.x - 0.3, there.y + 0.5, there.z - 0.3, there.x + 0.3, there.y + 1.9, there.z + 0.3);
            if (!level.getBlockState(BlockPos.containing(there).below()).blocksMotion() || !level.noBlockCollision(null, body)) {
                wrong.add(who + " cannot stand");
            }
            solid.stream().filter(spot -> room(spot).move(Vec3.atLowerCornerOf(corner)).intersects(body)).forEach(spot -> wrong.add(who + " stands in " + spot.name()));
        });
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(14).toList());
        helper.succeed();
    }

    private static AABB room(FestivalPlan.Spot spot) {
        return spot.thing().room(spot.at().x, spot.at().y, spot.at().z, spot.yaw());
    }

    /** One every fourth evening, one more for who calls, none twice on a day; and a world remembers all of it. */
    @GameTest(template = "empty")
    public static void festivalKeepsItsDays(GameTestHelper helper) {
        FestivalMark mark = new FestivalMark();
        List<Long> days = new ArrayList<>();
        for (long day = 0; day < 12; day++) {
            if (Festival.isOn(mark, day)) {
                days.add(day);
            }
        }
        helper.assertTrue(days.equals(List.of(2L, 6L, 10L)), "it is on the days " + days);
        mark.call(3);
        helper.assertTrue(Festival.isOn(mark, 3) && !Festival.isOn(mark, 4) && !mark.on(), "nobody came who was called");
        mark.begin(-500, true);
        FestivalMark read = FestivalMark.load(mark.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(read.on() && read.began() == -500 && read.forced() && Festival.isOn(read, 3), "a world that is saved forgets it");
        read.end(3, 700);
        helper.assertTrue(read.endedWithin(Festival.HOMEWARD, 700) && read.endedWithin(Festival.HOMEWARD, 699 + Festival.HOMEWARD) && !read.endedWithin(Festival.HOMEWARD, 700 + Festival.HOMEWARD) && !mark.endedWithin(Festival.HOMEWARD, 700),
                "there is no quiet minute after it, or it goes on");
        helper.assertTrue(!read.on() && !read.forced() && !Festival.isOn(read, 3) && Festival.isOn(read, 6), "there are two on one day");
        FestivalMark old = FestivalMark.load(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(!old.on() && !Festival.isOn(old, 0) && Festival.isOn(old, 2), "a world of before has a strange one");
        helper.succeed();
    }

    /**
     * What the stalls sell costs something and is something, and everything said there, the keepers' calls too, has
     * words.
     */
    @GameTest(template = "empty")
    public static void festivalStallsSellForEmeralds(GameTestHelper helper) {
        for (FestivalThing stall : List.of(FestivalThing.FOOD, FestivalThing.FIREWORKS)) {
            List<MerchantOffer> offers = FestivalCounter.offers(stall);
            helper.assertTrue(offers.size() == (stall == FestivalThing.FOOD ? 6 : 15), stall + " sells " + offers.size() + " things");
            for (MerchantOffer offer : offers) {
                helper.assertTrue(offer.getCostA().is(Items.EMERALD) && !offer.getResult().isEmpty() && !offer.isOutOfStock(), stall + " gives " + offer.getResult() + " for " + offer.getCostA());
            }
        }
        List<String> keys = new ArrayList<>(List.of("container.bleach.festival.food", "container.bleach.festival.fireworks", "container.bleach.festival.prizes", "title.bleach.festival.go", "tooltip.bleach.festival_mask", "title.bleach.festival", "title.bleach.festival.sub", "tooltip.bleach.festival_poster",
                "commands.bleach.festival.start", "commands.bleach.festival.finale", "commands.bleach.festival.stop"));
        for (String line : List.of("begins", "ends", "tonight", "welcome", "welcome.spirit", "finale", "treat", "no_town", "already", "not_on", "trouble", "planned.tonight", "planned.tomorrow", "called.tonight", "called.tomorrow",
                "news.on", "news.great", "news.over", "news.none", "news.tonight", "news.tomorrow", "news.days", "game.done", "game.together", "game.best", "game.none", "game.elsewhere", "game.left", "game.wait")) {
            keys.add("message.bleach.festival." + line);
        }
        for (FestivalGame game : FestivalGame.values()) {
            keys.addAll(List.of("container.bleach.festival." + game.key(), "message.bleach.festival.game.how." + game.key(), "message.bleach.festival.game.bar." + game.key()));
        }
        for (FestivalThing thing : FestivalThing.values()) {
            if (FestivalStalls.calls(thing)) {
                IntStream.rangeClosed(1, FestivalStalls.CALLS)
                        .forEach(line -> keys.add(FestivalStalls.callKey(thing, line)));
            }
        }
        keys.add(FestivalStalls.PRIZE_KEEPER);
        helper.assertTrue(FestivalStalls.calls(FestivalThing.FOOD) && FestivalStalls.calls(FestivalThing.DRUM)
                && !FestivalStalls.calls(FestivalThing.GOLDFISH) && !FestivalStalls.calls(FestivalThing.GATE),
                "the wrong keepers call out");
        List<String> missing = keys.stream().filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    /** In every round of every game all that is to be hit can be hit from before the stall, and is enough for the most tickets. */
    @GameTest(template = "empty")
    public static void festivalGamesCanBeWon(GameTestHelper helper) {
        // Where a grown player's eyes are, a step before the counter.
        Vec3 eye = new Vec3(0.3, 1.62, 1.95);
        for (FestivalGame game : FestivalGame.values()) {
            for (int seed = 0; seed < 60; seed++) {
                List<Target> targets = game.targets(seed);
                helper.assertTrue(targets.size() >= 15 && targets.size() <= 60 && targets.equals(game.targets(seed)), game + " " + seed + " has " + targets.size() + " things, or others each time");
                int all = 0, unseen = 0;
                for (int i = 0; i < targets.size(); i++) {
                    Target target = targets.get(i);
                    int time = Math.max(0, (target.from() + target.until()) / 2);
                    Vec3 at = game.place(target, time);
                    helper.assertTrue(Math.abs(at.x) < 2.2 && at.y > 0.5 && at.y < 2.5 && at.z > -1.0 && at.z < 1.4, game + " has something at " + at);
                    Shot shot = game.shoot(targets, 0L, eye, at.subtract(eye).normalize(), time, time);
                    helper.assertTrue(shot != null, game + " " + seed + ": a good aim at " + i + " misses");
                    // What swims under another is caught once that one is gone.
                    unseen += shot.target() == i ? 0 : 1;
                    helper.assertTrue(game.shoot(targets, 1L << i, eye, at.subtract(eye).normalize(), time, time) == null || game.shoot(targets, 1L << i, eye, at.subtract(eye).normalize(), time, time).target() != i, "one is hit twice");
                    all += Math.max(0, game.worth(target.kind()));
                    for (Target other : targets) {
                        helper.assertTrue(game != FestivalGame.BOP || other == target || other.a() != target.a() || other.until() < target.from() || other.from() > target.until(), "two look out of one hole in round " + seed);
                    }
                }
                helper.assertTrue(unseen < targets.size() / 3 && game.tickets(all) == FestivalGame.MOST_TICKETS, game + " " + seed + " has only " + all + " points, and " + unseen + " one cannot aim at");
                helper.assertTrue(game.shoot(targets, 0L, eye, new Vec3(0.0, 1.0, 0.0), 0, 20) == null && game.shoot(targets, 0L, eye, new Vec3(0.0, 0.0, 1.0), 0, 20) == null, "who looks away hits something");
            }
            helper.assertTrue(game.tickets(0) == 0 && game.tickets(1) == 1 && game.tickets(1000) == FestivalGame.MOST_TICKETS, game + " gives " + game.tickets(0) + " for nothing");
        }
        helper.succeed();
    }

    /** Two at one stall: each has points and corks of their own, what one hits is gone for both, and both get a ticket more for the company. */
    @GameTest(template = "field", batch = "festival_games", timeoutTicks = 300)
    public static void festivalGameIsPlayedTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FestivalMark mark = FestivalMark.get(level);
        mark.begin(level.getGameTime(), true);
        Vec3 at = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        FestivalProp stall = FestivalProp.of(ModEntities.FESTIVAL_PROP.get(), level, FestivalThing.CORKS, at.x, at.y, at.z, 90.0F);
        level.addFreshEntity(stall);
        ServerPlayer good = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(5.9, 2.0, 8.3)), bad = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(5.9, 2.0, 7.0));
        for (ServerPlayer player : List.of(good, bad)) {
            player.setNoGravity(true);
        }
        bad.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0.0, 9.0, 0.0));
        // The worse of the two is the first of the round.
        FestivalStalls.use(bad, stall);
        FestivalStalls.use(good, stall);
        FestivalRound round = stall.round();
        check(helper, mark::forget, round != null && round.points(good) == 0 && round.points(bad) == 0 && stall.begins() > level.getGameTime(), "nobody plays");
        FestivalStalls.use(good, stall);
        int[] aimed = {0};
        helper.onEachTick(() -> {
            if (!round.over() && level.getGameTime() >= stall.begins() && level.getGameTime() % 5 == 0) {
                List<Target> targets = round.targets();
                int time = (int) (level.getGameTime() - stall.begins()) + 1;
                // One tin for the other one too, and then it looks at the sky.
                Vec3 tin = round.points(bad) > 0 ? null : FestivalGame.CORKS.place(targets.getFirst(), time);
                bad.lookAt(EntityAnchorArgument.Anchor.EYES, tin == null ? at.add(0.0, 9.0, 0.0) : stall.outside(tin));
                for (int i = targets.size() - 1; i >= 0; i--) {
                    Vec3 place = FestivalGame.CORKS.place(targets.get(i), time);
                    if ((stall.gone() >> i & 1L) == 0 && place != null) {
                        good.lookAt(EntityAnchorArgument.Anchor.EYES, stall.outside(place));
                        aimed[0]++;
                        break;
                    }
                }
                FestivalStalls.use(good, stall);
                FestivalStalls.use(bad, stall);
            }
        });
        helper.runAfterDelay(FestivalGame.READY + 80, () -> {
            int hits = Long.bitCount(stall.gone());
            int first = good.getInventory().countItem(ModItems.FESTIVAL_TICKET.get()), second = bad.getInventory().countItem(ModItems.FESTIVAL_TICKET.get());
            check(helper, mark::forget, round.over() && stall.round() == null && stall.begins() == 0L && hits == 0, "it goes on without corks, after " + aimed[0] + " shots");
            check(helper, mark::forget, round.points(good) >= 20 && round.points(bad) == 1 && first == 6 && second == 2, "for " + round.points(good) + " and " + round.points(bad) + " points there were " + first + " and " + second + " tickets");
            List<Object[]> bests = TestPlayers.chat(bad).stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                    .filter(line -> line.getKey().equals("message.bleach.festival.game.best")).map(TranslatableContents::getArgs).toList();
            check(helper, mark::forget, bests.size() == 1 && bests.getFirst()[1].equals(round.points(good)), "of one round " + bests.size() + " were the night's best");
            check(helper, mark::forget, Milestones.has(good, Milestones.FESTIVAL_GAME) && !Milestones.has(good, "festival_champion"), "the wrong deeds are noted down");
            Milestones.grant(good, Milestones.FESTIVAL_BEST + "goldfish");
            Milestones.grant(good, Milestones.FESTIVAL_BEST + "bop");
            check(helper, mark::forget, Milestones.has(good, "festival_champion"), "who won all three is no star");
            // One at a time, and who walks off is out of it.
            FestivalProp other = FestivalProp.of(ModEntities.FESTIVAL_PROP.get(), level, FestivalThing.BOP, at.x, at.y, at.z, 90.0F);
            level.addFreshEntity(other);
            FestivalStalls.use(good, stall);
            FestivalStalls.use(good, other);
            FestivalStalls.use(bad, other);
            check(helper, mark::forget, stall.round() != null && other.round() != null && other.round().points(good) == -1 && other.round().points(bad) == 0, "one plays at two stalls at once");
            FestivalRound walked = stall.round();
            FestivalStalls.use(bad, stall);
            check(helper, mark::forget, walked.points(bad) == -1, "another plays at two");
            good.setPos(good.getX() - 30.0, good.getY(), good.getZ());
            FestivalRound.look();
            check(helper, mark::forget, walked.over() && walked.points(good) == -1 && stall.begins() == 0L, "a round goes on without anybody");
            FestivalRound left = other.round();
            other.discard();
            check(helper, mark::forget, left.over() && other.round() == null, "a round goes on without its stall");
            FestivalStalls.use(bad, stall);
            check(helper, mark::forget, stall.round() == walked && walked.points(bad) == -1 && stall.begins() == 0L, "a button held down begins one round after the other");
            mark.forget();
            stall.discard();
            helper.succeed();
        });
    }

    /** Who plays at a stall is heard by it, whoever steps before it; who plays at none, or looks past it, is not. */
    @GameTest(template = "field")
    public static void festivalGameIsPlayedPastFriends(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        FestivalProp stall = FestivalProp.of(ModEntities.FESTIVAL_PROP.get(), level, FestivalThing.BOP, at.x, at.y, at.z, 90.0F);
        level.addFreshEntity(stall);
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.9, 2.0, 8.0));
        helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), new Vec3(5.6, 2.0, 8.0)).setNoAi(true);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, stall.getBoundingBox().getCenter());
        helper.assertTrue(FestivalProp.behindOthers(player, true) == null && FestivalProp.behindOthers(player, false) == stall, "one plays who never began, or cannot begin");
        stall.show(level.getGameTime(), 1);
        stall.handleEntityEvent(FestivalProp.PLAYED);
        helper.assertTrue(FestivalProp.behindOthers(player, true) == stall, "a friend in between takes the click");
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(-9.0, 0.0, 0.0));
        helper.assertTrue(FestivalProp.behindOthers(player, true) == null, "one plays with its back to the stall");
        player.lookAt(EntityAnchorArgument.Anchor.EYES, stall.getBoundingBox().getCenter());
        player.setPos(player.position().add(-2.0, 0.0, 0.0));
        helper.assertTrue(FestivalProp.behindOthers(player, true) == null, "one plays from further off than it can reach");
        player.setPos(player.position().add(2.0, 0.0, 0.0));
        stall.handleEntityEvent(FestivalProp.LEFT);
        helper.assertTrue(FestivalProp.behindOthers(player, true) == null, "one plays on when the round is over");
        // A hand held out past a friend is the stall's, but what one friend offers the other comes first.
        ServerPlayer friend = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(5.6, 2.0, 8.0));
        helper.assertTrue(player.interactOn(friend, InteractionHand.MAIN_HAND).consumesAction(), "a friend stands in the way of a hand");
        friend.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 200.0F));
        player.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 150.0F));
        helper.assertTrue(ShinigamiEvents.offer(friend, player, SoulOffer.Kind.POWER) && player.interactOn(friend, InteractionHand.MAIN_HAND).consumesAction()
                && ShinigamiEvents.pendingOffer(player) == null, "a stall takes the hand that accepts an offer");
        stall.discard();
        player.getInventory().clearContent();
        helper.assertTrue(player.interactOn(friend, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "a friend alone takes a hand");
        helper.succeed();
    }

    /** How often this player was told that a beast is somebody else's. */
    private static long refused(ServerPlayer player) {
        return TestPlayers.actionBar(player).stream().filter(line -> GateTests.says(line, "message.bleach.ride.not_yours", -1)).count();
    }

    /** A beast that somebody has left before a stall takes no hand that is held out to it; one's own does, and one that a friend sits on. */
    @GameTest(template = "field")
    public static void festivalStallIsReachedPastABeast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(8.0, 2.0, 8.0));
        ServerPlayer player = FriendsTests.soul(helper, 4.9, 8.0), friend = FriendsTests.soul(helper, 4.9, 12.0);
        RideBeast boar = RideBeast.of(friend, RideKind.BOAR, helper.absoluteVec(new Vec3(5.9, 2.0, 8.0)), 0.0F);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0.0, 1.0, 0.0));
        player.interactOn(boar, InteractionHand.MAIN_HAND);
        helper.assertTrue(refused(player) == 1L, "a friend's beast says nothing where no stall is");
        FestivalProp stall = FestivalProp.of(ModEntities.FESTIVAL_PROP.get(), level, FestivalThing.BOP, at.x, at.y, at.z, 90.0F);
        level.addFreshEntity(stall);
        helper.assertTrue(player.interactOn(boar, InteractionHand.MAIN_HAND).consumesAction() && refused(player) == 1L, "a friend's beast stands in the way of a hand");
        helper.assertTrue(boar.isNothingTo(player) && !boar.isNothingTo(friend), "it is nothing to its friend");
        friend.startRiding(boar);
        helper.assertFalse(boar.isNothingTo(player), "nobody can climb on behind its friend");
        stall.discard();
        helper.succeed();
    }

    /** Masks are worn, and the prizes cost tickets. */
    @GameTest(template = "empty")
    public static void festivalPrizesCostTickets(GameTestHelper helper) {
        List<MerchantOffer> offers = FestivalCounter.offers(FestivalThing.PRIZES);
        helper.assertTrue(offers.size() >= 2 + FestivalMask.values().length && offers.stream().allMatch(offer -> offer.getCostA().is(ModItems.FESTIVAL_TICKET) && !offer.getResult().isEmpty()), "the prizes are " + offers.size());
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(1.5, 2.0, 1.5));
        for (FestivalMask mask : FestivalMask.values()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.FESTIVAL_MASKS.get(mask).toStack());
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.FESTIVAL_MASKS.get(mask)), mask + " is not put on");
        }
        helper.succeed();
    }

    /** The lanterns hang and stand and are also made by hand; they and the bowl come off whole, and the bowl has its fish. */
    @GameTest(template = "empty")
    public static void festivalThingsStandAtHome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block block : List.of(ModBlocks.RED_FESTIVAL_LANTERN.get(), ModBlocks.WHITE_FESTIVAL_LANTERN.get(), ModBlocks.GOLDFISH_BOWL.get())) {
            level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(at, block.defaultBlockState());
            List<ItemStack> drops = Block.getDrops(level.getBlockState(at), level, at, level.getBlockEntity(at));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
        }
        helper.assertTrue(level.getBlockEntity(at) instanceof GoldfishBowlBlockEntity, "the bowl has no fish");
        level.setBlockAndUpdate(at.above(), Blocks.STONE.defaultBlockState());
        for (Block lantern : List.of(ModBlocks.RED_FESTIVAL_LANTERN.get(), ModBlocks.WHITE_FESTIVAL_LANTERN.get())) {
            BlockState hangs = lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
            helper.assertTrue(hangs.canSurvive(level, at) && hangs.getLightEmission(level, at) >= 14, lantern + " does not hang or shine");
            ItemStack dye = new ItemStack(lantern == ModBlocks.RED_FESTIVAL_LANTERN.get() ? Items.RED_DYE : Items.WHITE_DYE);
            CraftingInput table = CraftingInput.of(2, 2, List.of(new ItemStack(Items.PAPER), new ItemStack(Items.PAPER), dye, new ItemStack(Items.TORCH)));
            helper.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, table, level).map(recipe -> recipe.value().assemble(table, level.registryAccess())).filter(made -> made.is(lantern.asItem()) && made.getCount() == 2).isPresent(), lantern + " is not made by hand");
        }
        helper.succeed();
    }

    /**
     * One from its first tick to its last, in a batch of its own, as there is one in a world at a time: its stall stands with somebody
     * behind it, gives the first snack for nothing, nobody fights there, the great fireworks are seen, and then all of it is gone.
     */
    @GameTest(template = "field", batch = "festival", timeoutTicks = 300)
    public static void festivalComesAndGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos stall = helper.absolutePos(new BlockPos(12, 2, 8)), corner = stall.subtract(BlockPos.containing(FestivalPlan.SPOTS.get(1).at())), light = corner.offset(FestivalPlan.LIGHTS.get(1));
        for (BlockPos ground : BlockPos.betweenClosed(stall.offset(-3, -1, -3), stall.offset(2, -1, 3))) {
            level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 8.5));
        visitor.addItem(new ItemStack(Items.EMERALD, 3));
        FestivalMark mark = FestivalMark.get(level);
        KarakuraTown.found(level, corner);
        Runnable over = () -> {
            mark.forget();
            KarakuraTown.found(level, null);
        };
        try {
            helper.assertTrue(!Festival.near(visitor) && !WandenreichComing.busy(visitor) && Festival.age(level) == -1, "there is one before it begins");
            // The clock runs on through the other tests. Late on day 0 a call is for day 1, which no festival falls on by
            // itself (every fourth day, from day 2).
            level.setDayTime(Festival.LATEST + 4000);
            helper.assertTrue(Festival.call(visitor) == null && mark.called() >= 0 && Festival.call(visitor) != null, "nobody can call for one, or for two on a day");
            // One begun by a command on the evening of another is that one.
            long time = level.getDayTime();
            level.setDayTime(2 * 24000 + 12000);
            Festival.begin(level, corner, 0, true);
            Festival.end(level);
            boolean once = mark.held() == 2 && !Festival.isOn(mark, 2);
            level.setDayTime(time);
            helper.assertTrue(once, "a second one follows at once, as the last was on day " + mark.held());
            Festival.begin(level, corner, 0, true);
            Festival.set(level, corner);
            Festival.set(level, corner);
            List<FestivalProp> props = helper.getEntities(ModEntities.FESTIVAL_PROP.get()).stream().filter(prop -> prop.thing() == FestivalThing.FOOD).toList();
            List<StallKeeper> keepers = helper.getEntities(ModEntities.STALL_KEEPER.get());
            helper.assertTrue(props.size() == 1 && keepers.size() == 1 && keepers.getFirst().look() == TownLook.HAPPI_WOMAN, "there stand " + props + " and " + keepers);
            helper.assertTrue(level.getBlockState(light).is(ModBlocks.FESTIVAL_LIGHT), "no lantern shines at " + light + " but " + level.getBlockState(light));
            FestivalProp food = props.getFirst();
            helper.assertTrue(food.canBeCollidedWith() && food.getBoundingBox().getXsize() < food.getBoundingBox().getZsize() && food.getBoundingBox().contains(keepers.getFirst().position().add(0.0, 0.1, 0.0)),
                    "the stall is " + food.getBoundingBox() + " and its keeper at " + keepers.getFirst().position());
            helper.assertTrue(Festival.near(visitor) && WandenreichComing.busy(visitor) && TownTrouble.refusal(visitor) != null, "there may be a fight at it");
            helper.assertTrue(KarakuraFolk.post(Person.YUZU, level).place().equals("festival") && !KarakuraFolk.post(Person.RYUKEN, level).place().equals("festival"), "the wrong ones come to it");
            // On this night the living see who has no body.
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F));
            Citizen passer = helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), new Vec3(7.5, 2.0, 8.5));
            int heard = TestPlayers.chat(visitor).size();
            passer.answer(visitor);
            helper.assertTrue(TestPlayers.chat(visitor).size() == heard + 1, "a passer-by looks through a spirit");
            passer.discard();
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.HUMAN, 100.0F));
            int before = TestPlayers.chat(visitor).size();
            food.interact(visitor, InteractionHand.MAIN_HAND);
            FestivalStalls.use(visitor, food);
            // Its keeper called out once, though a hand was laid on it twice.
            List<String> lines = IntStream.rangeClosed(1, FestivalStalls.CALLS)
                    .mapToObj(line -> FestivalStalls.callKey(FestivalThing.FOOD, line)).toList();
            long calls = TestPlayers.chat(visitor).subList(before, TestPlayers.chat(visitor).size()).stream()
                    .filter(said -> said.getContents() instanceof TranslatableContents chat
                            && chat.getArgs().length == 2 && chat.getArgs()[0] instanceof Component name
                            && name.getString().equals(keepers.getFirst().getDisplayName().getString())
                            && chat.getArgs()[1] instanceof Component line
                            && line.getContents() instanceof TranslatableContents words
                            && lines.contains(words.getKey())).count();
            helper.assertTrue(calls == 1, "the snack stall's keeper called out " + calls + " times");
            int snacks = visitor.getInventory().countItem(ModItems.CANDY_APPLE.get()) + visitor.getInventory().countItem(ModItems.COTTON_CANDY.get()) + visitor.getInventory().countItem(ModItems.TAKOYAKI.get());
            helper.assertTrue(snacks == 1 && visitor.containerMenu != visitor.inventoryMenu, "for nothing there were " + snacks + " snacks, and the counter is " + visitor.containerMenu);
            visitor.closeContainer();
            helper.assertTrue(!food.hurt(level.damageSources().playerAttack(visitor), 100.0F) && !food.isRemoved(), "it can be broken");
        } catch (RuntimeException failed) {
            over.run();
            throw failed;
        }
        helper.onEachTick(() -> {
            if (mark.on()) {
                Festival.tick(level);
            }
        });
        helper.runAfterDelay(25, () -> {
            check(helper, over, Milestones.has(visitor, Milestones.FESTIVAL) && !Milestones.has(visitor, Milestones.FESTIVAL_FINALE), "who came has not come, or has seen what was not there yet");
            Festival.skipTo(level, Festival.FINALE + 600);
        });
        helper.runAfterDelay(50, () -> {
            check(helper, over, Festival.finale(level) && Milestones.has(visitor, Milestones.FESTIVAL_FINALE), "nobody saw the great fireworks");
            Festival.skipTo(level, Festival.END - 5);
        });
        helper.runAfterDelay(150, () -> {
            boolean gone = helper.getEntities(ModEntities.FESTIVAL_PROP.get()).isEmpty() && helper.getEntities(ModEntities.STALL_KEEPER.get()).isEmpty();
            check(helper, over, !Festival.on(level) && gone && level.getBlockState(light).is(Blocks.AIR), "of it is left: " + level.getBlockState(light) + (gone ? "" : " and a stall"));
            check(helper, over, Festival.near(visitor) && WandenreichComing.busy(visitor), "who goes home from it is set upon");
            over.run();
            helper.succeed();
        });
    }

    private static void check(GameTestHelper helper, Runnable over, boolean well, String why) {
        if (!well) {
            over.run();
        }
        helper.assertTrue(well, why);
    }
}
