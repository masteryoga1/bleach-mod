package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HuntMark;
import io.github.masteryoga1.bleach.hunt.Curio;
import io.github.masteryoga1.bleach.hunt.Hunt;
import io.github.masteryoga1.bleach.hunt.HuntLand;
import io.github.masteryoga1.bleach.hunt.HuntPage;
import io.github.masteryoga1.bleach.hunt.HuntPlace;
import io.github.masteryoga1.bleach.hunt.HuntRecord;
import io.github.masteryoga1.bleach.hunt.HuntStop;
import io.github.masteryoga1.bleach.hunt.HuntView;
import io.github.masteryoga1.bleach.hunt.Hunts;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.KidoLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.github.masteryoga1.bleach.world.SeireiteiPlan;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the treasure hunts ({@link Hunts}): that every clue has words and leads somewhere, and that alone and with friends each has its treasure once. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HuntTests {
    /** By itself: while it lasts the test's own world stands in for Hueco Mundo, for all who look it up. */
    static final String SANDS_HERE = "hunt_sands_here";

    private HuntTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, double x, double z, SoulState state) {
        ServerPlayer soul = FriendsTests.soul(helper, x, z);
        soul.setData(SoulAttachments.SOUL, ShinigamiTests.soul(state, 300.0F));
        return soul;
    }

    private static HuntStop at(GameTestHelper helper, int x, int z) {
        return new HuntStop("", helper.absolutePos(new BlockPos(x, 2, z)), 50, 1);
    }

    private static void click(ServerPlayer player, Hunt hunt) {
        hunt.mark().interact(player, InteractionHand.MAIN_HAND);
    }

    private static String key(Component words) {
        return words != null && words.getContents() instanceof TranslatableContents said ? said.getKey().substring(said.getKey().indexOf("hunt.") + 5) : null;
    }

    private static boolean told(Component words) {
        return words.getContents() instanceof TranslatableContents said && Language.getInstance().has(said.getKey());
    }

    /** Every place has a riddle and its answer, every land three treasures and a way to tell of steps. */
    @GameTest(template = "empty")
    public static void everyClueHasItsWords(GameTestHelper helper) {
        Set<String> names = new HashSet<>();
        for (HuntPlace place : HuntPlace.values()) {
            helper.assertTrue(told(place.riddle()) && told(place.answer()) && HuntPlace.of(place.key()) == place && names.add(place.key()), place + " has no words");
            if (place.land() == HuntLand.SOCIETY) {
                BlockPos at = place.at(helper.getLevel());
                helper.assertTrue(SeireiteiPlan.radius(at.getX(), at.getZ()) < SeireiteiPlan.SEIREITEI_RADIUS - 4, place + " lies outside the wall");
            }
        }
        for (HuntLand land : HuntLand.values()) {
            helper.assertTrue(told(land.title()) && land.curios().size() == 3, land + " has " + land.curios());
            for (int steps = 50; steps < 50 + HuntStop.TELLINGS; steps++) {
                HuntStop stop = new HuntStop("", BlockPos.ZERO, steps, 0);
                helper.assertTrue(told(stop.clue(land)) && !stop.riddle() && !stop.here(), "no words for " + steps + " steps in " + land);
            }
        }
        for (int way = 0; way < 8; way++) {
            helper.assertTrue(told(HuntStop.way(way)), "no word for way " + way);
        }
        for (int warmth = 0; warmth <= 5; warmth++) {
            helper.assertTrue(Language.getInstance().has("hud.bleach.hunt.warmth." + warmth), "no word for warmth " + warmth);
        }
        for (Curio curio : Curio.values()) {
            helper.assertTrue(Language.getInstance().has("tooltip.bleach.curio." + curio.getSerializedName()), curio + " has no words");
        }
        helper.assertTrue(HuntStop.looking(180.0F) == 0 && HuntStop.looking(-180.0F) == 0 && HuntStop.looking(-90.0F) == 2 && HuntStop.looking(0.0F) == 4 && HuntStop.looking(90.0F) == 6 && HuntStop.looking(-135.0F + 720.0F) == 1, "it looks the wrong way");
        int before = HuntView.HOTTEST + 1;
        for (double far : new double[]{0.0, 9.0, 20.0, 50.0, 100.0, 400.0, 5000.0}) {
            helper.assertTrue(HuntView.heat(far) < before, far + " off is no colder than nearer by");
            before = HuntView.heat(far);
        }
        helper.assertTrue(HuntView.warmth(HuntView.heat(3.0)) == 0 && HuntView.warmth(HuntView.heat(12.0)) == 1 && HuntView.warmth(HuntView.heat(25.0)) == 2 && HuntView.warmth(HuntView.heat(900.0)) == 5, "the words do not fit the heat");
        helper.succeed();
    }

    /** What is hidden at each place of the town lies out of doors, on the ground, about where it should. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void thePlacesOfTheTownAreOutOfDoors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = KarakuraTests.land(5);
        KarakuraTests.lay(level, corner);
        KarakuraTown.found(level, corner);
        try {
            StringBuilder wrong = new StringBuilder();
            for (HuntPlace place : HuntPlace.of(HuntLand.TOWN)) {
                BlockPos planned = place.at(level), at = Hunts.settle(level, planned);
                // The station has a roof over its platform, open to all sides.
                boolean open = true;
                for (int up = 1; up < (place == HuntPlace.STATION ? 2 : 30); up++) {
                    open &= level.getBlockState(at.above(up)).getCollisionShape(level, at.above(up)).isEmpty();
                }
                if (Math.max(Math.abs(at.getX() - planned.getX()), Math.abs(at.getZ() - planned.getZ())) > 2 || Math.abs(at.getY() - planned.getY()) > 1 || !open) {
                    wrong.append(place).append(" settles ").append(at.subtract(planned).toShortString()).append(open ? "; " : " under a roof; ");
                }
            }
            helper.assertTrue(wrong.isEmpty(), wrong.toString());
            // Each leads on to another, near by and not yet been to.
            RandomSource random = RandomSource.create(7L);
            List<HuntStop> been = new ArrayList<>();
            BlockPos from = KarakuraTown.middle(level.getServer());
            for (int i = 0; i < HuntPlace.of(HuntLand.TOWN).size(); i++) {
                HuntStop next = Hunts.next(level, HuntLand.TOWN, from, been, true, random);
                helper.assertTrue(next != null && next.riddle() && been.stream().noneMatch(stop -> stop.place().equals(next.place())), "after " + been.size() + " places there is " + next);
                been.add(next);
                from = next.at();
            }
            helper.assertTrue(Hunts.next(level, HuntLand.TOWN, from, been, true, random) == null, "there is a place more than there are");
            // Steps from outside never lead into it, among its fences and up onto its roofs.
            BlockPos outside = corner.offset(KarakuraPlan.SIZE + 20, 2, 80);
            for (int i = 0; i < 20; i++) {
                HuntStop next = Hunts.next(level, HuntLand.WILD, outside, List.of(), false, random);
                helper.assertTrue(next == null || !KarakuraTown.contains(level, next.at()), "steps lead into the town, to " + next);
            }
        } finally {
            KarakuraTown.found(level, null);
        }
        helper.succeed();
    }

    /** Steps lead as far and the way they say, over ground that one can stand on, and never straight back. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void stepsLeadWhereTheySay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A plain of its own, for all about a test are others.
        BlockPos middle = new BlockPos(46000, 100, 50000);
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                level.getChunk((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z);
            }
        }
        BlockPos from = new BlockPos(middle.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, middle.getX(), middle.getZ()), middle.getZ());
        RandomSource random = RandomSource.create(11L);
        Set<Integer> ways = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            HuntStop next = Hunts.next(level, HuntLand.WILD, from, List.of(new HuntStop("", from, 50, 0)), false, random);
            helper.assertTrue(next != null, "no land to lead over");
            Vec3 by = Vec3.atLowerCornerOf(next.at().subtract(from));
            double turn = Math.toDegrees(Math.atan2(by.x, -by.z)), off = Math.abs(Mth.wrapDegrees(turn - next.way() * 45.0));
            helper.assertTrue(Math.abs(by.horizontalDistance() - next.steps()) < 1.5 && off < 3.0 && next.steps() >= 20 && next.steps() <= 110, next + " lies " + by + " off");
            helper.assertTrue(next.way() != 4, "it leads straight back");
            helper.assertTrue(Hunts.settle(level, next.at()).equals(next.at()), next + " is no place to stand");
            ways.add(next.way());
        }
        helper.assertTrue(ways.size() == 7, "it only ever leads " + ways);
        // A great house to the east, with a flat roof: nobody is sent up there.
        for (BlockPos at : BlockPos.betweenClosed(from.offset(25, 7, -30), from.offset(100, 7, 30))) {
            level.setBlock(at, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        }
        for (int i = 0; i < 60; i++) {
            HuntStop next = Hunts.next(level, HuntLand.WILD, from, List.of(), false, random);
            helper.assertTrue(next != null && !level.getBlockState(next.at().below()).is(Blocks.OAK_PLANKS), "it leads onto a roof, to " + next);
        }
        // Were it the ice of a lake, with nothing but water under it, one could well walk there.
        for (BlockPos at : BlockPos.betweenClosed(from.offset(25, 7, -30), from.offset(100, 7, 30))) {
            level.setBlock(at, Blocks.ICE.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        }
        boolean ice = false;
        for (int i = 0; i < 60; i++) {
            HuntStop next = Hunts.next(level, HuntLand.WILD, from, List.of(), false, random);
            ice |= next != null && level.getBlockState(next.at().below()).is(Blocks.ICE);
        }
        helper.assertTrue(ice, "it never leads over the ice of a lake");
        helper.succeed();
    }

    /** Alone: three notes, a cross to dig at, a chest, and what is in it, once; nobody else sees any of it or can take it. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 400)
    public static void aHuntLeadsFromNoteToTreasure(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 3.5, 3.5, SoulState.SHINIGAMI), other = soul(helper, 6.5, 3.5, SoulState.SHINIGAMI);
        Hunt hunt = Hunts.begin(player, HuntLand.WILD, at(helper, 4, 9));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        Hunts.giveMap(player);
        helper.assertTrue(player.getMainHandItem().is(ModItems.TREASURE_MAP) && player.getInventory().selected != 0 && player.getInventory().getItem(0).is(Items.STICK), "it does not hold the map it got");
        Hunts.giveMap(player);
        helper.assertTrue(player.getInventory().countItem(ModItems.TREASURE_MAP.get()) == 1, "it has " + player.getInventory().countItem(ModItems.TREASURE_MAP.get()) + " maps");
        helper.assertTrue("not.already".equals(key(Hunts.begin(player, false))), "it began another");
        var run = helper.startSequence();
        for (int note = 1; note < Hunt.STOPS; note++) {
            int clue = note;
            run = run.thenWaitUntil(() -> GateTests.patiently(helper, hunt.mark() != null, "nothing is there to find")).thenExecute(() -> {
                HuntMark mark = hunt.mark();
                helper.assertTrue(hunt.clue() == clue && mark.kind() == HuntMark.Kind.NOTE && mark.broadcastToPlayer(player) && !mark.broadcastToPlayer(other), "clue " + clue + " is " + mark.kind());
                helper.assertTrue(mark.blockPosition().equals(hunt.stop().at()), "it stands beside where the clue leads");
                click(other, hunt);
                helper.assertTrue(hunt.clue() == clue && !mark.isRemoved(), "a stranger took the note");
                mark.interact(player, InteractionHand.OFF_HAND);
                helper.assertTrue(hunt.clue() == clue && !Hunts.reach(other), "the other hand took it, or a stranger's map");
                // The second is taken by the map, used near by.
                if (clue == 2) {
                    player.moveTo(Vec3.atBottomCenterOf(mark.blockPosition().offset(2, 0, 0)));
                    helper.assertTrue(Hunts.reach(player), "the map does not reach it");
                } else {
                    helper.assertTrue(clue != 1 || !Hunts.reach(player), "the map reaches it from afar");
                    click(player, hunt);
                }
                helper.assertTrue(hunt.clue() == clue + 1 && mark.isRemoved(), "the note is still there");
                hunt.lead(at(helper, 4, 7 + clue));
            });
        }
        int[] had = new int[2];
        run.thenWaitUntil(() -> helper.assertTrue(hunt.mark() != null, "no cross is there")).thenExecute(() -> {
            helper.assertTrue(hunt.last() && hunt.mark().kind() == HuntMark.Kind.CROSS, "it is no cross");
            click(player, hunt);
            click(player, hunt);
            helper.assertTrue(hunt.digs() == 1, "it digs " + hunt.digs() + " times at once");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        }).thenExecuteFor(20, () -> {
            if (hunt.digs() < Hunt.DIGS) {
                hunt.mark().skipAttackInteraction(player);
            }
            click(player, hunt);
        }).thenExecute(() -> {
            helper.assertTrue(hunt.mark().kind() == HuntMark.Kind.CHEST && !hunt.opened(), "after " + hunt.digs() + " digs there is no chest, or it is open before it was seen");
        }).thenIdle(30).thenExecute(() -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.getInventory().clearContent();
            HuntMark chest = hunt.mark();
            click(player, hunt);
            HuntRecord record = Hunts.record(player);
            helper.assertTrue(hunt.opened() && record.hunts() == 1 && record.clever() == 1 && record.had() == 1, "it is noted down as " + record);
            Curio curio = HuntLand.WILD.curios().stream().filter(record::has).findFirst().orElseThrow();
            had[0] = player.getInventory().countItem(Items.EMERALD);
            had[1] = player.totalExperience;
            helper.assertTrue(player.getInventory().countItem(ModItems.CURIOS.get(curio).get()) == 1 && had[0] == BleachConfig.get(BleachConfig.HUNT_PAY) + BleachConfig.get(BleachConfig.HUNT_CLEVER_PAY) && had[1] > 0, "it was paid " + had[0]);
            helper.assertTrue(Hunts.of(player) == null && !chest.isRemoved(), "the hunt is not over, or the chest is gone at once");
            helper.assertTrue(DangaiTests.earned(player, Milestones.HUNT) && DangaiTests.earned(player, Milestones.HUNT_CLEVER) && !DangaiTests.earned(player, Milestones.HUNT_FRIENDS) && !DangaiTests.earned(player, Milestones.HUNT_ALL), "it has earned the wrong things");
            chest.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getInventory().countItem(Items.EMERALD) == had[0], "it was paid twice");
        }).thenIdle(70).thenExecute(() -> helper.assertTrue(hunt.mark() == null, "the empty chest still stands there")).thenSucceed();
    }

    /** The other worlds are themselves again once this batch is over, however it went: every test after it would look for them in the test's own world. */
    @AfterBatch(batch = SANDS_HERE)
    public static void sandsAreWhereTheyWere(ServerLevel level) {
        BleachWorlds.standIn(BleachWorlds.HUECO_MUNDO, null);
        BleachWorlds.standIn(BleachWorlds.SOUL_SOCIETY, null);
    }

    /** With friends: who was called may come, all see the same, each has its own treasure, and who does not come to the chest has it later. */
    @GameTest(template = "field", batch = SANDS_HERE, skyAccess = true, timeoutTicks = 400)
    public static void friendsShareAHunt(GameTestHelper helper) {
        ServerPlayer first = soul(helper, 3.5, 3.5, SoulState.SHINIGAMI), second = soul(helper, 6.5, 3.5, SoulState.HOLLOW), third = soul(helper, 8.5, 3.5, SoulState.SHINIGAMI);
        FriendsTests.team(helper, first, second, third);
        Hunt hunt = Hunts.begin(first, HuntLand.SANDS, at(helper, 4, 6));
        // It stands in the test's own world.
        BleachWorlds.standIn(BleachWorlds.HUECO_MUNDO, helper.getLevel().dimension());
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue("not.friend_alone".equals(key(Hunts.join(second, first))) && "not.friend_none".equals(key(Hunts.join(second, third))), "it came uncalled");
            helper.assertTrue(Hunts.call(first) == null && Hunts.join(second, first) == null && Hunts.join(third, first) == null && hunt.names().size() == 3, "they did not come");
            helper.assertTrue(second.getInventory().countItem(ModItems.TREASURE_MAP.get()) == 1, "who came has no map");
        }).thenWaitUntil(() -> GateTests.patiently(helper, hunt.mark() != null, "nothing is there to find")).thenExecute(() -> {
            helper.assertTrue(hunt.mark().broadcastToPlayer(second) && hunt.mark().broadcastToPlayer(third), "a friend does not see it");
            helper.assertTrue(Hunts.help(second) == null && hunt.helped() && hunt.help() == 2 && "not.helped".equals(key(Hunts.help(first))), "no help came");
            click(second, hunt);
            hunt.lead(at(helper, 4, 8));
            helper.assertTrue(hunt.clue() == 2 && hunt.help() == 0 && hunt.helped(), "the friend could not take the note");
        }).thenWaitUntil(() -> helper.assertTrue(hunt.mark() != null, "no second note")).thenExecute(() -> {
            click(third, hunt);
            hunt.lead(at(helper, 4, 9));
        }).thenWaitUntil(() -> helper.assertTrue(hunt.mark() != null, "no third note")).thenExecute(() -> {
            click(first, hunt);
            hunt.lead(at(helper, 4, 10));
        }).thenWaitUntil(() -> helper.assertTrue(hunt.mark() != null, "no cross")).thenExecuteFor(70, () -> {
            if (hunt.digs() < Hunt.DIGS) {
                click(first, hunt);
            }
        }).thenExecute(() -> {
            helper.assertTrue(hunt.mark().kind() == HuntMark.Kind.CHEST, "no chest after " + hunt.digs());
            int souls = SoulLogic.get(second).hollow().souls();
            click(first, hunt);
            click(second, hunt);
            helper.assertTrue(Hunts.record(first).hunts() == 1 && Hunts.record(first).clever() == 0 && Hunts.record(second).hunts() == 1 && Hunts.record(third).hunts() == 0, "who came to the chest is not paid");
            helper.assertTrue(second.getInventory().countItem(Items.EMERALD) == 0 && SoulLogic.get(second).hollow().souls() > souls, "a Hollow got no souls for it");
            helper.assertTrue(first.getInventory().countItem(Items.EMERALD) == BleachConfig.get(BleachConfig.HUNT_PAY), "who had help was paid as one without");
            helper.assertTrue(Hunts.of(first) == null && Hunts.of(third) == hunt && "not.friend_none".equals(key(Hunts.join(first, third))), "it is over for the wrong one");
            helper.assertTrue(DangaiTests.earned(first, Milestones.HUNT_FRIENDS) && !DangaiTests.earned(first, Milestones.HUNT_CLEVER), "a hunt with friends and with help earned the wrong things");
            // The third has had its big treasures for today, and eleven of the twelve there are.
            List<String> most = Arrays.stream(Curio.values()).filter(curio -> curio != HuntLand.SANDS.curios().getFirst()).map(Curio::getSerializedName).toList();
            third.setData(SoulAttachments.HUNTS, new HuntRecord(most, 0, 0, KidoLogic.lessonDay(helper.getLevel().getGameTime(), third.server.overworld().getDayTime()), BleachConfig.get(BleachConfig.HUNTS_A_DAY)));
            hunt.openedAt(hunt.mark().level().getGameTime() - 20 * 60 * 20);
        }).thenWaitUntil(() -> helper.assertTrue(Hunts.record(third).hunts() == 1 && Hunts.of(third) == null, "the treasure was not kept for who did not come")).thenExecute(() -> {
            helper.assertTrue(Hunts.record(first).hunts() == 1, "one was paid twice");
            helper.assertTrue(Hunts.record(third).had() == Curio.values().length && DangaiTests.earned(third, Milestones.HUNT_ALL), "the last of the twelve was not in it");
            helper.assertTrue(third.getInventory().countItem(Items.EMERALD) == 0 && Hunts.record(third).todayOn(Hunts.record(third).day()) == BleachConfig.get(BleachConfig.HUNTS_A_DAY) + 1, "a fourth big treasure on one day");
        }).thenSucceed();
    }

    /** The open chest stays for whoever stands by it, though who has not come yet is far away or in another world. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 400)
    public static void theOpenChestStaysThere(GameTestHelper helper) {
        ServerPlayer near = soul(helper, 3.5, 3.5, SoulState.SHINIGAMI), far = soul(helper, 6.5, 3.5, SoulState.SHINIGAMI);
        FriendsTests.team(helper, near, far);
        Hunt hunt = Hunts.begin(near, HuntLand.WILD, at(helper, 4, 9));
        helper.assertTrue(Hunts.call(near) == null && Hunts.join(far, near) == null, "the friend did not come");
        var run = helper.startSequence();
        for (int note = 1; note < Hunt.STOPS; note++) {
            int next = note;
            run = run.thenWaitUntil(() -> GateTests.patiently(helper, hunt.mark() != null, "nothing is there to find")).thenExecute(() -> {
                click(near, hunt);
                hunt.lead(at(helper, 4, 7 + next));
            });
        }
        run.thenWaitUntil(() -> helper.assertTrue(hunt.mark() != null, "nothing is there to dig at")).thenExecuteFor(70, () -> {
            if (hunt.digs() < Hunt.DIGS) {
                click(near, hunt);
            }
        }).thenExecute(() -> {
            far.moveTo(far.position().add(0.0, 0.0, 200.0));
            click(near, hunt);
            helper.assertTrue(hunt.opened() && Hunts.of(near) == null && Hunts.of(far) == hunt, "the chest is not open, or for the wrong one");
        }).thenExecuteFor(30, () -> helper.assertTrue(hunt.mark() != null, "the chest is gone from under the one who opened it"))
        .thenExecute(() -> Hunts.leave(far)).thenSucceed();
    }

    /** One that leaves has no more of it, and the last to leave ends it; help comes in two parts where there is a riddle. */
    @GameTest(template = "field", skyAccess = true, timeoutTicks = 200)
    public static void oneMayLeaveAndAskForHelp(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 3.5, 3.5, SoulState.HUMAN);
        helper.assertTrue("not.none".equals(key(Hunts.help(player))) && !Hunts.leave(player) && !Hunts.read(player), "it is in a hunt before one began");
        KidoTests.withConfig(BleachConfig.HUNTS, false, () -> helper.assertTrue("not.off".equals(key(Hunts.begin(player, false))), "one began though they are turned off"));
        Hunt hunt = Hunts.begin(player, HuntLand.TOWN, new HuntStop("swings", helper.absolutePos(new BlockPos(4, 2, 8)), 0, 0));
        helper.assertTrue(Hunts.help(player) == null && hunt.help() == 1 && Hunts.help(player) == null && hunt.help() == 2 && Hunts.help(player) != null && hunt.helped(), "help came as " + hunt.help());
        helper.startSequence().thenWaitUntil(() -> GateTests.patiently(helper, hunt.mark() != null, "nothing is there to find")).thenExecute(() -> {
            HuntMark mark = hunt.mark();
            helper.assertTrue(mark.isCurrentlyGlowing() && Hunts.leave(player) && Hunts.of(player) == null && mark.isRemoved(), "what was hidden is still there");
        }).thenSucceed();
    }

    /** The page shows where one is, whose hunt one may come to and the clue there is, and does what its buttons say. */
    @GameTest(template = "field", skyAccess = true)
    public static void thePageKnowsTheHunt(GameTestHelper helper) {
        ServerPlayer first = soul(helper, 3.5, 3.5, SoulState.SHINIGAMI), second = soul(helper, 6.5, 3.5, SoulState.HUMAN);
        FriendsTests.team(helper, first, second);
        HuntPage.Board board = HuntPage.of(first);
        helper.assertTrue(board.land().equals(Optional.of(HuntLand.WILD)) && board.not().isEmpty() && board.now().isEmpty() && board.had() == 0 && !board.map(), "before a hunt the page says " + board);
        first.setData(SoulAttachments.HUNTS, new HuntRecord(List.of(Curio.values()[4].getSerializedName()), 1, 0, 0L, 0));
        HuntPage.act(first, HuntPage.Act.MAP, first.getUUID());
        helper.assertTrue(first.getInventory().countItem(ModItems.TREASURE_MAP.get()) == 0, "one in no hunt got a map");
        Hunt hunt = Hunts.begin(first, HuntLand.TOWN, new HuntStop("swings", helper.absolutePos(new BlockPos(4, 2, 8)), 0, 0));
        HuntPage.act(first, HuntPage.Act.MAP, first.getUUID());
        HuntPage.act(first, HuntPage.Act.HELP, first.getUUID());
        board = HuntPage.of(first);
        HuntPage.Now now = board.now().orElseThrow();
        helper.assertTrue(board.map() && board.has(Curio.values()[4]) && !board.has(Curio.values()[3]) && now.clue() == 1 && now.help() == 1 && now.hint().isPresent() && now.names().size() == 1, "in a hunt the page says " + board);
        helper.assertTrue(HuntPage.of(second).mates().stream().noneMatch(mate -> mate.id().equals(first.getUUID())), "it may come to one that hunts alone");
        HuntPage.act(first, HuntPage.Act.FRIENDS, first.getUUID());
        helper.assertTrue("not.asked".equals(key(Hunts.call(first))), "friends can be asked again at once");
        helper.assertTrue(HuntPage.of(second).mates().getFirst().id().equals(first.getUUID()), "its friend's hunt is not the first it is shown");
        HuntPage.act(second, HuntPage.Act.JOIN, UUID.randomUUID());
        helper.assertTrue(Hunts.of(second) == null, "it came to nobody's hunt");
        HuntPage.act(second, HuntPage.Act.JOIN, first.getUUID());
        helper.assertTrue(Hunts.of(second) == hunt && HuntPage.of(second).now().orElseThrow().names().size() == 2 && HuntPage.of(second).mates().isEmpty(), "it did not come along");
        HuntPage.act(first, HuntPage.Act.STOP, first.getUUID());
        HuntPage.act(second, HuntPage.Act.STOP, first.getUUID());
        helper.assertTrue(Hunts.of(first) == null && Hunts.of(second) == null && HuntPage.of(first).now().isEmpty(), "it goes on though both have stopped");
        for (int way = 0; way < 8; way++) {
            BlockPos there = new BlockPos(List.of(0, 1, 1, 1, 0, -1, -1, -1).get(way) * 50, 0, List.of(-1, -1, 0, 1, 1, 1, 0, -1).get(way) * 50);
            helper.assertTrue(HuntStop.towards(BlockPos.ZERO, there) == way && HuntStop.towards(BlockPos.ZERO, there.offset(5, 9, -5)) == way, "the way " + way + " is told as " + HuntStop.towards(BlockPos.ZERO, there));
        }
        helper.succeed();
    }

    /** What goes on is kept with the world, and what can't be read is left out without harm to the rest. */
    @GameTest(template = "field", skyAccess = true)
    public static void huntsAreKeptWithTheWorld(GameTestHelper helper) {
        ServerPlayer player = soul(helper, 3.5, 3.5, SoulState.SHINIGAMI);
        Hunt hunt = Hunts.begin(player, HuntLand.SOCIETY, new HuntStop("hill", new BlockPos(4, 136, -30), 0, 0));
        Hunts.help(player);
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = Hunts.get(player.server).save(new CompoundTag(), registries);
        Hunts.leave(player);
        ListTag all = saved.getList("hunts", Tag.TAG_COMPOUND);
        CompoundTag mine = (CompoundTag) all.stream().filter(each -> each.toString().contains(player.getUUID().toString())).findFirst().orElseThrow();
        ListTag some = new ListTag();
        CompoundTag nowhere = mine.copy(), nobody = mine.copy(), odd = mine.copy();
        nowhere.putString("land", "the_moon");
        nobody.put("members", new ListTag());
        ListTag who = new ListTag();
        who.add(StringTag.valueOf("not a soul"));
        odd.put("paid", who);
        some.add(nowhere);
        some.add(nobody);
        some.add(odd);
        some.add(mine);
        CompoundTag tag = new CompoundTag();
        tag.put("hunts", some);
        CompoundTag again = Hunts.load(tag, registries).save(new CompoundTag(), registries);
        ListTag kept = again.getList("hunts", Tag.TAG_COMPOUND);
        helper.assertTrue(kept.size() == 1 && kept.getFirst().equals(mine), "it came back as " + kept);
        helper.assertTrue(hunt.stop().answer().getContents() instanceof TranslatableContents said && said.getKey().endsWith("hill.is"), "the place lost its name");
        helper.succeed();
    }
}
