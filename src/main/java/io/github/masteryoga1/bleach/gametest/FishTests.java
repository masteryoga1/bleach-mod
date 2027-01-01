package io.github.masteryoga1.bleach.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.advancement.Milestones;
import io.github.masteryoga1.bleach.entity.SpiritFloat;
import io.github.masteryoga1.bleach.entity.SpiritFloat.Mood;
import io.github.masteryoga1.bleach.fish.FishLand;
import io.github.masteryoga1.bleach.fish.FishLand.Bed;
import io.github.masteryoga1.bleach.fish.FishPage;
import io.github.masteryoga1.bleach.fish.FishRecord;
import io.github.masteryoga1.bleach.fish.Fishing;
import io.github.masteryoga1.bleach.fish.SpiritFish;
import io.github.masteryoga1.bleach.pet.PetHelp;
import io.github.masteryoga1.bleach.fish.SpiritFish.Rank;
import io.github.masteryoga1.bleach.registry.BleachTags;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.registry.ModItems;
import io.github.masteryoga1.bleach.soul.HollowBody;
import io.github.masteryoga1.bleach.soul.HollowPlayerLogic;
import io.github.masteryoga1.bleach.soul.SoulAttachments;
import io.github.masteryoga1.bleach.soul.SoulData;
import io.github.masteryoga1.bleach.soul.SoulLogic;
import io.github.masteryoga1.bleach.soul.SoulState;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.gen.PondFeature;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Fishing for spirit fish: what lives where, how one bites and fights, that a click counts as it should, and that what was caught is kept. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class FishTests {
    /** Over the middle of a pool of 7 by 7. */
    private static final Vec3 MIDDLE = new Vec3(9.5, 2.6, 7.5);

    private FishTests() {
    }

    /** A pool of this in the floor, seven wide. */
    private static void pool(GameTestHelper helper, BlockState what) {
        for (int x = 6; x <= 12; x++) {
            for (int z = 4; z <= 10; z++) {
                helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, 1, z)), what, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Somebody with a rod beside the pool, looking over it. */
    private static ServerPlayer fisher(GameTestHelper helper) {
        ServerPlayer player = FriendsTests.soul(helper, 3.5, 7.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.SPIRIT_ROD.toStack());
        player.setYRot(-90.0F);
        player.setXRot(15.0F);
        return player;
    }

    private static void click(ServerPlayer player) {
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static SpiritFloat line(GameTestHelper helper, ServerPlayer player) {
        helper.assertTrue(player.fishing instanceof SpiritFloat, "it has no line out: " + player.fishing);
        return (SpiritFloat) player.fishing;
    }

    /** Throws the line out and sets the float down there. */
    private static SpiritFloat cast(GameTestHelper helper, ServerPlayer player) {
        click(player);
        SpiritFloat thrown = line(helper, player);
        thrown.setDeltaMovement(Vec3.ZERO);
        thrown.setPos(helper.absoluteVec(MIDDLE));
        return thrown;
    }

    private static boolean told(ServerPlayer player, String key) {
        return Stream.concat(TestPlayers.chat(player).stream(), TestPlayers.actionBar(player).stream()).anyMatch(line -> GateTests.says(line, "message.bleach.fish." + key, -1));
    }

    private static int near(ServerPlayer player, SpiritFish fish) {
        return player.getInventory().countItem(ModItems.SPIRIT_FISH.get(fish).get())
                + player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(12.0), item -> item.getItem().is(ModItems.SPIRIT_FISH.get(fish))).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** Five lands with four each: two at any hour, a choosy one and a king. Each has its words, and nobody eats a king. */
    @GameTest(template = "empty")
    public static void everyFishIsWhole(GameTestHelper helper) {
        for (FishLand land : FishLand.values()) {
            List<Rank> ranks = land.fish().stream().map(SpiritFish::rank).toList();
            helper.assertTrue(ranks.equals(List.of(Rank.COMMON, Rank.COMMON, Rank.CHOOSY, Rank.KING)), land + " has " + ranks);
            helper.assertTrue(Language.getInstance().has("fish.bleach.land." + land.key()), land + " has no words");
        }
        for (SpiritFish fish : SpiritFish.values()) {
            ItemStack stack = ModItems.SPIRIT_FISH.get(fish).toStack();
            for (String each : List.of(stack.getDescriptionId(), stack.getDescriptionId() + ".desc", "fish.bleach.when." + fish.when().name().toLowerCase(Locale.ROOT))) {
                helper.assertTrue(Language.getInstance().has(each), each + " has no words");
            }
            helper.assertTrue(SpiritFish.named(fish.getSerializedName()) == fish && fish.least() > 0 && fish.least() < fish.most(), fish + " is not whole");
            helper.assertTrue(stack.is(BleachTags.SPIRIT_FISH) && stack.has(DataComponents.FOOD) == !fish.isKing() && stack.is(BleachTags.HOLLOW_EDIBLE) == !fish.isKing(), fish + " is eaten by others than it should be");
            helper.assertTrue(stack.has(DataComponents.FIRE_RESISTANT) == (fish.land() == FishLand.HELL), fish + " burns, or does not");
            for (int i = 0; i < 50; i++) {
                int length = fish.length(helper.getLevel().random);
                helper.assertTrue(length >= fish.least() && length <= fish.most(), fish + " is " + length + " long");
            }
        }
        helper.succeed();
    }

    /** A puddle has the common ones only, and a choosy one keeps its hour. A king comes the sooner the longer it has kept away. */
    @GameTest(template = "empty")
    public static void whatBitesGoesByRoomAndHour(GameTestHelper helper) {
        RandomSource random = RandomSource.create(7L);
        BlockPos here = helper.absolutePos(BlockPos.ZERO);
        for (FishLand land : FishLand.values()) {
            Set<SpiritFish> puddle = EnumSet.noneOf(SpiritFish.class), lake = EnumSet.noneOf(SpiritFish.class);
            for (int i = 0; i < 400; i++) {
                puddle.add(SpiritFish.any(land, helper.getLevel(), here, 1, 3, FishRecord.NONE, random));
                lake.add(SpiritFish.any(land, helper.getLevel(), here, 25, 0, FishRecord.NONE, random));
            }
            SpiritFish choosy = land.fish().get(2), king = land.fish().get(3);
            helper.assertTrue(puddle.equals(EnumSet.copyOf(land.fish().subList(0, 2))), "in a puddle of " + land + " live " + puddle);
            helper.assertTrue(lake.contains(king) && lake.contains(choosy) == choosy.when().is(helper.getLevel(), here) && lake.containsAll(puddle), "in " + land + " live " + lake);
            helper.assertTrue(choosy.share(false, 25, 9, FishRecord.NONE) == 0.0F && choosy.share(true, 25, 0, FishRecord.NONE) > 0.0F, choosy + " keeps no hour");
            FishRecord many = FishRecord.NONE;
            for (int i = 0; i < 40; i++) {
                many = many.with(land.fish().getFirst(), 5);
            }
            helper.assertTrue(king.share(false, 25, 0, many) > king.share(false, 25, 0, FishRecord.NONE) && king.share(true, 25, 0, many) > king.share(false, 25, 0, many), king + " does not come the sooner");
            helper.assertTrue(king.share(true, 25, 0, many.with(king, 99)) == king.share(true, 25, 0, FishRecord.NONE), king + " comes as often though it was caught");
        }
        helper.succeed();
    }

    /** What lives in what: water fish in the Human World and Soul Society, sand fish in Hueco Mundo, lava fish in the Nether and in Hell. */
    @GameTest(template = "field")
    public static void everyLandHasItsOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos here = helper.absolutePos(BlockPos.ZERO);
        helper.assertTrue(FishLand.at(level, here, Bed.WATER) == FishLand.WILD && FishLand.at(level, here, Bed.LAVA) == null && FishLand.at(level, here, Bed.SAND) == null, "other fish live in the Human World");
        for (FishLand land : List.of(FishLand.SOCIETY, FishLand.SANDS, FishLand.HELL)) {
            ServerLevel there = BleachWorlds.level(level.getServer(), land == FishLand.SOCIETY ? BleachWorlds.SOUL_SOCIETY : land == FishLand.SANDS ? BleachWorlds.HUECO_MUNDO : BleachWorlds.HELL);
            for (Bed bed : Bed.values()) {
                helper.assertTrue(FishLand.at(there, here, bed) == (bed == land.bed() ? land : null), "in the " + bed + " of " + there.dimension().location() + " lives " + FishLand.at(there, here, bed));
            }
        }
        helper.assertTrue(FishLand.at(level.getServer().getLevel(Level.NETHER), here, Bed.LAVA) == FishLand.HELL && FishLand.at(level.getServer().getLevel(Level.END), here, Bed.WATER) == null, "the Nether has no lava fish, or the End has fish");
        pool(helper, Blocks.WATER.defaultBlockState());
        BlockPos in = helper.absolutePos(new BlockPos(9, 1, 7));
        helper.assertTrue(Bed.at(level, in) == Bed.WATER && Bed.at(level, in.above()) == null, "water is no water");
        // Lava beside water would be stone at once.
        pool(helper, Blocks.STONE.defaultBlockState());
        pool(helper, Blocks.LAVA.defaultBlockState());
        helper.assertTrue(Bed.at(level, in) == Bed.LAVA, "lava is no lava");
        pool(helper, ModBlocks.WHITE_SAND.get().defaultBlockState());
        helper.assertTrue(Bed.at(level, in.above()) == Bed.SAND && Bed.at(level, in) == null, "white sand is no sand");
        helper.succeed();
    }

    /** What was caught is read back as it was, along with names this version doesn't know, and what is broken in it loses no more than itself. */
    @GameTest(template = "empty")
    public static void theRecordIsKept(GameTestHelper helper) {
        FishRecord had = FishRecord.NONE.with(SpiritFish.BONE_FISH, 30).with(SpiritFish.BONE_FISH, 44).with(SpiritFish.BONE_FISH, 21).with(SpiritFish.KING_CATFISH, 200);
        helper.assertTrue(had.count(SpiritFish.BONE_FISH) == 3 && had.of(SpiritFish.BONE_FISH).best() == 44 && had.has(SpiritFish.KING_CATFISH) && !had.has(SpiritFish.LAMP_MINNOW) && had.kinds().size() == 2, "it has " + had);
        FishRecord read = FishRecord.CODEC.parse(JsonOps.INSTANCE, FishRecord.CODEC.encodeStart(JsonOps.INSTANCE, had).getOrThrow()).getOrThrow();
        helper.assertTrue(read.equals(had), "it reads " + read);
        FishRecord odd = FishRecord.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"space_whale\": {\"count\": 2, \"best\": 9000}, \"bone_fish\": {\"count\": \"many\"}, \"paper_fish\": {\"best\": 12}}")).getOrThrow();
        helper.assertTrue(odd.caught().containsKey("space_whale") && odd.kinds().equals(List.of(SpiritFish.PAPER_FISH, SpiritFish.BONE_FISH)) && odd.of(SpiritFish.PAPER_FISH).best() == 12, "it reads " + odd);
        helper.succeed();
    }

    /** A line thrown over the pool comes down in it and waits, and then something does bite by itself. */
    @GameTest(template = "field", timeoutTicks = 500)
    public static void aLineThrownOutGetsABite(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        click(player);
        SpiritFloat thrown = line(helper, player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() != Mood.FLYING, "it still flies, at " + helper.relativeVec(thrown.position())))
                .thenExecute(() -> helper.assertTrue(thrown.mood() == Mood.WAITING && thrown.isAlive(), "it is " + thrown.mood() + " at " + helper.relativeVec(thrown.position()) + ", alive: " + thrown.isAlive()))
                .thenIdle(12).thenExecute(() -> helper.assertTrue(Math.abs(helper.relativeVec(thrown.position()).y - 1.89) < 0.1, "it rests at " + helper.relativeVec(thrown.position())))
                .thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.BITTEN && told(player, "bite"), "nothing bites: " + thrown.mood()))
                .thenSucceed();
    }

    /** A little one is out with the click as it bites. It is in the book with its length, wears the rod by one, and a second one counts on. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aLittleFishIsOutWithOneClick(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        SpiritFloat thrown = cast(helper, player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.WAITING, "it is " + thrown.mood()))
                .thenExecute(() -> helper.assertTrue(thrown.biteNow(SpiritFish.CLOVER_CARP) && thrown.mood() == Mood.BITTEN, "nothing bites"))
                .thenIdle(6).thenExecute(() -> {
                    click(player);
                    FishRecord had = Fishing.record(player);
                    helper.assertTrue(player.fishing == null && !thrown.isAlive() && near(player, SpiritFish.CLOVER_CARP) == 1, "no carp came of it: " + near(player, SpiritFish.CLOVER_CARP));
                    helper.assertTrue(had.count(SpiritFish.CLOVER_CARP) == 1 && had.of(SpiritFish.CLOVER_CARP).best() >= SpiritFish.CLOVER_CARP.least(), "its book says " + had);
                    helper.assertTrue(Milestones.has(player, Milestones.FISH) && !Milestones.has(player, Milestones.FISH_KING) && !Milestones.has(player, Milestones.FISH_SAND), "it has other advancements");
                    helper.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT)) == 1 && player.getMainHandItem().getDamageValue() == 1, "the rod is worn by " + player.getMainHandItem().getDamageValue());
                    helper.assertTrue(told(player, "caught") && told(player, "new.chat"), "it is told nothing");
                    click(player);
                    helper.assertTrue(player.fishing == null, "a held button throws it out again at once");
                }).thenIdle(12).thenExecute(() -> {
                    click(player);
                    helper.assertTrue(player.fishing != null, "it can't throw it again");
                }).thenSucceed();
    }

    /** What one pulls out flies to that one, past a friend that stands nearer and that one's fox; with a full bag it lies there for anybody. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aFishIsWhosePulledItOut(GameTestHelper helper) {
        ServerPlayer player = fisher(helper), friend = FriendsTests.soul(helper, 9.5, 4.5);
        Fishing.land(player, SpiritFish.CLOVER_CARP, helper.absoluteVec(MIDDLE));
        ItemEntity carp = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16.0), item -> item.getItem().is(ModItems.SPIRIT_FISH.get(SpiritFish.CLOVER_CARP))).getFirst();
        Vec3 flies = carp.getDeltaMovement();
        PetHelp.gather(friend, 9.0);
        helper.assertTrue(carp.getDeltaMovement().equals(flies), "a friend's fox has it");
        carp.playerTouch(friend);
        helper.assertTrue(carp.isAlive() && friend.getInventory().countItem(carp.getItem().getItem()) == 0, "a friend has it");
        carp.playerTouch(player);
        helper.assertTrue(!carp.isAlive() && player.getInventory().countItem(ModItems.SPIRIT_FISH.get(SpiritFish.CLOVER_CARP).get()) == 1, "who pulled it out has it not");
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(Items.STICK, 64));
        }
        Fishing.land(player, SpiritFish.LAMP_MINNOW, helper.absoluteVec(MIDDLE));
        ItemEntity minnow = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16.0), item -> item.getItem().is(ModItems.SPIRIT_FISH.get(SpiritFish.LAMP_MINNOW))).getFirst();
        minnow.playerTouch(friend);
        helper.assertFalse(minnow.isAlive(), "what nobody has room for is lost to all");
        helper.succeed();
    }

    /** A king swims about and goes under. Each pull as it does counts, and the last has it out. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void aKingIsPulledEachTimeItDives(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        SpiritFloat thrown = cast(helper, player);
        int[] pulls = {0};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.WAITING, "it is " + thrown.mood()))
                .thenExecute(() -> thrown.biteNow(SpiritFish.STORM_MARLIN)).thenIdle(6).thenExecute(() -> {
                    click(player);
                    helper.assertTrue(thrown.mood() == Mood.SWIMS && near(player, SpiritFish.STORM_MARLIN) == 0, "a king is out at once, or gone");
                    helper.onEachTick(() -> {
                        if (thrown.isAlive() && thrown.mood() == Mood.DIVES && helper.getTick() % 7 == 0) {
                            pulls[0]++;
                            click(player);
                        }
                    });
                }).thenWaitUntil(() -> helper.assertTrue(!thrown.isAlive(), "it is still in, after " + pulls[0]))
                .thenExecute(() -> helper.assertTrue(pulls[0] == Rank.KING.pulls() && near(player, SpiritFish.STORM_MARLIN) == 1 && Milestones.has(player, Milestones.FISH_KING), "after " + pulls[0] + " pulls there are " + near(player, SpiritFish.STORM_MARLIN)))
                .thenSucceed();
    }

    /** Who pulls while it swims makes a mistake, and with the third it is gone. The line stays out for the next. */
    @GameTest(template = "field", timeoutTicks = 400)
    public static void threeMistakesAndItIsGone(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        SpiritFloat thrown = cast(helper, player);
        var steps = helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.WAITING, "it is " + thrown.mood()))
                .thenExecute(() -> thrown.biteNow(SpiritFish.STORM_MARLIN)).thenIdle(6).thenExecute(() -> click(player));
        for (int i = 1; i < SpiritFloat.MISTAKES; i++) {
            steps.thenIdle(8).thenExecute(() -> {
                click(player);
                helper.assertTrue(thrown.mood() == Mood.SWIMS && TestPlayers.actionBar(player).stream().anyMatch(words -> words.getString().contains("Too soon")), "it is " + thrown.mood());
            });
        }
        // The last one by doing nothing.
        steps.thenWaitUntil(() -> helper.assertTrue(told(player, "lost"), "it is still there: " + thrown.mood()))
                .thenExecute(() -> helper.assertTrue(thrown.isAlive() && player.fishing == thrown && thrown.mood() == Mood.WAITING && thrown.fish() == null && Fishing.record(player).caught().isEmpty(), "the line is in, or it was caught"))
                .thenSucceed();
    }

    /** A button held down is no click: it pulls nothing out, and is told so. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void aHeldButtonPullsNothing(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        SpiritFloat thrown = cast(helper, player);
        // As the game repeats a click for as long as the button is down.
        helper.onEachTick(() -> {
            if (thrown.isAlive() && thrown.tickCount % 4 == 0) {
                thrown.retrieve(player.getMainHandItem());
            }
        });
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.WAITING, "it is " + thrown.mood()))
                .thenExecute(() -> thrown.biteNow(SpiritFish.CLOVER_CARP))
                .thenWaitUntil(() -> helper.assertTrue(told(player, "held") && told(player, "late"), "it is told nothing"))
                .thenExecute(() -> helper.assertTrue(thrown.isAlive() && Fishing.record(player).caught().isEmpty(), "a held button pulled it out, or the line in"))
                .thenSucceed();
    }

    /** Where no fish are it says so, and the line comes in with the next click, unworn. It is gone with the rod put away. */
    @GameTest(template = "field", timeoutTicks = 200)
    public static void noFishOnDryLand(GameTestHelper helper) {
        ServerPlayer player = fisher(helper);
        SpiritFloat thrown = cast(helper, player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.LYING, "it is " + thrown.mood()))
                .thenIdle(8).thenExecute(() -> {
                    helper.assertTrue(told(player, "none.ground"), "it is not told why");
                    click(player);
                    helper.assertTrue(player.fishing == null && player.getMainHandItem().getDamageValue() == 0, "the line is still out, or wore the rod");
                }).thenIdle(12).thenExecute(() -> {
                    SpiritFloat second = cast(helper, player);
                    helper.assertTrue(second != thrown, "no second line");
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                }).thenIdle(3).thenExecute(() -> helper.assertTrue(player.fishing == null, "it fishes with a stick"))
                .thenSucceed();
    }

    /** A pond dug in level ground has room for a king, and every block of its water is held in. Ground that is no soil is left alone. */
    @GameTest(template = "field")
    public static void aPondHoldsItsWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(new BlockPos(8, 2, 8));
        helper.assertFalse(PondFeature.dig(level, middle, 4.0, level.random), "a pond in a stone floor");
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-6, -5, -6), middle.offset(6, -1, 6))) {
            level.setBlock(at, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // A hump beside the middle, which has to go.
        level.setBlock(middle.east(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertTrue(PondFeature.dig(level, middle, 4.0, level.random), "no pond");
        int room = 0, water = 0;
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-7, -5, -7), middle.offset(7, 1, 7))) {
            if (level.getBlockState(at).is(Blocks.WATER)) {
                water++;
                room += at.getY() == middle.getY() - 1 && Math.abs(at.getX() - middle.getX()) <= 2 && Math.abs(at.getZ() - middle.getZ()) <= 2 ? 1 : 0;
                for (Direction side : Direction.values()) {
                    helper.assertTrue(side == Direction.UP || !level.getBlockState(at.relative(side)).isAir(), "its water runs off at " + at.subtract(middle));
                }
            }
        }
        helper.assertTrue(room >= Rank.KING.room() && water > 50 && !level.getBlockState(middle.east()).is(Blocks.DIRT),
                "it has room for " + room + ", and " + water + " blocks of water, and where the hump was is " + level.getBlockState(middle.east()));
        helper.succeed();
    }

    /** The book comes over the wire as it is, with what was caught and where the reader stands. */
    @GameTest(template = "field")
    public static void theBookTellsWhatWasCaught(GameTestHelper helper) {
        ServerPlayer player = fisher(helper);
        Fishing.note(player, SpiritFish.PAPER_FISH, 20);
        Fishing.note(player, SpiritFish.PAPER_FISH, 11);
        FishPage.Board board = FishPage.of(player);
        ByteBuf wire = Unpooled.buffer();
        FishPage.Board.STREAM_CODEC.encode(wire, board);
        FishPage.Board come = FishPage.Board.STREAM_CODEC.decode(wire);
        helper.assertTrue(come.equals(board) && wire.readableBytes() == 0 && come.kinds() == 1, "it comes as " + come);
        helper.assertTrue(come.of(SpiritFish.PAPER_FISH).equals(new FishPage.Seen(2, 20, true)) && come.of(SpiritFish.BONE_FISH).count() == 0 && come.here().equals(Optional.of(FishLand.WILD)), "it says " + come);
        helper.succeed();
    }

    /** All twenty make the last advancement. What is no fish comes out of the table of finds, and only once one was caught. */
    @GameTest(template = "field")
    public static void allOfThemAreCaught(GameTestHelper helper) {
        ServerPlayer player = fisher(helper);
        helper.assertTrue(Stream.generate(() -> Fishing.isFind(player)).limit(200).noneMatch(find -> find), "the first may be a boot");
        for (SpiritFish fish : SpiritFish.values()) {
            helper.assertFalse(Milestones.has(player, Milestones.FISH_ALL), "it has all before " + fish);
            Fishing.give(player, fish);
        }
        helper.assertTrue(Milestones.has(player, Milestones.FISH_ALL) && Milestones.has(player, Milestones.FISH_SAND), "it does not have all");
        helper.assertTrue(Stream.generate(() -> Fishing.isFind(player)).limit(400).anyMatch(find -> find), "there is nothing but fish");
        int before = player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0)).size();
        Fishing.landFind(player, player.position(), FishLand.HELL);
        helper.assertTrue(told(player, "find") && player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0)).size() > before, "nothing was found");
        helper.assertTrue(Fishing.forget(player) && player.getData(SoulAttachments.FISH).equals(FishRecord.NONE) && !Fishing.forget(player), "it does not forget");
        helper.succeed();
    }

    /** A line whose fisher has gone far off is gone with its fish, also if nothing ticks there any more; the same click throws a new one. */
    @GameTest(template = "field")
    public static void aLineLeftBehindHoldsNothing(GameTestHelper helper) {
        pool(helper, Blocks.WATER.defaultBlockState());
        ServerPlayer player = fisher(helper);
        SpiritFloat left = cast(helper, player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(left.mood() == Mood.WAITING, "it is " + left.mood())).thenExecute(() -> {
            helper.assertTrue(left.biteNow(SpiritFish.CLOVER_CARP), "nothing bites");
            player.moveTo(player.getX(), player.getY() + 60.0, player.getZ());
            player.getCooldowns().removeCooldown(ModItems.SPIRIT_ROD.get());
            click(player);
            helper.assertTrue(left.isRemoved() && player.fishing != null && player.fishing != left, "the old line is still out");
            helper.assertTrue(Fishing.record(player).count(SpiritFish.CLOVER_CARP) == 0, "it was pulled out from far off");
            player.fishing.discard();
        }).thenSucceed();
    }

    /** One that lies on dry ground falls on when that is dug away. */
    @GameTest(template = "field")
    public static void aFloatFallsWithTheGround(GameTestHelper helper) {
        ServerPlayer player = fisher(helper);
        BlockPos under = new BlockPos(9, 4, 7);
        helper.setBlock(under, Blocks.STONE);
        click(player);
        SpiritFloat thrown = line(helper, player);
        thrown.setDeltaMovement(Vec3.ZERO);
        thrown.setPos(helper.absoluteVec(new Vec3(9.5, 5.3, 7.5)));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(thrown.mood() == Mood.LYING, "it is " + thrown.mood())).thenExecute(() -> helper.setBlock(under, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(thrown.getY() < helper.absoluteVec(new Vec3(0.0, 4.0, 0.0)).y, "it hangs at " + helper.relativeVec(thrown.position()))).thenSucceed();
    }

    /** A raw fish stills a Hollow's own hunger by a little, and a king's is no food to it. */
    @GameTest(template = "field")
    public static void aHollowEatsThemRaw(GameTestHelper helper) {
        ServerPlayer hollow = FriendsTests.soul(helper, 3.5, 7.5);
        SoulData data = ShinigamiTests.soul(SoulState.HOLLOW, 200.0F);
        HollowBody.setSatiety(data, 40.0F);
        hollow.setData(SoulAttachments.SOUL, data);
        ItemStack fish = ModItems.SPIRIT_FISH.get(SpiritFish.BONE_FISH).toStack(2);
        helper.assertFalse(HollowPlayerLogic.cannotConsume(fish, hollow), "a Hollow can't eat it");
        // Its food bar is held full, and it can eat all the same; whoever else is full keeps the fish for the tank.
        hollow.setItemInHand(InteractionHand.MAIN_HAND, fish);
        hollow.getFoodData().setFoodLevel(20);
        InteractionResult eats = hollow.gameMode.useItem(hollow, hollow.level(), fish, InteractionHand.MAIN_HAND);
        helper.assertTrue(hollow.isUsingItem(), "a Hollow that is full to vanilla can't begin to eat it: " + eats + " with " + fish.getFoodProperties(hollow));
        hollow.stopUsingItem();
        ServerPlayer human = FriendsTests.soul(helper, 5.5, 7.5);
        human.getFoodData().setFoodLevel(20);
        human.setItemInHand(InteractionHand.MAIN_HAND, ModItems.SPIRIT_FISH.get(SpiritFish.BONE_FISH).toStack());
        human.gameMode.useItem(human, human.level(), human.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertFalse(human.isUsingItem(), "one who is full eats it");
        fish.finishUsingItem(hollow.level(), hollow);
        float now = SoulLogic.get(hollow).hollow().satiety();
        helper.assertTrue(Math.abs(now - 45.0F) < 0.5F && fish.getCount() == 1, "its hunger is at " + now);
        helper.succeed();
    }
}
