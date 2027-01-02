package io.github.masteryoga1.bleach.gametest;

import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.config.BleachConfig;
import io.github.masteryoga1.bleach.entity.HidePal;
import io.github.masteryoga1.bleach.festival.FestivalMask;
import io.github.masteryoga1.bleach.hide.HidePlace;
import io.github.masteryoga1.bleach.hide.HideRecord;
import io.github.masteryoga1.bleach.hide.HideView;
import io.github.masteryoga1.bleach.hide.HideView.Part;
import io.github.masteryoga1.bleach.hide.HideView.Role;
import io.github.masteryoga1.bleach.hide.HideWish;
import io.github.masteryoga1.bleach.race.RacePlan;
import io.github.masteryoga1.bleach.registry.ModEffects;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.Duel;
import io.github.masteryoga1.bleach.soul.HideGame;
import io.github.masteryoga1.bleach.soul.HidePage;
import io.github.masteryoga1.bleach.soul.Race;
import io.github.masteryoga1.bleach.soul.Sensing;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.SpiritClip;
import io.github.masteryoga1.bleach.soul.Stat;
import io.github.masteryoga1.bleach.soul.XcutionGame;
import io.github.masteryoga1.bleach.squad.SquadCheer;
import io.github.masteryoga1.bleach.squad.SquadLook;
import io.github.masteryoga1.bleach.squad.SquadPage;
import io.github.masteryoga1.bleach.squad.Squads;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

/** Tests for hide-and-seek ({@link HideGame}): that one gets to every place to hide at, that power held in is hardly felt, that who is found helps, and that it costs nothing. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HideTests {
    private HideTests() {
    }

    private static ServerPlayer soul(GameTestHelper helper, double x, SoulState state) {
        ServerPlayer soul = FriendsTests.soul(helper, x, 4.5);
        SoulData data = ShinigamiTests.soul(state, 300.0F);
        soul.setData(SoulAttachments.SOUL, data);
        data.setReiryoku(data.maxReiryoku());
        return soul;
    }

    private static void to(ServerPlayer soul, Vec3 at) {
        soul.teleportTo(at.x, at.y, at.z);
    }

    // ---- The playgrounds ----

    private static VoxelShape shape(RacePlan plan, BlockPos at) {
        return plan.at(at).getCollisionShape(EmptyBlockGetter.INSTANCE, at);
    }

    /** Whether one may have its feet here, upright or only if it crouches. */
    private static boolean free(RacePlan plan, BlockPos at, boolean crouched) {
        VoxelShape feet = shape(plan, at), head = shape(plan, at.above()), under = shape(plan, at.below());
        double floor = feet.isEmpty() ? 0.0 : feet.max(Direction.Axis.Y);
        boolean room = head.isEmpty() || crouched && floor == 0.0 && head.min(Direction.Axis.Y) >= 0.5;
        // On half a block one's head is higher.
        return room && floor <= 0.5 && (floor == 0.0 || shape(plan, at.above(2)).isEmpty())
                && (floor > 0.0 || !under.isEmpty() && under.max(Direction.Axis.Y) >= 1.0 || !plan.at(at).getFluidState().isEmpty());
    }

    /** All the places one gets to on foot from the den, with jumps one block high and no fall deeper than three. */
    private static Set<BlockPos> walked(HidePlace place, boolean crouched) {
        RacePlan plan = place.plan();
        Set<BlockPos> been = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>(List.of(place.middle()));
        been.add(place.middle());
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            for (Direction way : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos to = at.relative(way).above(up);
                    if (!free(plan, to, crouched)) {
                        continue;
                    }
                    boolean clear = up <= 0 || shape(plan, at.above(2)).isEmpty();
                    for (int over = 2; over < 2 - up; over++) {
                        clear &= shape(plan, to.above(over)).isEmpty();
                    }
                    if (clear && been.add(to)) {
                        open.add(to);
                    }
                }
            }
        }
        return been;
    }

    /** Each playground is whole: one can stand where it begins and at every place to hide at, get to all of these on foot, and never out of it; and none is in sight of the den. */
    @GameTest(template = "field")
    public static void thePlaygroundsAreWhole(GameTestHelper helper) {
        StringBuilder wrong = new StringBuilder();
        for (HidePlace place : HidePlace.values()) {
            wrong.append("\n").append(place);
            int before = wrong.length();
            RacePlan plan = place.plan();
            BlockPos middle = place.middle();
            helper.assertTrue(HidePlace.isFar(middle.getZ()) && plan.chunks().size() < 24 && place.spots().size() >= 14, place + " has " + place.spots().size() + " places to hide at, in " + plan.chunks().size() + " chunks");
            Set<BlockPos> upright = walked(place, false), crouched = walked(place, true);
            for (int i = 0; i < HidePlace.MOST; i++) {
                if (!free(plan, BlockPos.containing(place.start(i)), false)) {
                    wrong.append("\nnobody can stand at start ").append(i);
                }
            }
            for (BlockPos at : crouched) {
                if (!place.holds(Vec3.atBottomCenterOf(at))) {
                    wrong.append("\none gets out at ").append(at.subtract(middle));
                    break;
                }
            }
            for (HidePlace.Spot spot : place.spots()) {
                BlockPos at = BlockPos.containing(spot.at());
                if (!(spot.roomy() ? upright : crouched).contains(at)) {
                    wrong.append("\nnobody gets to ").append(at.subtract(middle)).append(": there is ").append(plan.at(at)).append(" under ").append(plan.at(at.above())).append(" on ").append(plan.at(at.below()));
                } else if (!spot.roomy() && upright.contains(at)) {
                    wrong.append("\none stands upright at ").append(at.subtract(middle));
                }
                // The eyes and the middle of any body, small, tall or crouched, from any eye at the den.
                for (double eye : new double[] {1.1, 1.27, 1.62, 1.62 * HidePal.TALLEST}) {
                    for (double high = 0.5; high < (spot.roomy() ? 1.8 : 1.3); high += 0.125) {
                        if (sees(plan, place.den().add(0.0, eye, 0.0), spot.at().add(0.0, high, 0.0))) {
                            wrong.append("\none sees from ").append(eye).append(" over the den who is at ").append(at.subtract(middle)).append(", ").append(high).append(" up");
                        }
                    }
                }
            }
            if (wrong.length() == before) {
                wrong.setLength(before - place.toString().length() - 1);
            }
        }
        helper.assertTrue(wrong.isEmpty(), "what is wrong:" + wrong);
        helper.succeed();
    }

    /** Whether nothing one can't look through is between these two places, as the game itself looks ({@link HideGame#inSight}). */
    private static boolean sees(RacePlan plan, Vec3 from, Vec3 to) {
        BlockGetter there = new BlockGetter() {
            @Override
            public BlockEntity getBlockEntity(BlockPos at) {
                return null;
            }

            @Override
            public BlockState getBlockState(BlockPos at) {
                return plan.at(at);
            }

            @Override
            public FluidState getFluidState(BlockPos at) {
                return plan.at(at).getFluidState();
            }

            @Override
            public int getHeight() {
                return 384;
            }

            @Override
            public int getMinBuildHeight() {
                return -64;
            }
        };
        return SpiritClip.clip(there, new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty())).block().getType() == HitResult.Type.MISS;
    }

    /** What the screen is told comes over whole. */
    @GameTest(template = "field")
    public static void howItStandsIsTold(GameTestHelper helper) {
        HideView view = new HideView(HidePlace.GARDEN, Part.SEEK, 123_456L, Role.HELPER, 3, 5, 17, HideView.Loud.WALKS, 99L, 100L, HideView.Heat.HOT);
        ByteBuf buffer = Unpooled.buffer();
        HideView.STREAM_CODEC.encode(buffer, view);
        helper.assertTrue(HideView.STREAM_CODEC.decode(buffer).equals(view) && buffer.readableBytes() == 0 && !view.hides() && !view.counts(), "it comes as something else");
        helper.succeed();
    }

    // ---- The game ----

    /** Why a squad may not cheer now, or null. */
    @Nullable
    private static Component held(ServerPlayer soul) {
        soul.setData(SoulAttachments.SQUAD_CHEERED, -1000);
        return SquadCheer.cheer(soul);
    }

    /** Three play: one counts and is held, the others hide; the nearer hand finds one, who helps to find the other; then all go home as they came. */
    @GameTest(template = "field", timeoutTicks = 1200)
    public static void aGameWithFriends(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 1.5, SoulState.SHINIGAMI), two = soul(helper, 3.5, SoulState.HOLLOW), three = soul(helper, 5.5, SoulState.HUMAN), other = soul(helper, 7.5, SoulState.HUMAN);
        FriendsTests.team(helper, one, two, three);
        two.getInventory().clearContent();
        two.getInventory().add(new ItemStack(Items.APPLE, 7));
        HidePlace place = HidePlace.STREET;
        SquadPage.make(one, SquadLook.surprise(one.getRandom()));
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(!HideGame.go(one) && !HideGame.again(one) && HideGame.of(one) == null && HidePage.join(two, one) != null, "it is in none yet");
            helper.assertTrue(HidePage.start(one, place, HideWish.SEEK, true) == null && HidePage.join(two, one) == null && HidePage.join(three, one) == null, "no game: " + HideGame.refusal(one));
            helper.assertTrue(HidePage.start(other, place, HideWish.SEEK, false) != null && !Duel.isGuest(other) && HidePage.start(one, HidePlace.STORE, HideWish.HIDE, false) != null, "two games on one playground");
            helper.assertTrue(two.level().dimension() == BleachWorlds.DIGITAL_SPACE && two.getInventory().countItem(Items.APPLE) == 0 && SoulLogic.get(two).state() == SoulState.HUMAN && HideGame.of(two).names().size() == 3, "they are " + HideGame.of(two).names());
            HideGame.of(one).sets(1, 0);
            helper.assertTrue(held(one) == null, "no squad cheers while it waits");
            helper.assertTrue(HideGame.go(two), "it does not begin");
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "nobody counts")).thenExecute(() -> {
            HideGame game = HideGame.of(one);
            helper.assertTrue(game.role(one) == Role.SEEKER && game.role(two) == Role.HIDER && game.hidden() == 2 && one.position().distanceTo(place.den()) < 0.1, "who seeks: " + game.role(one));
            helper.assertTrue(one.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0 && two.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09 && one.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.FESTIVAL_MASKS.get(FestivalMask.FOX).get())
                    && two.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "it is not held, or all are");
            helper.assertTrue(held(one) != null && held(two) != null, "a cheer shows where they hide");
            // It may not go before it has counted, nor find anybody.
            to(one, two.position());
            one.attack(two);
            helper.assertTrue(HidePage.join(other, one) != null && HideGame.again(two) == false, "one comes late");
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(one.position().distanceTo(place.den()) < 1.0 && HideGame.of(one).hidden() == 2, "it does not count: " + one.position());
            to(two, place.spots().get(0).at());
            to(three, place.spots().get(9).at());
            HideGame.of(one).endsIn(3);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.SEEK, "it counts on")).thenExecuteAfter(2, () -> {
            helper.assertTrue(one.getAttributeValue(Attributes.MOVEMENT_SPEED) > two.getAttributeValue(Attributes.MOVEMENT_SPEED) && one.getActiveEffects().isEmpty(), "it does not seek: " + one.getActiveEffects());
            two.attack(one);
            helper.assertTrue(HideGame.of(one).hidden() == 2, "one that hides finds the seeker");
            to(one, two.position().add(1.0, 0.0, 0.0));
            one.attack(two);
            HideGame game = HideGame.of(one);
            helper.assertTrue(game.hidden() == 1 && game.role(two) == Role.HELPER && two.getHealth() == two.getMaxHealth() && two.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.FESTIVAL_MASKS.get(FestivalMask.FOX).get()), "it is not found");
            // To run into one is enough.
            to(two, three.position());
        }).thenExecuteAfter(2, () -> {
            HideGame game = HideGame.of(one);
            helper.assertTrue(game.hidden() == 0 && game.part() == Part.OVER && HideGame.refusal(one) == null, "the last is not found: " + game.part());
            helper.assertTrue(HideGame.again(three) && HideGame.again(one) && HideGame.of(one) == HideGame.of(three) && HideGame.of(one) != game && HideGame.of(two) == game && three.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                    && HideGame.again(two) && HideGame.go(one), "they don't play once more");
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "nobody counts again")).thenExecute(() -> {
            // Who was found first has the next turn.
            helper.assertTrue(HideGame.of(one).role(two) == Role.SEEKER && HideGame.of(one).role(one) == Role.HIDER && one.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09, "whose turn it is");
            // One that leaves as it counts: another does.
            helper.assertTrue(two.hasEffect(ModEffects.SENSELESS) && XcutionGame.leave(two) && !Duel.isGuest(two) && two.getInventory().countItem(Items.APPLE) == 7 && SoulLogic.get(two).state() == SoulState.HOLLOW
                    && two.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && two.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.09 && !two.hasEffect(ModEffects.SENSELESS), "it is not as it was: " + two.getActiveEffects()
                    + ", speed " + two.getAttributeValue(Attributes.MOVEMENT_SPEED) + ", " + two.getItemBySlot(EquipmentSlot.HEAD) + ", " + SoulLogic.get(two).state());
            helper.assertTrue(HideGame.of(one).hidden() == 1 && HideGame.of(one).part() == Part.HIDE, "nobody seeks now");
            XcutionGame.leave(three);
            helper.assertTrue(HideGame.of(one).part() == Part.OVER && XcutionGame.leave(one) && HideGame.of(one) == null && !Duel.isGuest(one) && one.level() == helper.getLevel(), "it plays on alone");
            Squads.get(one.server).remove(one.getUUID());
        }).thenSucceed();
    }

    /** How far off one is felt: who holds its power in is not, until it is out of breath; and who is still hidden at the end has won. */
    @GameTest(template = "field", timeoutTicks = 3000)
    public static void powerHeldInIsHardlyFelt(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 1.5, SoulState.HUMAN), two = soul(helper, 3.5, SoulState.SHINIGAMI);
        FriendsTests.team(helper, one, two);
        HidePlace place = HidePlace.GARDEN;
        Vec3 away = place.den().add(0.0, 0.0, 12.0);
        // Another test may play there.
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(HidePage.start(two, place, HideWish.SEEK, true) == null, "no game")).thenExecute(() -> {
            helper.assertTrue(HidePage.join(one, two) == null && HideGame.go(one), "it can't join");
            HideGame.of(one).sets(1, 0);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "nobody counts")).thenExecute(() -> {
            helper.assertTrue(HideGame.of(one).role(two) == Role.SEEKER, "who wants to seek hides");
            Sensing.onKey(two, true);
            HideGame.of(one).endsIn(1);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.SEEK, "it counts on")).thenExecute(() -> to(one, away)).thenExecuteAfter(1, () -> {
            helper.assertTrue(HideGame.of(one).reach(one) > 40.0, "who is that fast is not felt: " + HideGame.of(one).reach(one));
        }).thenExecuteAfter(HideGame.START_TICKS, () -> {
            helper.assertTrue(HideGame.of(one).reach(one) == HideGame.STILL, "at rest it is felt from " + HideGame.of(one).reach(one));
            one.setShiftKeyDown(true);
            float health = two.getHealth();
            Sensing.onKey(two, true);
            helper.assertTrue(two.getHealth() == health && HideGame.of(one).hidden() == 1, "what the key does");
        }).thenExecuteAfter(HideGame.GATHER_TICKS + 1, () -> {
            double reach = HideGame.of(one).reach(one);
            helper.assertTrue(reach >= HideGame.HELD && reach < HideGame.HELD + 2.0 && HideGame.of(one).breath(one) < 0.9 && HideGame.of(one).breath(one) > 0.5, "held in it is felt from " + reach + ", with " + HideGame.of(one).breath(one) + " breath left");
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).reach(one) == HideGame.LOUD, "it never breathes")).thenExecute(() -> {
            one.setShiftKeyDown(false);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).breath(one) == 1.0 && HideGame.of(one).reach(one) == HideGame.STILL, "it gets no breath back")).thenExecute(() -> {
            // It feels for who seeks it, which takes breath and is heard.
            Sensing.onKey(one, true);
            helper.assertTrue(HideGame.of(one).breath(one) == 0.75 && HideGame.of(one).reach(one) == HideGame.LOUD, "it feels for the other for nothing");
            Sensing.onKey(one, true);
            helper.assertTrue(HideGame.of(one).breath(one) == 0.75, "and again at once");
            // Out of the playground: back to its start.
            to(one, place.den().add(0.0, -20.0, 0.0));
        }).thenExecuteAfter(2, () -> {
            helper.assertTrue(place.holds(one.position()) && one.getY() >= place.den().y, "it lies at " + one.position());
            to(one, away);
            HideGame.of(one).endsIn(2);
        }).thenExecuteAfter(4, () -> {
            helper.assertTrue(HideGame.of(one).part() == Part.OVER && HideGame.of(one).hidden() == 1 && Race.isThere(one), "its time is not up");
            HideGame.of(one).endsIn(1);
        }).thenExecuteAfter(4, () -> helper.assertTrue(HideGame.of(one) == null && HideGame.of(two) == null && !Duel.isGuest(one) && !Duel.isGuest(two) && one.level() == helper.getLevel(), "they are not home")).thenExecute(() -> {
            // Who was not found has a star, and the prize of it once; who sought has none.
            HideRecord won = HideGame.record(one), lost = HideGame.record(two);
            helper.assertTrue(won.stars(place, false) == 1 && won.stars(true) == 0 && won.games() == 1 && won.due() == 0 && lost.stars(false) + lost.stars(true) == 0 && lost.games() == 1, "their stars: " + won + ", " + lost);
            helper.assertTrue(one.getInventory().countItem(Items.EMERALD) == BleachConfig.get(BleachConfig.HIDE_PAY) && two.getInventory().countItem(Items.EMERALD) == 0 && one.totalExperience > 0, "its prize is " + one.getInventory().countItem(Items.EMERALD));
            helper.assertTrue(SoulLogic.get(two).xp(Stat.REIATSU_CONTROL) + SoulLogic.get(two).level(Stat.REIATSU_CONTROL) > 0, "it learnt nothing");
            helper.assertTrue(DangaiTests.earned(one, Milestones.HIDE) && DangaiTests.earned(one, Milestones.HIDE_FRIENDS) && DangaiTests.earned(one, Milestones.HIDE_UNSEEN) && !DangaiTests.earned(one, Milestones.HIDE_FOUND)
                    && DangaiTests.earned(two, Milestones.HIDE) && !DangaiTests.earned(two, Milestones.HIDE_UNSEEN), "what they have for it");
            HidePage.Board page = HidePage.of(one);
            helper.assertTrue(page.ground(place).hides() == 1 && page.ground(place).seeks() == 0 && page.ground(HidePlace.STORE).hides() == 0 && !page.playing(), "its page says " + page);
        }).thenSucceed();
    }

    // ---- With those the computer plays ----

    private static List<HidePal> pals(HideGame game) {
        return game.bodies().stream().filter(HidePal.class::isInstance).map(HidePal.class::cast).toList();
    }

    /** One hides with four that the computer plays from a fifth, which counts, finds its way and finds who stands before it; and all of them are gone with the game. */
    @GameTest(template = "field", timeoutTicks = 3000)
    public static void oneHidesFromTheComputer(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.HUMAN);
        HidePlace place = HidePlace.STORE;
        List<HidePal> pals = new ArrayList<>();
        helper.startSequence().thenExecute(() -> {
            helper.assertTrue(HidePage.start(one, place, HideWish.HIDE, false) == null && HideGame.go(one), "no game");
            HideGame.of(one).sets(3, HideGame.HIDERS);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "nobody counts")).thenExecuteAfter(1, () -> {
            HideGame game = HideGame.of(one);
            pals.addAll(pals(game));
            helper.assertTrue(pals.size() == 5 && game.hidden() == 5 && game.role(one) == Role.HIDER && pals.stream().map(HidePal::who).distinct().count() == 5, "they are " + game.names());
            helper.assertTrue(pals.stream().filter(pal -> game.role(pal) == Role.SEEKER && pal.position().distanceTo(place.den()) < 0.5 && pal.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.FESTIVAL_MASKS.get(FestivalMask.FOX).get())).count() == 1, "none of them seeks");
        }).thenWaitUntil(() -> {
            // Long before they are sought all have found a place, each its own.
            HideGame game = HideGame.of(one);
            List<HidePal> hiding = pals.stream().filter(pal -> game.role(pal) == Role.HIDER).toList();
            for (HidePal pal : hiding) {
                helper.assertTrue(place.spots().stream().anyMatch(spot -> spot.at().distanceTo(pal.position()) < 0.1), pal.who() + " is still at " + pal.position().subtract(place.den()));
                helper.assertTrue(hiding.stream().noneMatch(other -> other != pal && other.position().distanceTo(pal.position()) < 1.0), "two in one place");
            }
        }).thenExecute(() -> {
            helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "they are late");
            to(one, place.den().add(0.0, 0.0, 6.0));
            HideGame.of(one).endsIn(1);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.SEEK && HideGame.of(one).role(one) == Role.HELPER, "who stands before it is not found")).thenExecute(() -> {
            HideGame game = HideGame.of(one);
            helper.assertTrue(game.part() == Part.SEEK && game.hidden() <= 4 && one.getHealth() == one.getMaxHealth(), "how it stands: " + game.hidden());
            // It helps now: any that hide, and it is a game to the end.
            pals.stream().filter(pal -> game.role(pal) == Role.HIDER).toList().forEach(pal -> {
                helper.assertTrue(game.part() == Part.SEEK, "it is over too soon");
                one.attack(pal);
            });
            helper.assertTrue(game.part() == Part.OVER && game.hidden() == 0 && HideGame.again(one), "the last is not found");
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(pals.stream().allMatch(Entity::isRemoved) && HideGame.of(one).bodies().size() == 1 && HideGame.go(one), "those of the last game stand about");
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.HIDE, "nobody counts again")).thenExecute(() -> {
            pals.clear();
            pals.addAll(pals(HideGame.of(one)));
            helper.assertTrue(pals.size() == 5 && HideGame.of(one).role(one) == Role.HIDER && XcutionGame.leave(one), "they are " + pals);
        }).thenExecuteAfter(2, () -> helper.assertTrue(pals.stream().allMatch(Entity::isRemoved) && !Duel.isGuest(one) && one.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "they play on without it")).thenSucceed();
    }

    /** One seeks five: they are there, out of sight of the den, warned of it as it feels for them, and found one by one. */
    @GameTest(template = "field", timeoutTicks = 3000)
    public static void oneSeeksTheComputers(GameTestHelper helper) {
        ServerPlayer one = soul(helper, 4.5, SoulState.HOLLOW);
        HidePlace place = HidePlace.GARDEN;
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(HidePage.start(one, place, HideWish.SEEK, false) == null, "no game")).thenExecute(() -> {
            helper.assertTrue(HideGame.go(one), "it does not begin");
            HideGame.of(one).sets(3, HideGame.HIDERS);
        }).thenWaitUntil(() -> helper.assertTrue(HideGame.of(one).part() == Part.SEEK, "it counts on")).thenExecuteAfter(2, () -> {
            HideGame game = HideGame.of(one);
            List<HidePal> pals = pals(game);
            helper.assertTrue(pals.size() == 5 && game.hidden() == 5 && game.role(one) == Role.SEEKER, "they are " + game.names());
            for (HidePal pal : pals) {
                helper.assertTrue(place.spots().stream().anyMatch(spot -> spot.at().distanceTo(pal.position()) < 0.1), pal.who() + " stands at " + pal.position().subtract(place.den()));
                helper.assertTrue(!game.inSight(one, pal), pal.who() + " is seen at " + pal.position().subtract(place.den()));
            }
        }).thenExecuteAfter(HideGame.START_TICKS, () -> Sensing.onKey(one, true)).thenWaitUntil(() -> helper.assertTrue(pals(HideGame.of(one)).stream().anyMatch(pal -> pal.isCrouching() && pal.getBbHeight() < 1.65F && HideGame.of(one).reach(pal) < HideGame.STILL), "none of them holds its power in")).thenExecute(() -> {
            HideGame game = HideGame.of(one);
            HidePal first = pals(game).getFirst();
            first.hurt(one.damageSources().playerAttack(one), 5.0F);
            helper.assertTrue(first.getHealth() == first.getMaxHealth() && game.hidden() == 5, "it is hurt");
            one.attack(first);
            helper.assertTrue(game.hidden() == 4 && game.role(first) == Role.HELPER && first.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "it is not found");
            pals(game).getLast().discard();
        }).thenExecuteAfter(2, () -> {
            HideGame game = HideGame.of(one);
            helper.assertTrue(game.hidden() == 3 && game.part() == Part.SEEK, "one that is gone still plays: " + game.hidden());
            pals(game).forEach(one::attack);
            SquadPage.make(one, SquadLook.surprise(one.getRandom()));
            helper.assertTrue(game.part() == Part.OVER && game.hidden() == 0 && XcutionGame.leave(one), "they are not all found");
            helper.assertTrue(Squads.flownBy(one).stars() == 1, "its squad has " + Squads.flownBy(one).stars() + " stars for a game");
            Squads.get(one.server).remove(one.getUUID());
            HideRecord won = HideGame.record(one);
            helper.assertTrue(won.stars(place, true) == 1 && won.stars(false) == 0 && won.due() == 0 && one.getInventory().countItem(Items.EMERALD) == 0 && DangaiTests.earned(one, Milestones.HIDE_FOUND) && !DangaiTests.earned(one, Milestones.HIDE_FRIENDS), "it has " + won);
        }).thenSucceed();
    }

    /** Three stars for each, and no more; the second is worth twice and the third three times the first, and each is paid once. */
    @GameTest(template = "empty")
    public static void starsArePaidOnce(GameTestHelper helper) {
        HideRecord record = HideRecord.NONE.won(HidePlace.STORE, true);
        helper.assertTrue(record.due() == 1 && record.settled().due() == 0 && record.stars(HidePlace.STORE, false) == 0 && record.stars(HidePlace.STREET, true) == 0, "one star: " + record);
        record = record.settled().won(HidePlace.STORE, true).won(HidePlace.STORE, true).won(HidePlace.STORE, true);
        helper.assertTrue(record.stars(HidePlace.STORE, true) == HideRecord.MOST && record.due() == 5 && record.played().games() == 1 && record.played().due() == 5, "four games won: " + record);
        for (HidePlace place : HidePlace.values()) {
            for (int star = 0; star < HideRecord.MOST; star++) {
                record = record.won(place, true).won(place, false);
            }
        }
        helper.assertTrue(record.stars(true) + record.stars(false) == HideRecord.ALL && HideRecord.ALL == 18, "all of them: " + record);
        HideRecord read = HideRecord.CODEC.parse(JsonOps.INSTANCE, HideRecord.CODEC.encodeStart(JsonOps.INSTANCE, record).getOrThrow()).getOrThrow();
        helper.assertTrue(read.equals(record), "it is not kept: " + read);
        helper.succeed();
    }
}
