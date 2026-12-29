package io.github.masteryoga1.bleach.gametest;

import io.github.masteryoga1.bleach.BleachMod;
import io.github.masteryoga1.bleach.registry.ModBlocks;
import io.github.masteryoga1.bleach.soul.ChainEvents;
import io.github.masteryoga1.bleach.soul.HellTravel;
import io.github.masteryoga1.bleach.world.BleachWorlds;
import io.github.masteryoga1.bleach.world.Hell;
import java.util.List;
import java.util.OptionalLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Hell's land: the world and its type, its ground and lava at three seeds, its blocks, chains and bones, and who comes and goes. */
@GameTestHolder(BleachMod.MODID)
@PrefixGameTestTemplate(false)
public final class HellTests {
    private static final long[] SEEDS = {0L, 4242L, 90210L};

    private HellTests() {
    }

    private static ServerLevel hell(GameTestHelper helper) {
        ServerLevel hell = helper.getLevel().getServer().getLevel(BleachWorlds.HELL);
        helper.assertTrue(hell != null, "the test server has no Hell");
        return hell;
    }

    @GameTest(template = "empty")
    public static void hellTypeAndWorld(GameTestHelper helper) {
        ServerLevel hell = hell(helper);
        helper.assertTrue(BleachWorlds.isSpiritWorld(BleachWorlds.HELL)
                        && hell.dimensionTypeRegistration().is(BleachWorlds.HELL_TYPE)
                        && hell.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
                        && generator.generatorSettings().is(BleachWorlds.HELL_NOISE) && generator.getSeaLevel() == Hell.SEA_LEVEL,
                "Hell is no spirit world made from its files");
        DimensionType type = hell.dimensionType();
        helper.assertTrue(type.ultraWarm() && !type.natural() && !type.hasSkyLight() && !type.hasCeiling()
                        && type.coordinateScale() == 1.0 && type.fixedTime().equals(OptionalLong.of(18_000L))
                        && !type.bedWorks() && !type.respawnAnchorWorks() && !type.hasRaids() && type.minY() == 0
                        && type.height() == Hell.TOP && type.effectsLocation().equals(BleachMod.id("hell")),
                "Hell is not a hot world with no sky, day, bed or anchor, from y 0 to its top");
        helper.assertTrue(ModBlocks.HELL_STONE.get().defaultBlockState().is(type.infiniburn())
                && Blocks.NETHERRACK.defaultBlockState().is(type.infiniburn()), "fire goes out on Hell's stone, or on netherrack there");
        // Throws on a feature order cycle, as the first chunk decorated there would.
        hell.getChunkSource().getGenerator().validate();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hellGroundStandsOverItsLava(GameTestHelper helper) {
        NoiseBasedChunkGenerator generator =
                (NoiseBasedChunkGenerator) SoulSocietyTests.stem(helper, "hell").generator();
        ServerLevel hell = hell(helper);
        for (long seed : SEEDS) {
            RandomState noise = SoulSocietyTests.noise(helper, BleachWorlds.HELL_NOISE, seed);
            int land = 0, high = 0;
            for (int i = 0; i < 1024; i++) {
                int x = i % 32 * 48 - 700, z = i / 32 * 48 - 700;
                int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, hell, noise);
                helper.assertTrue(ground > 10 && ground < 140, "the ground at (" + x + ", " + z + ") is at " + ground);
                land += ground > Hell.SEA_LEVEL ? 1 : 0;
                high += ground > 66 ? 1 : 0;
                if (i % 64 == 0) {
                    NoiseColumn column = generator.getBaseColumn(x, z, hell, noise);
                    BlockState under = column.getBlock(ground - 1), sea = column.getBlock(Hell.SEA_LEVEL - 1);
                    helper.assertTrue(under.is(ModBlocks.HELL_STONE.get())
                                    && (ground >= Hell.SEA_LEVEL || sea.is(Blocks.LAVA))
                                    && column.getBlock(Math.max(ground, Hell.SEA_LEVEL)).isAir(),
                            "the column at (" + x + ", " + z + ") is not stone, then lava to its level, then air");
                }
            }
            // By the noise's spread, not a bound: more than a third is land, some of it high, and lava lies between.
            helper.assertTrue(land > 340 && land < 1000 && high > 60, "of 1,024 columns at seed " + seed + " " + land
                    + " are land and " + high + " of them high");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hellBlocksAreMinedAndDrop(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        for (Block block : List.of(ModBlocks.HELL_STONE.get(), ModBlocks.BLACK_IRON.get())) {
            BlockState state = block.defaultBlockState();
            List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), at, null);
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.get(0), new ItemStack(block)),
                    block + " drops " + drops);
            helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.requiresCorrectToolForDrops()
                    && new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), block + " is not mined by a pickaxe");
        }
        helper.assertTrue(ModBlocks.BLACK_IRON.get().defaultBlockState().is(BlockTags.WITHER_IMMUNE), "the Wither breaks black iron");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hellChainsHangAndBonesLie(GameTestHelper helper) {
        ServerLevel hell = hell(helper);
        // A floor of its own high in the air, far from where the other tests come down, taken away again at the end.
        BlockPos middle = new BlockPos(3000, 150, 3000);
        Iterable<BlockPos> floor = BlockPos.betweenClosed(middle.offset(-15, 0, -15), middle.offset(15, 0, 15));
        try {
            floor.forEach(pos -> hell.setBlock(pos, ModBlocks.HELL_STONE.get().defaultBlockState(), Block.UPDATE_CLIENTS));
            helper.assertTrue(place(hell, "hell_bones", middle.above()), "no bones lay down on level ground");
            int bones = count(hell, middle, 15, 1, 12, Blocks.BONE_BLOCK), sunk = count(hell, middle, 15, 0, 0, Blocks.BONE_BLOCK);
            helper.assertTrue(bones >= 30 && sunk >= 10, bones + " blocks of bone stand on the ground and " + sunk + " lie in it");
            helper.assertFalse(place(hell, "hell_bones", middle.offset(15, 1, 15)), "bones lay down over the edge of a drop");

            helper.assertTrue(place(hell, "hell_chain", middle.above()), "no chain came down");
            int iron = count(hell, middle, 2, 1, Hell.TOP - 1 - middle.getY(), ModBlocks.BLACK_IRON.get());
            // Every link touches the next: no level from the ground to the top is without iron.
            for (int y = middle.getY() + 1; y < Hell.TOP; y++) {
                helper.assertTrue(count(hell, middle.atY(y), 2, 0, 0, ModBlocks.BLACK_IRON.get()) > 0, "the chain breaks at y " + y);
            }
            helper.assertTrue(iron > 250, "the chain is " + iron + " blocks of black iron");
        } finally {
            BlockPos.betweenClosed(middle.offset(-24, -8, -24), middle.offset(24, Hell.TOP - 1 - middle.getY(), 24))
                    .forEach(pos -> hell.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        }
        helper.succeed();
    }

    private static boolean place(ServerLevel hell, String feature, BlockPos at) {
        ConfiguredFeature<?, ?> found = hell.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, BleachMod.id(feature)));
        return found.place(hell, hell.getChunkSource().getGenerator(), hell.getRandom(), at);
    }

    private static int count(ServerLevel hell, BlockPos middle, int about, int from, int to, Block block) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-about, from, -about), middle.offset(about, to, about))) {
            found += hell.getBlockState(pos).is(block) ? 1 : 0;
        }
        return found;
    }

    /** A soul sent to Hell comes down on dry ground; one that dies there stays out; one let out is back where it left. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hellTakesASoulAndLetsItOut(GameTestHelper helper) {
        ServerLevel hell = hell(helper);
        ServerPlayer soul = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 2.0, 1.5));
        ServerPlayer dead = TestPlayers.join(helper, GameType.CREATIVE, new Vec3(1.5, 2.0, 1.5));
        BlockPos left = soul.blockPosition();
        soul.addTag("bleach_hell_soul");
        helper.runAtTickTime(5, () -> {
            dead.setHealth(0.0F);
            helper.assertFalse(HellTravel.enter(dead) || dead.level() == hell, "a dead soul was sent to Hell");
            dead.setHealth(dead.getMaxHealth());
            command(helper, "enter");
            helper.assertTrue(soul.level() == hell && soul.getY() >= Hell.SEA_LEVEL && !soul.isInLava()
                            && !hell.noCollision(soul, soul.getBoundingBox().move(0.0, -0.1, 0.0)),
                    "the soul sent to Hell is not on dry ground there but at " + TravelTests.where(soul));
            helper.assertFalse(ChainEvents.returnToDeathPoint(dead, GlobalPos.of(BleachWorlds.HELL, soul.blockPosition()),
                    null) || dead.level() == hell, "a soul that died in Hell went back there");
            Vec3 stood = soul.position();
            command(helper, "enter");
            helper.assertTrue(soul.position().equals(stood), "a soul in Hell was sent there again");
        });
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(DangaiTests.earned(soul, "hell"), "coming into Hell earned nothing");
            command(helper, "leave");
            helper.assertTrue(soul.level() == helper.getLevel().getServer().overworld()
                    && soul.blockPosition().closerThan(left, 3.0), "the soul let out of Hell is at " + TravelTests.where(soul));
            helper.succeed();
        });
    }

    private static void command(GameTestHelper helper, String word) {
        GateTests.run(helper.getLevel().getServer().createCommandSourceStack(),
                "bleach hell @a[tag=bleach_hell_soul] " + word);
    }
}
