package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.Citizen;
import io.github.masteryoga1.bleach.entity.TownLook;
import io.github.masteryoga1.bleach.festival.Festival;
import io.github.masteryoga1.bleach.registry.ModEntities;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowGround;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.soul.TownTrouble;
import io.github.masteryoga1.bleach.soul.WandenreichComing;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A snow day in Karakura Town: how the snow grows and melts, when it comes, that it leaves the town as it was, and the snowballs. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SnowTests {
    private SnowTests() {
    }

    /** It only ever grows until all is white, only ever shrinks from then on, and is gone in the end; and there is none far from the town. */
    @GameTest(template = "empty")
    public static void snowGrowsAndMelts(GameTestHelper helper) {
        int last = 0;
        for (int age = 0; age <= SnowCourse.END; age += 20) {
            int step = SnowCourse.step(age);
            helper.assertTrue(age <= SnowCourse.FALLS ? step >= last : step <= last, "at " + age + " it goes from " + last + " to " + step);
            helper.assertTrue(age < SnowCourse.COVERED || age > SnowCourse.FALLS || step == SnowCourse.STEPS, "at " + age + " it is not all white");
            last = step;
        }
        helper.assertTrue(last == 0 && SnowCourse.step(0) == 0 && SnowCourse.flakes(SnowCourse.FALLS) == 0.0F && SnowCourse.flakes(1000) > 0.5F, "it ends at step " + last);
        int deep = 0;
        for (int x = -SnowCourse.REACH - 3; x < KarakuraPlan.SIZE + SnowCourse.REACH + 3; x++) {
            for (int z = -SnowCourse.REACH - 3; z < KarakuraPlan.SIZE + SnowCourse.REACH + 3; z++) {
                int before = 0;
                for (int step = 0; step <= SnowCourse.STEPS; step++) {
                    int depth = SnowCourse.depth(x, z, step);
                    helper.assertTrue(depth >= before && depth <= SnowCourse.DEEPEST && (step > 0 || depth == 0), x + " " + z + " has " + before + " and then " + depth);
                    before = depth;
                }
                int out = KarakuraPlan.out(x, z);
                helper.assertTrue(out > 0 || before >= SnowCourse.DEEPEST - 1, x + " " + z + " in the town has only " + before);
                helper.assertTrue(out <= SnowCourse.REACH || before == 0, x + " " + z + " far out has " + before);
                deep += before == SnowCourse.DEEPEST ? 1 : 0;
            }
        }
        helper.assertTrue(deep > 2000, "there are only " + deep + " drifts");
        helper.succeed();
    }

    /** Once in every five days, never on the first two or on a festival's, and never at all if so set; and a world remembers it. */
    @GameTest(template = "empty")
    public static void snowKeepsItsDays(GameTestHelper helper) {
        for (long seed : new long[] {0L, 42L, -981234567L}) {
            for (long first = 0; first < 300; first += 5) {
                List<Long> days = LongStream.range(first, first + 5).filter(day -> SnowDay.falls(seed, day, 5)).boxed().toList();
                helper.assertTrue(first == 0 ? days.size() <= 1 : days.size() == 1, "of the five days from " + first + " it snows on " + days);
                helper.assertTrue(days.stream().noneMatch(day -> Festival.byTheDays(day) || day < SnowDay.FIRST), "it snows on a festival's day, one of " + days);
            }
            helper.assertTrue(LongStream.range(0, 100).noneMatch(day -> SnowDay.falls(seed, day, 0)), "it snows though it never should");
        }
        SnowMark mark = new SnowMark();
        helper.assertTrue(!mark.on(), "it snows in a new world");
        mark.begin(-500, 7);
        SnowMark read = SnowMark.load(mark.save(new CompoundTag(), helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        helper.assertTrue(read.on() && read.began() == -500 && read.last() == 7, "a world that is saved forgets it");
        read.end();
        helper.assertTrue(!read.on() && read.last() == 7 && !SnowMark.load(new CompoundTag(), helper.getLevel().registryAccess()).on(), "it does not end, or is on in a world of before");
        helper.succeed();
    }

    /** All that is said of it has words. */
    @GameTest(template = "empty")
    public static void snowHasItsWords(GameTestHelper helper) {
        List<String> keys = new ArrayList<>(List.of("tooltip.bleach.snow_doll", "title.bleach.snow", "title.bleach.snow.sub"));
        for (String line : List.of("begins", "welcome", "ends", "called", "no_town", "already", "trouble", "today", "not_on", "news.on", "news.melts", "news.today", "news.tomorrow", "news.days", "news.none")) {
            keys.add("message.bleach.snow." + line);
        }
        for (String line : List.of("", ".what", ".doll", ".no_doll", ".have_doll", ".make_doll", ".when", ".where", ".no_town", ".on", ".on.one", ".melts", ".today", ".tomorrow", ".days", ".none", ".seconds", ".sled", ".sled.own", ".sled.how", ".fight", ".fight.own", ".fight.how")) {
            keys.add("screen.bleach.snow" + line);
        }
        List.of("start", "white", "melt", "stop").forEach(line -> keys.add("commands.bleach.snow." + line));
        List<String> missing = keys.stream().filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    /** A wire, a fence and leaves let it through to what is under them, a roof and water do not, and it lies on no water and under no rug. */
    @GameTest(template = "field", batch = "snow_ground", skyAccess = true)
    public static void snowLiesWhereItFalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(8, 1, 8));
        for (BlockPos at : BlockPos.betweenClosed(ground.offset(-3, 0, -3), ground.offset(3, 0, 3))) {
            level.setBlockAndUpdate(at, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        KarakuraTown.found(level, ground.offset(-60, 0, -60));
        try {
            SnowDay.begin(level, KarakuraTown.corner(level));
            helper.assertTrue(!SnowGround.lies(level, ground), "it is white at once");
            SnowDay.skipTo(level, SnowCourse.COVERED);
            helper.assertTrue(SnowGround.lies(level, ground) && !SnowGround.lies(level, ground.below()) && !SnowGround.lies(level, ground.above()), "it does not lie on the grass alone");
            BlockPos over = ground.above(4);
            level.setBlockAndUpdate(over, Blocks.CHAIN.defaultBlockState());
            helper.assertTrue(SnowGround.lies(level, ground) && SnowGround.lies(level, over), "a wire keeps it off");
            level.setBlockAndUpdate(over, Blocks.OAK_LEAVES.defaultBlockState());
            helper.assertTrue(SnowGround.lies(level, ground) && SnowGround.lies(level, over), "a tree keeps all of it off");
            level.setBlockAndUpdate(over, Blocks.OAK_SLAB.defaultBlockState());
            helper.assertTrue(!SnowGround.lies(level, ground) && SnowGround.lies(level, over), "it falls through a roof");
            level.setBlockAndUpdate(over, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(ground.above(), Blocks.SHORT_GRASS.defaultBlockState());
            helper.assertTrue(SnowGround.lies(level, ground), "grass keeps it off");
            helper.assertTrue(!SnowGround.holds(level, ground.above(), Blocks.SHORT_GRASS.defaultBlockState()) && SnowGround.lets(level, ground.above(), Blocks.TALL_GRASS.defaultBlockState()), "it lies on the grass's tips");
            level.setBlockAndUpdate(ground.above(), Blocks.RED_CARPET.defaultBlockState());
            helper.assertTrue(!SnowGround.lies(level, ground), "it lies under a rug");
            level.setBlockAndUpdate(ground.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(ground, Blocks.WATER.defaultBlockState());
            helper.assertTrue(!SnowGround.lies(level, ground), "it lies on water");
            level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
            SnowDay.skipTo(level, SnowCourse.END);
            helper.assertTrue(!SnowGround.lies(level, ground) && level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && level.getBlockState(ground.above()).isAir(), "some of it is left");
        } finally {
            forget(level);
        }
        helper.succeed();
    }

    private static void forget(ServerLevel level) {
        SnowMark.get(level).forget();
        KarakuraTown.found(level, null);
    }

    /**
     * One from its first tick to its last, in a batch of its own, as there is one in a world at a time: a doll calls it, once a day, who
     * is there is welcomed, nobody fights there, and a bare hand has snowballs out of the snow while it lies.
     */
    @GameTest(template = "field", batch = "snow_day", timeoutTicks = 200, skyAccess = true)
    public static void snowComesAndGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(8, 1, 8));
        level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(ground.east(), Blocks.CRAFTING_TABLE.defaultBlockState());
        ServerPlayer visitor = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 9.5));
        KarakuraTown.found(level, ground.offset(-60, 0, -60));
        try {
            helper.assertTrue(!SnowDay.near(visitor) && !WandenreichComing.busy(visitor) && SnowDay.age(level) == -1, "it snows before it begins");
            visitor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SNOW_DOLL.get(), 2));
            visitor.getMainHandItem().use(level, visitor, InteractionHand.MAIN_HAND);
            helper.assertTrue(SnowDay.on(level) && visitor.getMainHandItem().getCount() == 1, "the doll is not heard, or still there");
            visitor.getMainHandItem().use(level, visitor, InteractionHand.MAIN_HAND);
            helper.assertTrue(visitor.getMainHandItem().getCount() == 1, "a second is used up for nothing");
            helper.assertTrue(SnowDay.near(visitor) && WandenreichComing.busy(visitor) && TownTrouble.refusal(visitor) != null, "there may be a fight in the snow");
            visitor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(visitor, ground);
            helper.assertTrue(visitor.getMainHandItem().isEmpty(), "there is snow to take before any lies");
            SnowDay.skipTo(level, SnowCourse.COVERED);
            helper.assertTrue(!SnowPlay.scoops(visitor, ground.east(), Direction.UP), "a hand on a workbench takes snow");
            visitor.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
            helper.assertTrue(!SnowPlay.scoops(visitor, ground, Direction.UP), "a torch in the other hand can't be set down in the snow");
            visitor.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            click(visitor, ground);
            helper.assertTrue(visitor.getMainHandItem().is(Items.SNOWBALL) && visitor.getMainHandItem().getCount() == SnowPlay.SCOOP, "a bare hand has " + visitor.getMainHandItem());
            helper.assertTrue(!SnowPlay.scoops(visitor, ground, Direction.UP), "a hand still held down goes on");
            visitor.getCooldowns().removeCooldown(Items.SNOWBALL);
            helper.assertTrue(!SnowPlay.scoops(visitor, ground, Direction.UP), "snowballs are not thrown but picked up");
            visitor.setShiftKeyDown(true);
            for (int more = 0; more < 3; more++) {
                visitor.getCooldowns().removeCooldown(Items.SNOWBALL);
                click(visitor, ground);
            }
            visitor.setShiftKeyDown(false);
            helper.assertTrue(visitor.getMainHandItem().getCount() == visitor.getMainHandItem().getMaxStackSize(), "who crouches for more has " + visitor.getMainHandItem());
            // The living see whoever plays with them.
            visitor.setData(SoulAttachments.SOUL, ShinigamiTests.soul(SoulState.SHINIGAMI, 300.0F));
            Citizen passer = helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), new Vec3(5.5, 2.0, 8.5));
            int heard = TestPlayers.chat(visitor).size();
            passer.answer(visitor);
            helper.assertTrue(TestPlayers.chat(visitor).size() == heard + 1, "a passer-by looks through a spirit");
            passer.discard();
        } catch (RuntimeException failed) {
            forget(level);
            throw failed;
        }
        helper.onEachTick(() -> {
            if (SnowDay.on(level)) {
                SnowDay.tick(level);
            }
        });
        helper.runAfterDelay(25, () -> {
            boolean came = Milestones.has(visitor, Milestones.SNOW_DAY);
            SnowDay.skipTo(level, SnowCourse.END - 5);
            if (!came) {
                forget(level);
            }
            helper.assertTrue(came, "who came has not come");
        });
        helper.runAfterDelay(50, () -> {
            boolean gone = !SnowDay.on(level) && !SnowDay.near(visitor) && !SnowGround.lies(level, ground), again = SnowDay.call(visitor) == null;
            forget(level);
            helper.assertTrue(gone && !again, gone ? "it snows twice on one day" : "it goes on and on");
            helper.succeed();
        });
    }

    private static void click(ServerPlayer player, BlockPos at) {
        InteractionResult done = player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atBottomCenterOf(at.above()), Direction.UP, at, false));
        if (done == InteractionResult.FAIL) {
            throw new IllegalStateException("the click is refused");
        }
    }

    /** A snowball hurts nobody: a player has it in the face and is pushed back, and a child of the town throws some back, which it does not run from. */
    @GameTest(template = "field", batch = "snow_fight", timeoutTicks = 400)
    public static void snowballsAreThrownBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer thrower = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(4.5, 2.0, 8.5));
        Citizen child = helper.spawn(ModEntities.KARAKURA_CITIZEN.get(), new Vec3(9.5, 2.0, 8.5));
        child.setLook(TownLook.BOY);
        KarakuraTown.found(level, helper.absolutePos(new BlockPos(-60, 1, -60)));
        SnowDay.begin(level, KarakuraTown.corner(level));
        SnowDay.skipTo(level, SnowCourse.COVERED);
        Snowball ball = new Snowball(level, thrower);
        ball.moveTo(child.getX() - 1.2, child.getY() + 0.7, child.getZ());
        ball.shoot(1.0, 0.0, 0.0, 1.2F, 0.0F);
        level.addFreshEntity(ball);
        int[] back = {0};
        helper.onEachTick(() -> back[0] += (int) helper.getEntities(EntityType.SNOWBALL).stream().filter(thrown -> thrown.getOwner() == child && thrown.tickCount == 1).count());
        helper.runAfterDelay(6, () -> {
            if (!child.throwsSnow()) {
                forget(level);
            }
            helper.assertTrue(child.throwsSnow() && child.getHealth() == child.getMaxHealth() && child.getLastHurtByMob() == null && Milestones.has(thrower, Milestones.SNOWBALL) && SnowPlay.plays(thrower),
                    "it is hurt, or does not throw back, or nobody saw");
        });
        helper.runAfterDelay(200, () -> {
            child.pelted(thrower);
            forget(level);
        });
        helper.runAfterDelay(205, () -> {
            helper.assertTrue(back[0] >= 1, "it threw " + back[0] + " back");
            helper.assertTrue(thrower.getHealth() == thrower.getMaxHealth(), "a snowball hurts");
            helper.assertTrue(!child.throwsSnow(), "it goes on when the snow is gone");
            helper.succeed();
        });
    }
}
