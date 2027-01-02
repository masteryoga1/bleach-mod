package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.SnowFort;
import io.github.masteryoga1.bleach.entity.SnowKid;
import io.github.masteryoga1.bleach.entity.Snowman;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.snow.SnowBattle;
import io.github.masteryoga1.bleach.snow.SnowCourse;
import io.github.masteryoga1.bleach.snow.SnowDay;
import io.github.masteryoga1.bleach.snow.SnowMark;
import io.github.masteryoga1.bleach.snow.SnowPage;
import io.github.masteryoga1.bleach.snow.SnowPitch;
import io.github.masteryoga1.bleach.snow.SnowPlay;
import io.github.masteryoga1.bleach.snow.SnowSide;
import io.github.masteryoga1.bleach.world.KarakuraPlan;
import io.github.masteryoga1.bleach.world.KarakuraTown;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The snowball fight of two sides between the forts on the town's pitch. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class SnowBattleTests {
    private SnowBattleTests() {
    }

    /** Both halves are the same, all of it lies on the grass of the bank, and a child of the town gets from each spot to each other one. */
    @GameTest(template = "empty")
    public static void thePitchIsFair(GameTestHelper helper) {
        for (AABB wall : SnowPitch.WALLS) {
            helper.assertTrue(SnowPitch.WALLS.stream().anyMatch(other -> Math.abs(other.minX - (2.0 * SnowPitch.X - wall.maxX)) < 1.0E-6 && Math.abs(other.minZ - (2.0 * SnowPitch.Z - wall.maxZ)) < 1.0E-6), wall + " has no fellow");
            for (int x = (int) Math.floor(wall.minX); x < wall.maxX; x++) {
                for (int z = (int) Math.floor(wall.minZ); z < wall.maxZ; z++) {
                    helper.assertTrue(KarakuraPlan.ground(x, z) == SnowPitch.GRASS - 1, x + " " + z + " is no grass of the bank");
                }
            }
        }
        for (boolean north : new boolean[] {true, false}) {
            Vec3 goal = new Vec3(SnowPitch.X, SnowPitch.GRASS + 1.0, north ? 42.0 : 26.0);
            List<Integer> spots = SnowPitch.spots(north);
            for (int from : spots) {
                SnowPitch.Spot spot = SnowPitch.SPOTS.get(from);
                helper.assertTrue(SnowPitch.out(spot.x(), spot.z()) == 0.0 && spot.z() < SnowPitch.Z == north, spot + " is not in its half");
                helper.assertTrue(!spot.hidden() || SnowPitch.WALLS.stream().anyMatch(wall -> wall.clip(new Vec3(spot.x(), SnowPitch.GRASS + 1.0, spot.z()), goal).isPresent()), spot + " is not hidden");
                for (int to : spots) {
                    helper.assertTrue(!SnowPitch.way(spot.x(), spot.z(), to).isEmpty(), "there is no way from " + spot + " to " + SnowPitch.SPOTS.get(to));
                }
            }
        }
        List<String> missing = Stream.concat(Stream.of("red", "blue", "click", "calls", "joins", "starts", "go", "go.sub", "is_on", "full", "more_snow", "melts", "not_now", "come_back", "left", "won", "lost", "draw", "hits", "prize", "no_forts")
                .map("message.bleach.snow_battle."::concat), Stream.of("entity.bleach.snow_fort", "entity.bleach.snow_kid")).filter(key -> !Language.getInstance().has(key)).toList();
        helper.assertTrue(missing.isEmpty(), "no words for " + missing);
        helper.succeed();
    }

    @AfterBatch(batch = "snow_page")
    public static void leaveNoPage(ServerLevel level) {
        SnowDay.end(level);
        SnowMark.get(level).forget();
        KarakuraTown.found(level, null);
    }

    /** The page says when it snows and who is best, a Snow Doll out of the bag has it snow once a day, and it reaches the client as it is. */
    @GameTest(template = "field", batch = "snow_page")
    public static void thePageTellsAll(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 8.5)), other = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(7.5, 2.0, 8.5));
        SnowPage.Board none = SnowPage.of(player);
        helper.assertTrue(none.when().town().isEmpty() && none.when().age() < 0 && none.best() == 0 && none.won() == 0 && none.rides().isEmpty() && none.winners().isEmpty(), "a new world has " + none);
        player.getInventory().setItem(20, new ItemStack(ModItems.SNOW_DOLL.get(), 2));
        helper.assertTrue(SnowPage.call(player) != null && SnowPage.call(other) != null && player.getInventory().countItem(ModItems.SNOW_DOLL.get()) == 2, "it snows without a town, or a doll is lost over it");
        KarakuraTown.found(level, helper.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000));
        helper.assertTrue(SnowPage.call(other) != null && !SnowDay.on(level), "it snows without a doll");
        helper.assertTrue(SnowPage.of(player).when().doll() && !SnowPage.of(other).when().doll(), "the doll in the bag is not seen");
        helper.assertTrue(SnowPage.call(player) == null && SnowDay.on(level) && player.getInventory().countItem(ModItems.SNOW_DOLL.get()) == 1, "the doll does nothing");
        helper.assertTrue(SnowPage.call(player) != null && player.getInventory().countItem(ModItems.SNOW_DOLL.get()) == 1, "a second doll is lost");
        SnowMark mark = SnowMark.get(level);
        mark.rode(player, 300);
        mark.rode(other, 280);
        mark.wins(player);
        mark.wins(player);
        mark.wins(other);
        SnowPage.Board board = SnowPage.of(player);
        helper.assertTrue(board.when().age() >= 0 && board.when().town().isPresent() && board.best() == 300 && board.won() == 2, "it says " + board);
        helper.assertTrue(board.rides().size() == 2 && !board.rides().getFirst().own() && board.rides().getFirst().much() == 280 && board.rides().getLast().own() && board.winners().getFirst().own() && board.winners().getFirst().much() == 2
                && board.winners().getFirst().name().equals(player.getScoreboardName()), "the best are " + board);
        RegistryFriendlyByteBuf sent = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        SnowPage.Board.STREAM_CODEC.encode(sent, board);
        SnowPage.Board read = SnowPage.Board.STREAM_CODEC.decode(sent);
        helper.assertTrue(read.equals(board) && sent.readableBytes() == 0, "a client hears of " + read);
        SnowDay.end(level);
        helper.assertTrue(!none.when().had() && SnowPage.of(player).when().had() && SnowPage.call(player) != null, "it snows twice on one day");
        helper.succeed();
    }

    /** Where the pitch's town lies in the tests, so that the pitch hangs in the air over the field. */
    private static BlockPos corner(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(-14, 100, -26));
    }

    private static void lay(ServerLevel level, BlockPos corner, boolean there) {
        BlockState floor = (there ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState();
        BlockPos.betweenClosed(corner.offset((int) SnowPitch.WEST, -5, (int) SnowPitch.NORTH), corner.offset((int) SnowPitch.EAST, -5, (int) SnowPitch.SOUTH)).forEach(at -> level.setBlockAndUpdate(at, floor));
        ChunkPos.rangeClosed(new ChunkPos(corner), new ChunkPos(corner.offset(48, 0, 64))).forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, there));
    }

    @AfterBatch(batch = "snow_battle")
    public static void leaveNothing(ServerLevel level) {
        SnowBattle.stop();
        BlockPos corner = KarakuraTown.corner(level);
        if (corner != null) {
            lay(level, corner, false);
        }
        SnowMark.get(level).forget();
        KarakuraTown.found(level, null);
    }

    private static Vec3 at(BlockPos corner, double x, double z) {
        return Vec3.atLowerCornerOf(corner).add(x, SnowPitch.GRASS, z);
    }

    /** A snowball of this player, just over that one's head. */
    private static void drop(ServerPlayer thrower, LivingEntity on) {
        Snowball ball = new Snowball(on.level(), thrower);
        ball.setPos(on.getX(), on.getY() + on.getBbHeight() + 0.5, on.getZ());
        ball.setDeltaMovement(0.0, -0.6, 0.0);
        on.level().addFreshEntity(ball);
    }

    private static void click(SnowFort fort, ServerPlayer player, BlockPos corner, boolean north) {
        for (PartEntity<?> part : fort.getParts()) {
            if (part.getZ() - corner.getZ() < SnowPitch.Z == north) {
                part.interact(player, InteractionHand.MAIN_HAND);
                return;
            }
        }
    }

    private static SnowKid kid(SnowSide side) {
        return SnowBattle.kids().stream().filter(kid -> kid.side() == side).findFirst().orElseThrow();
    }

    /**
     * Who clicks a fort is of its side and may still change, children fill both up, each hit on one of the others counts unless it was hit
     * a moment ago, who goes away is out of it, and whoever wins has its prize once on a snow day.
     */
    @GameTest(template = "field", batch = "snow_battle", timeoutTicks = 2600)
    public static void twoSidesThrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = corner(helper);
        KarakuraTown.found(level, corner);
        lay(level, corner, true);
        SnowDay.begin(level, corner);
        ServerPlayer red = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(8.5, 2.0, 8.5)), blue = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(7.5, 2.0, 8.5)), late = TestPlayers.join(helper, GameType.SURVIVAL, new Vec3(6.5, 2.0, 8.5));
        helper.assertTrue(SnowBattle.join(red, SnowSide.RED) != null && SnowBattle.points() == null, "one is fought without snow");
        SnowDay.skipTo(level, SnowCourse.COVERED);
        int[] before = {0, 0};
        helper.onEachTick(() -> {
            if (SnowDay.on(level)) {
                SnowDay.tick(level);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(SnowFort.class, new AABB(corner).inflate(80.0)).size() == 1, "no forts stand"))
                .thenExecuteAfter(2, () -> {
                    SnowFort fort = level.getEntitiesOfClass(SnowFort.class, new AABB(corner).inflate(80.0)).getFirst();
                    red.teleportTo(corner.getX() + 22.0, corner.getY() + SnowPitch.GRASS, corner.getZ() + 41.6);
                    blue.teleportTo(corner.getX() + 22.0, corner.getY() + SnowPitch.GRASS, corner.getZ() + 26.4);
                    click(fort, red, corner, false);
                    click(fort, blue, corner, false);
                    helper.assertTrue(SnowBattle.side(red) == SnowSide.RED && SnowBattle.side(blue) == SnowSide.RED && !SnowBattle.fights(), "the south is not red");
                    click(fort, blue, corner, true);
                    helper.assertTrue(SnowBattle.side(blue) == SnowSide.BLUE && SnowBattle.side(late) == null, "nobody changes sides");
                })
                .thenWaitUntil(() -> helper.assertTrue(SnowBattle.fights(), "it does not begin"))
                .thenExecute(() -> {
                    helper.assertTrue(SnowBattle.kids().size() == 2 * SnowBattle.LEAST - 2 && SnowBattle.kids().stream().filter(kid -> kid.side() == SnowSide.RED).count() == SnowBattle.LEAST - 1, "the town sends " + SnowBattle.kids());
                    helper.assertTrue(red.getMainHandItem().is(Items.SNOWBALL), "red has " + red.getMainHandItem());
                    red.getMainHandItem().setCount(16);
                    SnowPlay.take(red, red.position());
                    helper.assertTrue(red.getMainHandItem().getCount() == 16 && level.getEntitiesOfClass(Snowman.class, red.getBoundingBox().inflate(4.0)).isEmpty(), "red rolls a snowman in the middle of a fight");
                    Component not = SnowBattle.join(late, SnowSide.RED);
                    helper.assertTrue(not != null && SnowBattle.side(late) == null, "somebody comes in halfway");
                    System.arraycopy(SnowBattle.points(), 0, before, 0, 2);
                    drop(red, kid(SnowSide.BLUE));
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(SnowBattle.points()[SnowSide.RED.ordinal()] == before[SnowSide.RED.ordinal()] + 1 && SnowBattle.isWhite(kid(SnowSide.BLUE)), "a hit is no point: " + Arrays.toString(SnowBattle.points()));
                    drop(red, kid(SnowSide.BLUE));
                    drop(red, kid(SnowSide.RED));
                    drop(late, kid(SnowSide.RED));
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertTrue(SnowBattle.points()[SnowSide.RED.ordinal()] == before[SnowSide.RED.ordinal()] + 1, "twice at once, one of the same side, or one from outside counts: " + Arrays.toString(SnowBattle.points()));
                    // From now on red has somebody of blue again and again.
                    helper.onEachTick(() -> {
                        if (SnowBattle.fights() && helper.getTick() % 10 == 0) {
                            SnowBattle.kids().stream().filter(kid -> kid.side() == SnowSide.BLUE).forEach(kid -> drop(red, kid));
                        }
                    });
                    blue.teleportTo(corner.getX() + 22.0, corner.getY() + SnowPitch.GRASS, corner.getZ() - 20.0);
                })
                .thenWaitUntil(() -> helper.assertTrue(SnowBattle.side(blue) == null, "who is away stays in it"))
                .thenExecute(() -> helper.assertTrue(SnowBattle.kids().size() == 2 * SnowBattle.LEAST - 1, "nobody comes for who is gone, but " + SnowBattle.kids()))
                .thenWaitUntil(() -> helper.assertTrue(!SnowBattle.fights(), "it does not end"))
                .thenExecute(() -> {
                    SnowMark mark = SnowMark.get(level);
                    helper.assertTrue(Milestones.has(red, Milestones.SNOW_FIGHT) && Milestones.has(red, Milestones.SNOW_FIGHT_TEN) && !Milestones.has(blue, Milestones.SNOW_FIGHT), "red has not won");
                    helper.assertTrue(mark.won(red) == 1 && mark.won(blue) == 0 && red.getInventory().countItem(ModItems.SNOW_DOLL.get()) == 1, "it has " + red.getInventory().items);
                    SnowMark read = SnowMark.load(mark.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
                    helper.assertTrue(read.won(red) == 1 && !read.wins(red) && read.won(red) == 2, "the world forgets who won, or pays twice a day");
                    for (SnowKid kid : SnowBattle.kids()) {
                        helper.assertTrue(SnowPitch.out(kid.getX() - corner.getX(), kid.getZ() - corner.getZ()) == 0.0 && Math.abs(kid.getY() - corner.getY() - SnowPitch.GRASS) < 1.3, kid.position().subtract(Vec3.atLowerCornerOf(corner)) + " is where a child got to");
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(SnowBattle.points() == null, "nobody goes home"))
                .thenExecute(() -> helper.assertTrue(level.getEntitiesOfClass(SnowKid.class, new AABB(corner).inflate(80.0)).isEmpty() && SnowBattle.join(late, SnowSide.BLUE) == null, "there is no second one"))
                .thenExecuteAfter(2, () -> {
                    SnowDay.end(level);
                    helper.assertTrue(SnowBattle.points() == null && SnowBattle.side(late) == null, "it goes on without snow");
                })
                .thenSucceed();
    }
}
